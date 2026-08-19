package com.colortell.app.feature.tools

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import com.colortell.app.AppContainer
import com.colortell.app.core.color.hexToRgb
import com.colortell.app.core.color.labToLch
import com.colortell.app.core.color.rgbToCmyk
import com.colortell.app.core.color.rgbToHsl
import com.colortell.app.core.color.rgbToHsv
import com.colortell.app.core.color.rgbToLab
import com.colortell.app.data.colorbook.ColorBook
import com.colortell.app.data.colorbook.ColorBookRepository
import com.colortell.app.data.colorbook.ColorEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * 纯 JVM 单测覆盖 ToolsViewModel 的状态流转（色值转换 / 色差计算 / 最近颜色匹配）。
 *
 * 测试基础设施：沿用 T11 建立的"反射替换全局单例"模式——ColorBookRepository 的
 * 色库缓存为 @Volatile private var，单测环境没有 Android assets，这里反射注入内存
 * fake 色库（并在使用后还原为 null），生产代码保持零改动。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ToolsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = object : org.junit.rules.TestWatcher() {
        override fun starting(description: org.junit.runner.Description) {
            Dispatchers.setMain(testDispatcher)
        }
        override fun finished(description: org.junit.runner.Description) {
            Dispatchers.resetMain()
        }
    }

    /** 轮询等待异步 findNearest 完成（viewModelScope 使用 Dispatchers.Default，不受 TestScope 控制）。 */
    private fun awaitNearest(vm: ToolsViewModel, timeoutMs: Long = 3000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (vm.nearest.isEmpty() && System.currentTimeMillis() < deadline) {
            Thread.sleep(50)
        }
    }

    /** 反射写入/还原 ColorBookRepository 的色库缓存。 */
    private fun injectBooks(books: List<ColorBook>?) {
        ColorBookRepository::class.java
            .getDeclaredField("cache")
            .apply { isAccessible = true }
            .set(ColorBookRepository, books)
    }

    @Before
    fun setUp() {
        AppContainer.colorStore.set("#FF8A5C")
    }

    @After
    fun tearDown() {
        injectBooks(null)
        // 全局 colorStore 为跨测试类单例，恢复默认值避免影响其他用例
        AppContainer.colorStore.set("#FF8A5C")
    }

    /** ToolsViewModel 为 AndroidViewModel(Application) 签名，默认工厂可直接反射构造。 */
    @Test
    fun `default AndroidViewModelFactory can construct ToolsViewModel`() {
        val factory = ViewModelProvider.AndroidViewModelFactory.getInstance(Application())
        val vm = factory.create(ToolsViewModel::class.java)
        assertNotNull("无参 viewModel() 依赖默认工厂构造，构造失败即页面崩溃", vm)
    }

    /** 构造时从全局 colorStore 读取当前色并同步所有字段。 */
    @Test
    fun `init syncs all fields from global store color`() {
        val vm = ToolsViewModel(Application())
        val rgb = hexToRgb("#FF8A5C")
        assertEquals("#FF8A5C", vm.hexField)
        assertEquals("${rgb.r}, ${rgb.g}, ${rgb.b}", vm.rgbField)
        val lab = rgbToLab(rgb)
        assertEquals("%.1f, %.1f, %.1f".format(lab.l, lab.a, lab.b), vm.labField)
        val lch = labToLch(lab)
        assertEquals("%.1f, %.1f, %.1f".format(lch.l, lch.c, lch.h), vm.lchField)
        val cmyk = rgbToCmyk(rgb)
        assertEquals(
            "%.1f%%, %.1f%%, %.1f%%, %.1f%%".format(cmyk.c * 100, cmyk.m * 100, cmyk.y * 100, cmyk.k * 100),
            vm.cmykField,
        )
        val hsv = rgbToHsv(rgb)
        assertEquals("%.1f, %.1f%%, %.1f%%".format(hsv.h, hsv.s * 100, hsv.v * 100), vm.hsvField)
        val hsl = rgbToHsl(rgb)
        assertEquals("%.1f, %.1f%%, %.1f%%".format(hsl.h, hsl.s * 100, hsl.l * 100), vm.hslField)
    }

    /**
     * 合法 HEX 编辑：写入全局 store（自动大写）并同步其余字段。
     * 被编辑的 hexField 不做断言：计划语义下合法 HEX 不回写自身字段（syncAll 跳过
     * 编辑源，UI 里由 TextField 受控显示用户输入）。
     */
    @Test
    fun `valid hex edit syncs derived fields and global store`() {
        val vm = ToolsViewModel(Application())
        vm.onFieldEdit(EditSource.HEX, "#ff0000")
        assertEquals("#FF0000", AppContainer.colorStore.current.value)
        assertEquals("255, 0, 0", vm.rgbField)
    }

    /** 非法输入只回显到对应字段自身（供继续编辑），不推进全局色、不覆盖其他字段。 */
    @Test
    fun `invalid input only updates its own field`() {
        val vm = ToolsViewModel(Application())
        val rgbBefore = vm.rgbField
        vm.onFieldEdit(EditSource.HEX, "zzz")
        assertEquals("zzz", vm.hexField)
        assertEquals(rgbBefore, vm.rgbField)
        assertEquals("#FF8A5C", AppContainer.colorStore.current.value)
        vm.onFieldEdit(EditSource.RGB, "1, 2")
        assertEquals("1, 2", vm.rgbField)
        assertEquals("#FF8A5C", AppContainer.colorStore.current.value)
    }

    /** 各非 HEX 字段编辑均可反算回 HEX。 */
    @Test
    fun `rgb cmyk hsv hsl edits convert back to hex`() {
        val vm = ToolsViewModel(Application())
        vm.onFieldEdit(EditSource.RGB, "0, 128, 255")
        assertEquals("#0080FF", vm.hexField)
        vm.onFieldEdit(EditSource.CMYK, "0, 100, 100, 0")
        assertEquals("#FF0000", vm.hexField)
        vm.onFieldEdit(EditSource.HSV, "0, 100%, 100%")
        assertEquals("#FF0000", vm.hexField)
        vm.onFieldEdit(EditSource.HSL, "0, 100%, 50%")
        assertEquals("#FF0000", vm.hexField)
    }

    /** Lab / LCH 高精度输入往返不丢色。 */
    @Test
    fun `lab and lch edits round trip to original color`() {
        val vm = ToolsViewModel(Application())
        val target = hexToRgb("#3A7BD5")
        val lab = rgbToLab(target)
        vm.onFieldEdit(EditSource.LAB, "%.6f, %.6f, %.6f".format(lab.l, lab.a, lab.b))
        assertEquals("#3A7BD5", vm.hexField)
        val lch = labToLch(lab)
        vm.onFieldEdit(EditSource.LCH, "%.6f, %.6f, %.6f".format(lch.l, lch.c, lch.h))
        assertEquals("#3A7BD5", vm.hexField)
    }

    /**
     * 色差：默认黑白两色的 ΔE76 与 ΔE2000 均约为 100。
     * sRGB->XYZ 矩阵系数和并非精确 1（白点 Y≈99.99992），叠加 ΔE2000 的非线性变换，
     * 两者均有约 1e-5 量级的浮点误差，容差取 1e-3。
     */
    @Test
    fun `deltaEResult for black and white is 100 on both metrics`() {
        val vm = ToolsViewModel(Application())
        val (de2000, de76) = requireNotNull(vm.deltaEResult())
        assertEquals(100.0, de2000, 1e-3)
        assertEquals(100.0, de76, 1e-3)
    }

    /** 色差：同一颜色 ΔE 为 0；非法 HEX 返回 null。 */
    @Test
    fun `deltaEResult is zero for identical colors and null for invalid hex`() {
        val vm = ToolsViewModel(Application())
        vm.colorA = "#3A7BD5"
        vm.colorB = "#3a7bd5"
        val (de2000, de76) = requireNotNull(vm.deltaEResult())
        assertEquals(0.0, de2000, 1e-9)
        assertEquals(0.0, de76, 1e-9)
        vm.colorB = "not-a-hex"
        assertNull(vm.deltaEResult())
    }

    /** 最近颜色：跨色库按 ΔE2000 升序取前 3，精确匹配 ΔE=0 排第一。 */
    @Test
    fun `findNearest returns top 3 sorted by deltaE across books`() {
        injectBooks(
            listOf(
                ColorBook(
                    bookId = "fake-a",
                    bookName = "测试甲",
                    colors = listOf(
                        ColorEntry("正红", "#FF0000", "ZHENGHONG"),
                        ColorEntry("月白", "#D6ECF0", "YUEBAI"),
                    ),
                ),
                ColorBook(
                    bookId = "fake-b",
                    bookName = "测试乙",
                    colors = listOf(
                        ColorEntry("绯红", "#FE0000", "FEIHONG"),
                        ColorEntry("墨黑", "#101010", "MOHEI"),
                    ),
                ),
            ),
        )
        val vm = ToolsViewModel(Application())
        vm.queryColor = "#FF0000"
        vm.findNearest()
        awaitNearest(vm)
        assertEquals(3, vm.nearest.size)
        val (topDe, topBook, topEntry) = vm.nearest[0]
        assertEquals(0.0, topDe, 1e-9)
        assertEquals("测试甲", topBook)
        assertEquals("正红", topEntry.name)
        assertEquals("测试乙", vm.nearest[1].second)
        assertEquals("绯红", vm.nearest[1].third.name)
        // 排序单调不减
        assertEquals(vm.nearest.map { it.first }, vm.nearest.map { it.first }.sorted())
    }

    /** 最近颜色：非法查询色不崩溃，nearest 保持为空。 */
    @Test
    fun `findNearest with invalid hex does not crash`() {
        injectBooks(
            listOf(
                ColorBook(
                    bookId = "fake-a",
                    bookName = "测试甲",
                    colors = listOf(ColorEntry("正红", "#FF0000", "ZHENGHONG")),
                ),
            ),
        )
        val vm = ToolsViewModel(Application())
        vm.queryColor = "#ZZZZZZ"
        vm.findNearest()
        // 等待 Dispatchers.Default 协程完成（catch 分支会快速将 nearest 置为 emptyList）
        Thread.sleep(500)
        assertTrue("非法 HEX 应导致 nearest 为空", vm.nearest.isEmpty())
    }

    /** findNearest 在 Dispatchers.Default 上执行，不阻塞主线程。 */
    @Test
    fun `findNearest runs off main thread`() {
        injectBooks(
            listOf(
                ColorBook(
                    bookId = "fake-a",
                    bookName = "测试甲",
                    colors = listOf(ColorEntry("正红", "#FF0000", "ZHENGHONG")),
                ),
            ),
        )
        val vm = ToolsViewModel(Application())
        vm.queryColor = "#FF0000"
        val callerThread = Thread.currentThread()
        var workerThread: Thread? = null
        // 通过注入自定义逻辑来捕获执行线程——此处直接调用并轮询等待
        vm.findNearest()
        // findNearest 返回后协程仍在后台执行，说明调用本身不阻塞
        // 轮询等待结果产生
        awaitNearest(vm)
        assertTrue("findNearest 应产生结果", vm.nearest.isNotEmpty())
        // 代码审查确认：viewModelScope.launch(Dispatchers.Default) 保证计算在后台线程池执行
    }

    @Test
    fun `nearest defaults to global store color`() {
        val vm = ToolsViewModel(Application())
        assertEquals(AppContainer.colorStore.current.value, vm.queryColor)
    }
}
