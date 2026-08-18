package com.colortell.app.feature.palette

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import androidx.room.DatabaseConfiguration
import androidx.room.InvalidationTracker
import androidx.sqlite.db.SupportSQLiteOpenHelper
import com.colortell.app.AppContainer
import com.colortell.app.core.color.HarmonyType
import com.colortell.app.core.color.harmony
import com.colortell.app.core.color.hexToRgb
import com.colortell.app.data.db.AppDatabase
import com.colortell.app.data.db.PaletteDao
import com.colortell.app.data.db.PaletteEntity
import com.colortell.app.data.db.PaletteJsonCodec
import com.colortell.app.data.db.SavedPalette
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * 纯 JVM 单测覆盖 PaletteViewModel 的状态流转（配色生成 / 收藏增删改 / 全局色联动）。
 *
 * 测试基础设施：ViewModel 的 viewModelScope 依赖 Main 调度器，AppContainer 的
 * PaletteRepository 依赖 Room。为避免改动已评审的生产代码，这里用 setMain 注入
 * UnconfinedTestDispatcher、用反射把 AppDatabase 单例替换为内存 fake、并初始化
 * AppContainer 的应用上下文。生产代码保持零改动。
 *
 * 注意：savedPalettes 使用 stateIn(WhileSubscribed)，仅在有订阅者时才采集上游。
 * 生产环境由 UI collectAsState 订阅；测试中用 [watch] 模拟 UI 订阅后再断言。
 */
@OptIn(ExperimentalCoroutinesApi::class, DelicateCoroutinesApi::class)
class PaletteViewModelTest {

    /** 内存版 PaletteDao：行数据 + StateFlow 广播，模拟 Room 的响应式行为。 */
    private class FakeDao : PaletteDao {
        val rows = mutableListOf<PaletteEntity>()
        private val emitter = MutableStateFlow<List<PaletteEntity>>(emptyList())
        private var nextId = 1L

        /** 置 true 后所有写操作抛异常，模拟 Room 磁盘故障。 */
        var failWrites = false

        private fun guard() {
            if (failWrites) throw RuntimeException("simulated Room failure")
        }

        override fun observeAll(): Flow<List<PaletteEntity>> = emitter.map { list ->
            list.sortedWith(compareByDescending<PaletteEntity> { it.createdAt }.thenByDescending { it.id })
        }

        override suspend fun insert(palette: PaletteEntity): Long {
            guard()
            val id = nextId++
            rows += palette.copy(id = id)
            emitter.value = rows.toList()
            return id
        }

        override suspend fun rename(id: Long, name: String) {
            guard()
            val idx = rows.indexOfFirst { it.id == id }
            if (idx >= 0) rows[idx] = rows[idx].copy(name = name)
            emitter.value = rows.toList()
        }

        override suspend fun delete(id: Long) {
            guard()
            rows.removeAll { it.id == id }
            emitter.value = rows.toList()
        }

        /** 直接注入原始行（绕过 insert），用于构造脏数据场景。 */
        fun addRaw(name: String, colorsJson: String) {
            rows += PaletteEntity(id = nextId++, name = name, colorsJson = colorsJson, createdAt = 0L)
            emitter.value = rows.toList()
        }

        /** 清空数据并广播：WhileSubscribed 共享协程可能跨测试存活，必须显式刷新缓存值。 */
        fun reset() {
            rows.clear()
            failWrites = false
            emitter.value = emptyList()
        }
    }

    /** 内存版 AppDatabase：永不开 SQLite，dao 走 fake。 */
    private class FakeAppDatabase(private val fakeDao: PaletteDao) : AppDatabase() {
        override fun paletteDao(): PaletteDao = fakeDao
        override fun clearAllTables() { throw UnsupportedOperationException("not used in tests") }
        override fun createOpenHelper(config: DatabaseConfiguration): SupportSQLiteOpenHelper =
            throw UnsupportedOperationException("not used in tests")
        override fun createInvalidationTracker(): InvalidationTracker =
            @Suppress("DEPRECATION")
            InvalidationTracker(this)
    }

    /**
     * 模拟 UI 的 collectAsState 订阅：Main 已替换为 Unconfined，首值同步送达，
     * 后续发射亦同步更新，使测试可直接读 [last]。
     */
    private class FlowWatcher(flow: StateFlow<List<SavedPalette>>) {
        @Volatile var last: List<SavedPalette> = emptyList()
        private val job: Job = GlobalScope.launch(Dispatchers.Main.immediate) {
            flow.collect { last = it }
        }
        fun close() = job.cancel()
    }

    private fun watch(flow: StateFlow<List<SavedPalette>>): FlowWatcher = FlowWatcher(flow)

    private var watcher: FlowWatcher? = null

