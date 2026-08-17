package com.colortell.app.core.color

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DominantColorsTest {

    private fun argb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    @Test fun twoDistinctClusters() {
        val pixels = (0 until 500).map { argb(255, 0, 0) } + (0 until 500).map { argb(0, 0, 255) }
        val result = dominantColors(pixels.toIntArray(), maxColors = 2, seed = 42)
        assertEquals(2, result.size)
        assertEquals(1, result.count { it.r > 200 && it.b < 55 })
        assertEquals(1, result.count { it.b > 200 && it.r < 55 })
    }

    @Test fun orderedByPopulation() {
        val pixels = (0 until 700).map { argb(255, 0, 0) } + (0 until 300).map { argb(0, 255, 0) }
        val result = dominantColors(pixels.toIntArray(), maxColors = 2, seed = 42)
        assertTrue(result[0].r > 200) // 红色占多数排第一
    }

    @Test fun respectsMaxColors() {
        val pixels = IntArray(2000) { argb(it % 256, (it * 7) % 256, (it * 13) % 256) }
        assertTrue(dominantColors(pixels, maxColors = 5, seed = 1).size <= 5)
    }

    @Test fun emptyInputReturnsEmpty() {
        assertEquals(emptyList<Rgb>(), dominantColors(IntArray(0), maxColors = 5, seed = 1))
    }
}
