package com.colortell.app.feature.picker

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.colortell.app.AppContainer
import com.colortell.app.core.color.Rgb
import com.colortell.app.core.color.dominantColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

/**
 * 将 ContentScale.Fit 容器内的点击坐标换算为图片内容区域的 0..1 相对坐标。
 * Fit 模式下图片按比例缩放并居中留边（letterbox），点在留边区或图片尺寸未知时返回 null。
 */
fun fitTapFraction(
    containerWidth: Float,
    containerHeight: Float,
    imageWidth: Float,
    imageHeight: Float,
    offsetX: Float,
    offsetY: Float,
): Pair<Float, Float>? {
    if (containerWidth <= 0f || containerHeight <= 0f || imageWidth <= 0f || imageHeight <= 0f) return null
    val scale = min(containerWidth / imageWidth, containerHeight / imageHeight)
    val contentWidth = imageWidth * scale
    val contentHeight = imageHeight * scale
    val x = (offsetX - (containerWidth - contentWidth) / 2f) / contentWidth
    val y = (offsetY - (containerHeight - contentHeight) / 2f) / contentHeight
    if (x !in 0f..1f || y !in 0f..1f) return null
    return x to y
}

class PickerViewModel(private val app: Application) : AndroidViewModel(app) {

    var imageUri by mutableStateOf<Uri?>(null)
    var dominantPalette by mutableStateOf<List<Rgb>>(emptyList())
    var pickedColor by mutableStateOf<Rgb?>(null)
    var cameraColor by mutableStateOf<Rgb?>(null)
    var cameraDenied by mutableStateOf(false)

    /** 降采样位图的原始宽高，供 UI 做 ContentScale.Fit 坐标换算 */
    var imageWidth by mutableIntStateOf(0)
        private set
    var imageHeight by mutableIntStateOf(0)
        private set

    /** 降采样后的位图，用于任意点取色 */
    private var sampleBitmap: Bitmap? = null

    /** 当前选图解码任务；重新选图时取消前一次，避免乱序竞态 */
    private var loadJob: Job? = null

    fun onImageSelected(uri: Uri) {
        pickedColor = null
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            // IO + 解码 + K-Means 聚类在后台线程执行，避免阻塞主线程
            val decoded = withContext(Dispatchers.IO) { decodeSample(uri) }
            // 任务已被更新的选图取消：丢弃刚解码的位图，不写入过期状态
            if (!isActive) {
                decoded?.first?.recycle()
                return@launch
            }
            if (decoded == null) {
                // 解码失败：清空旧状态，保持 UI 与数据一致
                sampleBitmap?.recycle()
                sampleBitmap = null
                imageUri = null
                imageWidth = 0
                imageHeight = 0
                dominantPalette = emptyList()
                return@launch
            }
            val (bmp, palette) = decoded
            sampleBitmap?.takeIf { it !== bmp }?.recycle()
            sampleBitmap = bmp
            imageUri = uri
            imageWidth = bmp.width
            imageHeight = bmp.height
            dominantPalette = palette
        }
    }

    /**
     * x/y 为图片内容区域的 0..1 相对坐标。
     * 注意：取的是像素未与背景合成的原色，半透明 PNG 取样结果可能与视觉观感不一致。
     */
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

    override fun onCleared() {
        sampleBitmap?.recycle()
        sampleBitmap = null
        super.onCleared()
    }

    /** 降采样（≤512px）解码并提取主色板；失败返回 null。 */
    private suspend fun decodeSample(uri: Uri): Pair<Bitmap, List<Rgb>>? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        app.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        val w = options.outWidth; val h = options.outHeight
        if (w <= 0 || h <= 0) return null
        var inSample = 1
        while (max(w / inSample, h / inSample) > 512) inSample *= 2
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = inSample }
        val bmp = app.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOptions)
        } ?: return null
        // 重活（getPixels + K-Means）前尽早响应取消，避免已废弃任务继续占用 CPU/内存
        if (!currentCoroutineContext().isActive) {
            bmp.recycle()
            throw CancellationException("Image load cancelled")
        }
        val pixels = IntArray(bmp.width * bmp.height)
        bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        return bmp to dominantColors(pixels, maxColors = 6, seed = 7)
    }
}