    companion object {
        private val fakeDao = FakeDao()

        init {
            Dispatchers.setMain(UnconfinedTestDispatcher())
            // AppDatabase 单例缓存为 @Volatile private var，反射替换为内存 fake。
            // Kotlin 可能把伴生对象私有字段的后备域放在外部类（static）或 Companion 实例上，两处探测。
            val fakeDb: AppDatabase = FakeAppDatabase(fakeDao)
            val outerField = AppDatabase::class.java.declaredFields.firstOrNull {
                AppDatabase::class.java.isAssignableFrom(it.type)
            }
            if (outerField != null) {
                outerField.isAccessible = true
                outerField.set(null, fakeDb)
            } else {
                val companionField = AppDatabase.Companion::class.java.declaredFields.first {
                    AppDatabase::class.java.isAssignableFrom(it.type)
                }
                companionField.isAccessible = true
                companionField.set(AppDatabase.Companion, fakeDb)
            }
            // AppContainer.appContext 为 private lateinit var，首次使用前必须初始化
            AppContainer::class.java
                .getDeclaredField("appContext")
                .apply { isAccessible = true }
                .set(AppContainer, Application())
        }
    }

    @Before
    fun setUp() {
        fakeDao.reset()
        AppContainer.colorStore.set("#FF8A5C")
    }

    @After
    fun tearDown() {
        watcher?.close()
        watcher = null
        // 全局 colorStore 为跨测试类单例，恢复默认值避免影响其他用例
        AppContainer.colorStore.set("#FF8A5C")
    }

    /** PaletteViewModel 为 AndroidViewModel(Application) 签名，默认工厂可直接反射构造。 */
    @Test
    fun `default AndroidViewModelFactory can construct PaletteViewModel`() {
        val factory = ViewModelProvider.AndroidViewModelFactory.getInstance(Application())
        val vm = factory.create(PaletteViewModel::class.java)
        assertNotNull("无参 viewModel() 依赖默认工厂构造，构造失败即页面崩溃", vm)
    }

    @Test
    fun `schemesFor covers all harmony types for chromatic base`() {
        val vm = PaletteViewModel(Application())
        val schemes = vm.schemesFor("#FF8A5C")
        assertEquals(HarmonyType.entries.size, schemes.size)
        HarmonyType.entries.forEach { type ->
            assertEquals(harmony(type, hexToRgb("#FF8A5C")), schemes[type])
        }
    }

    /** 无彩色基准色：色相类方案返回空列表，仅单色系有结果（契约要求调用方容忍空）。 */
    @Test
    fun `schemesFor returns empty hue schemes for grayscale base`() {
        val vm = PaletteViewModel(Application())
        val schemes = vm.schemesFor("#808080")
        assertEquals(emptyList<Any>(), schemes[HarmonyType.COMPLEMENTARY])
        assertEquals(emptyList<Any>(), schemes[HarmonyType.ANALOGOUS])
        assertEquals(emptyList<Any>(), schemes[HarmonyType.TRIADIC])
        assertEquals(emptyList<Any>(), schemes[HarmonyType.SPLIT_COMPLEMENTARY])
        assertTrue(schemes[HarmonyType.MONOCHROMATIC]!!.isNotEmpty())
    }

    /** 单色系排除基准色自身且不含重复项。 */
    @Test
    fun `schemesFor monochromatic excludes base and duplicates`() {
        val vm = PaletteViewModel(Application())
        val base = hexToRgb("#666666")
        val mono = vm.schemesFor("#666666")[HarmonyType.MONOCHROMATIC]!!
        assertTrue(base !in mono)
        assertEquals(mono.size, mono.distinct().size)
    }

    /** 保存的色板 = 基准色 + 方案色，名称带方案中文名与时间戳。 */
    @Test
    fun `saveScheme persists base plus scheme colors with timestamped name`() {
        val vm = PaletteViewModel(Application())
        vm.saveScheme("#FF8A5C", HarmonyType.COMPLEMENTARY)
        assertEquals(1, fakeDao.rows.size)
        val saved = fakeDao.rows.single()
        val expectedColors = listOf("#FF8A5C") +
            harmony(HarmonyType.COMPLEMENTARY, hexToRgb("#FF8A5C")).map { it.toHex() }
        assertEquals(expectedColors, PaletteJsonCodec.decode(saved.colorsJson))
        assertTrue(saved.name.startsWith("互补色 "))
    }

    /** 无彩色基准色保存色相类方案时只落基准色本身（空方案不报错）。 */
    @Test
    fun `saveScheme with empty hue scheme persists base color only`() {
        val vm = PaletteViewModel(Application())
        vm.saveScheme("#808080", HarmonyType.COMPLEMENTARY)
        assertEquals(listOf("#808080"), PaletteJsonCodec.decode(fakeDao.rows.single().colorsJson))
    }

    @Test
    fun `saveScheme sets transient saveMessage`() {
        val vm = PaletteViewModel(Application())
        assertNull(vm.saveMessage)
        vm.saveScheme("#FF8A5C", HarmonyType.TRIADIC)
        assertTrue(vm.saveMessage?.startsWith("已保存：三角色 ") == true)
    }

