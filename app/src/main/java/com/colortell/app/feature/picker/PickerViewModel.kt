package com.colortell.app.feature.picker

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.colortell.app.AppContainer
import com.colortell.app.core.color.Rgb
import com.colortell.app.core.color.dominantColors
import kotlin.math.max

class PickerViewModel(private val app: Application) : AndroidViewModel(app) {

    var imageUri by mutableStateOf<Uri?>(null)
    var dominantPalette by mutableStateOf<List<Rgb>>(emptyList())
    var pickedColor by mutableStateOf<Rgb?>(null)
    var cameraColor by mutableStateOf<Rgb?>(null)
    var cameraDenied by mutableStateOf(false)

    /** 降采样后的位图，用于任意点取色 */
    private var sampleBitmap: Bitmap? = null

    fun onImageSelected(uri: Uri) {
        imageUri = uri
        pickedColor = null
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        app.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        val w = options.outWidth; val h = options.outHeight
        if (w <= 0 || h <= 0) return
        var inSample = 1
        while (max(w / inSample, h / inSample) > 512) inSample *= 2
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = inSample }
        val bmp = app.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOptions)
        } ?: return
        sampleBitmap = bmp
        val pixels = IntArray(bmp.width * bmp.height)
        bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        dominantPalette = dominantColors(pixels, maxColors = 6, seed = 7)
    }

    /** x/y 为图片显示区域的 0..1 相对坐标 */
    fun pickAt(xFraction: Float, yFraction: Float) {
        val bmp = sampleBitmap ?: return
        val x = (xFraction * bmp.width).toInt().coerceIn(0, bmp.width - 1)
        val y = (yFraction * bmp.height).toInt().coerceIn(0, bmp.height - 1)
        val p = bmp.getPixel(x, y)
        val rgb = Rgb((p shr 16) and 0xFF, (p shr 8) and 0xFF, p and 0xFF)
        pickedColor = rgb
        useColor(rgb)
    }

    fun onCameraFrame(rgb: Rgb) {
        cameraColor = rgb
    }

    fun useColor(rgb: Rgb) {
        AppContainer.colorStore.set(rgb.toHex())
    }
}
