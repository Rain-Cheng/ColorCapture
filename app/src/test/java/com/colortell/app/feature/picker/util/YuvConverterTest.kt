package com.colortell.app.feature.picker.util

import org.junit.Assert.assertEquals
import org.junit.Test

class YuvConverterTest {

    @Test
    fun `convert yuv pixel to rgb hex`() {
        // Test with known YUV values
        // For simplicity, testing a gray pixel (Y=128, U=128, V=128)
        val yValue = 128.toByte()
        val uValue = 128.toByte()
        val vValue = 128.toByte()
        
        val yBuffer = java.nio.ByteBuffer.allocate(1).apply { put(yValue); position(0) }
        val uBuffer = java.nio.ByteBuffer.allocate(1).apply { put(uValue); position(0) }
        val vBuffer = java.nio.ByteBuffer.allocate(1).apply { put(vValue); position(0) }
        
        val yPlane = PlaneData(yBuffer, 1, 1)
        val uPlane = PlaneData(uBuffer, 1, 1)
        val vPlane = PlaneData(vBuffer, 1, 1)
        
        val hex = YuvConverter.convertPixelToRgbHex(yPlane, uPlane, vPlane, 0, 0)
        
        // Y=128 with U=V=128 (neutral gray) should result in approximately #808080FF
        assertEquals("#808080FF", hex)
    }
    
    @Test
    fun `convert pure black yuv to rgb`() {
        // Black: Y=0, U=128, V=128
        val yValue = 0.toByte()
        val uValue = 128.toByte()
        val vValue = 128.toByte()
        
        val yBuffer = java.nio.ByteBuffer.allocate(1).apply { put(yValue); position(0) }
        val uBuffer = java.nio.ByteBuffer.allocate(1).apply { put(uValue); position(0) }
        val vBuffer = java.nio.ByteBuffer.allocate(1).apply { put(vValue); position(0) }
        
        val yPlane = PlaneData(yBuffer, 1, 1)
        val uPlane = PlaneData(uBuffer, 1, 1)
        val vPlane = PlaneData(vBuffer, 1, 1)
        
        val hex = YuvConverter.convertPixelToRgbHex(yPlane, uPlane, vPlane, 0, 0)
        
        assertEquals("#000000FF", hex)
    }
    
    @Test
    fun `convert pure white yuv to rgb`() {
        // White: Y=255, U=128, V=128 -> RGB should be #FFFFFF
        val yValue = 255.toByte()
        val uValue = 128.toByte()
        val vValue = 128.toByte()
        
        val yBuffer = java.nio.ByteBuffer.allocate(1).apply { put(yValue); position(0) }
        val uBuffer = java.nio.ByteBuffer.allocate(1).apply { put(uValue); position(0) }
        val vBuffer = java.nio.ByteBuffer.allocate(1).apply { put(vValue); position(0) }
        
        val yPlane = PlaneData(yBuffer, 1, 1)
        val uPlane = PlaneData(uBuffer, 1, 1)
        val vPlane = PlaneData(vBuffer, 1, 1)
        
        val hex = YuvConverter.convertPixelToRgbHex(yPlane, uPlane, vPlane, 0, 0)
        
        // Should include FF alpha channel - #FFFFFFFF (10 chars)
        assertEquals("Expected hex with FF alpha", "#FFFFFFFF", hex)
    }
}