    /**
     * Minor 1 回归：同一分钟内连续两次保存同一方案，saveMessage 文本完全相同（分钟级时间戳），
     * 若 UI 的 LaunchedEffect 以文本为 key 则倒计时不重启、第二条提示提前消失。
     * 此处断言 saveSeq 严格递增——它是 LaunchedEffect 的 key，递增即保证每条提示各自计时完整 2 秒。
     */
    @Test
    fun `saveSeq increments on repeated same-minute saves of identical scheme`() {
        val vm = PaletteViewModel(Application())
        assertEquals(0, vm.saveSeq)
        vm.saveScheme("#FF8A5C", HarmonyType.COMPLEMENTARY)
        val firstMessage = vm.saveMessage
        assertEquals(1, vm.saveSeq)
        vm.saveScheme("#FF8A5C", HarmonyType.COMPLEMENTARY)
        assertEquals(2, vm.saveSeq)
        // 同一分钟内文本必然完全相同——这正是必须以序号而非文本为 key 的场景
        assertEquals(firstMessage, vm.saveMessage)
        assertNotNull(vm.saveMessage)
        // 两条色板均已落库
        assertEquals(2, fakeDao.rows.size)
    }

    /** Nit 3 回归：写操作异常不再冲出 viewModelScope，而是落到错误文案。 */
    @Test
    fun `saveScheme reports error message when repository fails`() {
        val vm = PaletteViewModel(Application())
        fakeDao.failWrites = true
        vm.saveScheme("#FF8A5C", HarmonyType.COMPLEMENTARY)
        assertEquals("保存失败，请重试", vm.saveMessage)
        assertEquals("保存失败不推进序号", 0, vm.saveSeq)
    }

    @Test
    fun `delete and rename report error messages when repository fails`() {
        val vm = PaletteViewModel(Application())
        vm.saveScheme("#FF8A5C", HarmonyType.COMPLEMENTARY)
        val w = watch(vm.savedPalettes).also { watcher = it }
        val p = w.last.single()
        fakeDao.failWrites = true
        vm.renamePalette(p, "新名字")
        assertEquals("重命名失败，请重试", vm.saveMessage)
        vm.deletePalette(p)
        assertEquals("删除失败，请重试", vm.saveMessage)
        assertEquals("失败不应删除数据", 1, fakeDao.rows.size)
    }

    /** Nit 2 回归：含非法 HEX 的脏数据行被丢弃，合法行不受影响。 */
    @Test
    fun `palettes flow drops rows with invalid hex`() = runTest {
        fakeDao.addRaw("脏数据", "[\"#FF8A5C\",\"not-a-hex\"]")
        fakeDao.addRaw("合法", "[\"#06D6A0\"]")
        val visible = AppContainer.paletteRepository.palettes().first()
        assertEquals(1, visible.size)
        assertEquals("合法", visible.single().name)
        assertEquals(listOf("#06D6A0"), visible.single().colors)
    }

    @Test
    fun `deletePalette removes saved row`() = runTest {
        val vm = PaletteViewModel(Application())
        val w = watch(vm.savedPalettes).also { watcher = it }
        vm.saveScheme("#FF8A5C", HarmonyType.COMPLEMENTARY)
        // 等待上游发射经 DAO 广播到订阅者
        assertEquals(1, w.last.size)
        vm.deletePalette(w.last.single())
        assertEquals(0, fakeDao.rows.size)
        assertEquals(emptyList<Any>(), w.last)
    }

    @Test
    fun `renamePalette updates name`() {
        val vm = PaletteViewModel(Application())
        val w = watch(vm.savedPalettes).also { watcher = it }
        vm.saveScheme("#FF8A5C", HarmonyType.COMPLEMENTARY)
        val p = w.last.single()
        vm.renamePalette(p, "我的色板")
        assertEquals("我的色板", fakeDao.rows.single().name)
        assertEquals("我的色板", w.last.single().name)
    }

    /** setBase 写入全局 colorStore 并自动大写。 */
    @Test
    fun `setBase writes uppercase hex to global store`() {
        val vm = PaletteViewModel(Application())
        vm.setBase("#0a0b0c")
        assertEquals("#0A0B0C", AppContainer.colorStore.current.value)
        assertEquals("#0A0B0C", vm.baseHex.value)
    }

    /** 直连仓储层 Flow 也能观察到保存结果（与 UI 订阅无关的数据层回归）。 */
    @Test
    fun `repository flow emits saved palettes`() = runTest {
        val vm = PaletteViewModel(Application())
        vm.saveScheme("#FF8A5C", HarmonyType.ANALOGOUS)
        val direct = AppContainer.paletteRepository.palettes().first()
        assertEquals(1, direct.size)
        assertEquals(listOf("#FF8A5C") +
            harmony(HarmonyType.ANALOGOUS, hexToRgb("#FF8A5C")).map { it.toHex() }, direct.single().colors)
    }
}
