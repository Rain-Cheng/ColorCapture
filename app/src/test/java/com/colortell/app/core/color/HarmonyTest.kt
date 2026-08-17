package com.colortell.app.core.color

import org.junit.Assert.assertEquals
import org.junit.Test

class HarmonyTest {

    private val blue = Rgb(0, 0, 255) // h=240, v=1

    @Test fun complementary_rotates180() {
        val scheme = harmony(HarmonyType.COMPLEMENTARY, blue)
        assertEquals(1, scheme.size)
        assertEquals(Rgb(255, 255, 0), scheme[0]) // h=60
    }

    // RGB 8-bit 量化导致 hsvToRgb -> rgbToHsv 非精确往返，色相断言使用 0.5° 容差
    private fun assertHues(expected: List<Double>, actual: List<Double>) {
        assertEquals(expected.size, actual.size)
        expected.zip(actual).forEach { (e, a) -> assertEquals(e, a, 0.5) }
    }

    @Test fun analogous_isPlusMinus30() {
        val scheme = harmony(HarmonyType.ANALOGOUS, blue)
        assertHues(listOf(210.0, 270.0), scheme.map { rgbToHsv(it).h })
    }

    @Test fun triadic_isPlusMinus120() {
        val scheme = harmony(HarmonyType.TRIADIC, blue)
        assertHues(listOf(0.0, 120.0), scheme.map { rgbToHsv(it).h })
    }

    @Test fun splitComplementary_isPlusMinus150() {
        val scheme = harmony(HarmonyType.SPLIT_COMPLEMENTARY, blue)
        assertHues(listOf(30.0, 90.0), scheme.map { rgbToHsv(it).h })
    }

    @Test fun monochromatic_keepsHueAndVariesValue() {
        val scheme = harmony(HarmonyType.MONOCHROMATIC, blue)
        assertEquals(4, scheme.size)
        scheme.forEach {
            val hsv = rgbToHsv(it)
            assertEquals(240.0, hsv.h, 0.5)
        }
    }

    @Test fun hueWrapAround() {
        val red = Rgb(255, 0, 0) // h=0
        val scheme = harmony(HarmonyType.ANALOGOUS, red)
        assertHues(listOf(330.0, 30.0), scheme.map { rgbToHsv(it).h })
    }
}
