package com.colortell.app.core.color

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorConversionsTest {

    private fun assertClose(expected: Double, actual: Double, eps: Double = 0.6) =
        assertTrue("expected $expected got $actual", kotlin.math.abs(expected - actual) <= eps)

    @Test fun hexRoundTrip() {
        assertEquals("#FF8A5C", rgbToHex(hexToRgb("#FF8A5C")))
        assertEquals("#000000", rgbToHex(hexToRgb("#000000")))
        assertEquals("#FFFFFF", rgbToHex(hexToRgb("ffffff")))
    }

    @Test fun rgbToXyz_red() {
        val xyz = rgbToXyz(Rgb(255, 0, 0))
        assertClose(41.24, xyz.x, 0.01)
        assertClose(21.26, xyz.y, 0.01)
        assertClose(1.93, xyz.z, 0.01)
    }

    @Test fun xyzRoundTrip() {
        val src = Rgb(18, 150, 220)
        val back = xyzToRgb(rgbToXyz(src))
        assertEquals(src, back)
    }

    @Test fun rgbToLab_red() {
        val lab = rgbToLab(Rgb(255, 0, 0))
        assertClose(53.23, lab.l, 0.1)
        assertClose(80.11, lab.a, 0.1)
        assertClose(67.22, lab.b, 0.1)
    }

    @Test fun labRoundTrip() {
        val src = Rgb(255, 138, 92)
        val back = labToRgb(rgbToLab(src))
        assertEquals(src, back)
    }

    @Test fun labToLch_roundTrip() {
        val lab = Lab(60.0, 30.0, -20.0)
        val lch = labToLch(lab)
        val back = lchToLab(lch)
        assertClose(lab.l, back.l, 1e-9)
        assertClose(lab.a, back.a, 1e-9)
        assertClose(lab.b, back.b, 1e-9)
    }

    @Test fun hsvRoundTrip_andKnownValues() {
        val hsv = rgbToHsv(Rgb(255, 0, 0))
        assertClose(0.0, hsv.h, 1e-9)
        assertClose(1.0, hsv.s, 1e-9)
        assertClose(1.0, hsv.v, 1e-9)
        assertEquals(Rgb(255, 0, 0), hsvToRgb(hsv))
        assertEquals(Rgb(18, 150, 220), hsvToRgb(rgbToHsv(Rgb(18, 150, 220))))
    }

    @Test fun hslRoundTrip() {
        assertEquals(Rgb(18, 150, 220), hslToRgb(rgbToHsl(Rgb(18, 150, 220))))
    }

    @Test fun cmykRoundTrip() {
        assertEquals(Rgb(255, 138, 92), cmykToRgb(rgbToCmyk(Rgb(255, 138, 92))))
        assertEquals(Rgb(0, 0, 0), cmykToRgb(rgbToCmyk(Rgb(0, 0, 0))))
    }

    @Test fun luminanceOfWhiteIs100() {
        assertClose(100.0, rgbToLab(Rgb(255, 255, 255)).l, 0.01)
    }

    @Test fun labToLch_knownValues_fourthQuadrant() {
        val lch = labToLch(Lab(60.0, 30.0, -20.0))
        assertClose(60.0, lch.l, 1e-9)
        assertClose(36.056, lch.c, 0.01)
        assertClose(326.31, lch.h, 0.01)
    }

    @Test fun rgbToHsv_gray() {
        val hsv = rgbToHsv(Rgb(128, 128, 128))
        assertClose(0.0, hsv.h, 0.01)
        assertClose(0.0, hsv.s, 0.01)
        assertClose(0.502, hsv.v, 0.01)
    }
}
