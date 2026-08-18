package com.colortell.app.feature.picker.util

import kotlin.math.roundToInt

/**
 * YUV to RGB conversion utility
 * Converts YUV_420_888 format pixels to RGB hex
 */
object YuvConverter {
    
    /**
     * Convert YUV pixel at position (x, y) to RGB hex string
     * 
     * @param yPlane Y plane buffer and metadata
     * @param uPlane U plane buffer and metadata  
     * @param vPlane V plane buffer and metadata
     * @param x X coordinate
     * @param y Y coordinate
     * @return RGB hex string in format #RRGGBBAA
     */
    fun convertPixelToRgbHex(
        yPlane: PlaneData,
        uPlane: PlaneData,
        vPlane: PlaneData,
        x: Int,
        y: Int
    ): String {
        val yValue = readYValue(yPlane, x, y)
        val uv = readUVValues(uPlane, vPlane, x, y)
            
        // YUV to RGB conversion (subtracting 128 offset)
        val uValue = uv.first - 128
        val vValue = uv.second - 128
            
        val r = (yValue + 1.402 * vValue).roundToInt().coerceIn(0, 255)
        val g = (yValue - 0.344 * uValue - 0.714 * vValue).roundToInt().coerceIn(0, 255)
        val b = (yValue + 1.772 * uValue).roundToInt().coerceIn(0, 255)
            
        return "#%02X%02X%02XFF".format(r, g, b)
    }
    
    private fun readYValue(plane: PlaneData, x: Int, y: Int): Int {
        val index = y * plane.rowStride + x * plane.pixelStride
        return plane.buffer.get(index).toInt() and 0xFF
    }
    
    private fun readUVValues(
        uPlane: PlaneData,
        vPlane: PlaneData,
        x: Int,
        y: Int
    ): Pair<Int, Int> {
        val uvRow = y / 2
        val uvCol = x / 2
        val uIndex = uvRow * uPlane.rowStride + uvCol * uPlane.pixelStride
        val vIndex = uvRow * vPlane.rowStride + uvCol * vPlane.pixelStride
        
        val u = uPlane.buffer.get(uIndex).toInt() and 0xFF
        val v = vPlane.buffer.get(vIndex).toInt() and 0xFF
        
        return Pair(u, v)
    }
}

/**
 * Data class representing a camera image plane
 */
data class PlaneData(
    val buffer: java.nio.ByteBuffer,
    val rowStride: Int,
    val pixelStride: Int
)
