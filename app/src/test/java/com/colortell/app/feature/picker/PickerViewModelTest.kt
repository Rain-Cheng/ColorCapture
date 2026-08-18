package com.colortell.app.feature.picker

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import com.colortell.app.AppContainer
import com.colortell.app.core.color.Rgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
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
