package com.colortell.app.feature.picker

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import com.colortell.app.AppContainer
import com.colortell.app.core.color.Rgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 纯 JVM 单测覆盖不依赖 Android 位图解码的状态逻辑。
 * 关键回归测试：默认 ViewModelProvider.Factory 必须能构造 PickerViewModel，
 * 防止"单测全绿但页面无 Factory 即崩溃"的问题复发。
 */
class PickerViewModelTest {

    /** PickerViewModel 为 AndroidViewModel(Application) 签名，默认工厂可直接反射构造。 */
    @Test
    fun `default AndroidViewModelFactory can construct PickerViewModel`() {
        val factory = ViewModelProvider.AndroidViewModelFactory.getInstance(Application())
        val vm = factory.create(PickerViewModel::class.java)
        assertNotNull("无参 viewModel() 依赖默认工厂构造，构造失败即页面崩溃", vm)
    }

    @Test
    fun `initial state defaults`() {
        val vm = PickerViewModel(Application())
        assertNull(vm.imageUri)
        assertEquals(emptyList<Rgb>(), vm.dominantPalette)
        assertNull(vm.pickedColor)
        assertNull(vm.cameraColor)
        assertEquals(false, vm.cameraDenied)
        assertEquals(0, vm.imageWidth)
        assertEquals(0, vm.imageHeight)
    }

    /** Critical 1 回归：Fit 留边（letterbox）时中心点击必须映射到图片中心而非容器中心。 */
    @Test
    fun `fitTapFraction maps letterboxed image center correctly`() {
        // 容器 100x100，图 200x100 → 内容矩形 100x50，垂直居中（上留边 25）
        val (fx, fy) = fitTapFraction(100f, 100f, 200f, 100f, 50f, 50f)!!
        assertEquals(0.5f, fx, 1e-5f)
        assertEquals(0.5f, fy, 1e-5f)
    }

    /** Critical 1 回归：点在留边区应返回 null（不误取边缘像素）。 */
    @Test
    fun `fitTapFraction returns null for taps in letterbox padding`() {
        // 上留边 25，点 y=10 在留边区内
        assertNull(fitTapFraction(100f, 100f, 200f, 100f, 50f, 10f))
        // 垂直 Fit：容器 100x200，图 100x100 → 内容 y 偏移 50，点 y=200 在内容区外
        assertNull(fitTapFraction(100f, 200f, 100f, 100f, 50f, 200f))
    }

    /** Critical 1 回归：内容区角点映射到 0/1 边界（pickAt 的 coerceIn 兼容）。 */
    @Test
    fun `fitTapFraction maps content corners to unit range`() {
        // 容器 100x200，图 100x100 → 内容矩形 (0..100, 50..150)
        val topLeft = fitTapFraction(100f, 200f, 100f, 100f, 0f, 50f)!!
        assertEquals(0f, topLeft.first, 1e-5f)
        assertEquals(0f, topLeft.second, 1e-5f)
        val bottomRight = fitTapFraction(100f, 200f, 100f, 100f, 100f, 150f)!!
        assertEquals(1f, bottomRight.first, 1e-5f)
        assertEquals(1f, bottomRight.second, 1e-5f)
    }

    /** 解码完成前图片尺寸未知，点击应被忽略。 */
    @Test
    fun `fitTapFraction returns null when image size unknown`() {
        assertNull(fitTapFraction(100f, 100f, 0f, 0f, 50f, 50f))
        assertTrue(fitTapFraction(0f, 0f, 100f, 100f, 10f, 10f) == null)
    }

    @Test
    fun `onCameraFrame updates cameraColor`() {
        val vm = PickerViewModel(Application())
        val rgb = Rgb(12, 34, 56)
        vm.onCameraFrame(rgb)
        assertEquals(rgb, vm.cameraColor)
    }

    @Test
    fun `useColor writes hex to global color store`() {
        val vm = PickerViewModel(Application())
        vm.useColor(Rgb(255, 138, 92))
        assertEquals("#FF8A5C", AppContainer.colorStore.current.value)
    }

    @Test
    fun `pickAt without selected image is a no-op`() {
        val vm = PickerViewModel(Application())
        vm.pickAt(0.5f, 0.5f)
        assertNull(vm.pickedColor)
    }

    @Test
    fun `camera frame color can be promoted via useColor`() {
        val vm = PickerViewModel(Application())
        val rgb = Rgb(1, 2, 3)
        vm.onCameraFrame(rgb)
        vm.cameraColor?.let(vm::useColor)
        assertSame(rgb, vm.cameraColor)
        assertEquals(rgb.toHex(), AppContainer.colorStore.current.value)
    }
}
