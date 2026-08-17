package com.colortell.app.core.color

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DominantColorsTest {

    private fun argb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    private fun transparent(r: Int, g: Int, b: Int) = r shl 16 or g shl 8 or b // alpha = 0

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
        assertEquals(2, result.size)
        assertTrue(result[0].r > 200) // 红色占多数排第一
        assertEquals(1, result.count { it.g > 200 && it.r < 55 }) // 绿色存在
    }

    @Test fun respectsMaxColors() {
        val pixels = IntArray(2000) { argb(it % 256, (it * 7) % 256, (it * 13) % 256) }
        val result = dominantColors(pixels, maxColors = 5, seed = 1)
        assertEquals(5, result.size)
        assertEquals(5, result.distinct().size)
    }

    @Test fun emptyInputReturnsEmpty() {
        assertEquals(emptyList<Rgb>(), dominantColors(IntArray(0), maxColors = 5, seed = 1))
    }

    @Test fun sameSeedSameResult() {
        val pixels = IntArray(1500) { argb(it % 256, (it * 3) % 256, (it * 11) % 256) }
        val a = dominantColors(pixels, maxColors = 4, seed = 7)
        val b = dominantColors(pixels, maxColors = 4, seed = 7)
        assertEquals(a, b)
    }

    @Test fun majorityAndMinorityColors() {
        val pixels = IntArray(999) { argb(255, 0, 0) } + intArrayOf(argb(0, 0, 255))
        val result = dominantColors(pixels, maxColors = 2, seed = 42)
        assertEquals(2, result.size)
        assertTrue(result[0].r > 200 && result[0].b < 55) // red first
        assertEquals(1, result.count { it.b > 200 && it.r < 55 }) // blue is not swallowed
    }

    @Test fun transparentPixelsExcluded() {
        val pixels = IntArray(500) { transparent(0, 0, 0) } + IntArray(500) { argb(255, 0, 0) }
        val result = dominantColors(pixels, maxColors = 2, seed = 42)
        assertEquals(1, result.size)
        assertTrue(result[0].r > 200 && result[0].g < 55 && result[0].b < 55)
    }

    @Test fun maxColorsExceedsDistinct() {
        val pixels = IntArray(90) { i -> when (i % 3) { 0 -> argb(255,0,0); 1 -> argb(0,255,0); else -> argb(0,0,255) } }
        val result = dominantColors(pixels, maxColors = 5, seed = 1)
        assertEquals(3, result.size)
    }

    @Test fun singleColorImage() {
        val pixels = IntArray(100) { argb(10, 200, 30) }
        val result = dominantColors(pixels, maxColors = 3, seed = 1)
        assertEquals(listOf(Rgb(10, 200, 30)), result)
    }
}
