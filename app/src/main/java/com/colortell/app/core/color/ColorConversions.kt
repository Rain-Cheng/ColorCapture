package com.colortell.app.core.color

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// ---------- 通用 ----------
private fun normHue(h: Double) = ((h % 360.0) + 360.0) % 360.0

// ---------- HEX ----------
fun hexToRgb(hex: String): Rgb {
    val h = hex.trim().removePrefix("#")
    require(h.length == 6) { "Invalid HEX: $hex" }
    require(h.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) { "Invalid HEX: $hex" }
    return Rgb(h.substring(0, 2).toInt(16), h.substring(2, 4).toInt(16), h.substring(4, 6).toInt(16))
}
fun rgbToHex(rgb: Rgb): String = rgb.toHex()

// ---------- sRGB <-> XYZ (D65, 0..100) ----------
private fun srgbToLinear(v: Int): Double {
    val c = v / 255.0
    return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
}
private fun linearToSrgb(c: Double): Int {
    val v = if (c <= 0.0031308) c * 12.92 else 1.055 * c.pow(1 / 2.4) - 0.055
    return min(255, max(0, (v * 255).roundToInt()))
}

fun rgbToXyz(rgb: Rgb): Xyz {
    val r = srgbToLinear(rgb.r); val g = srgbToLinear(rgb.g); val b = srgbToLinear(rgb.b)
    return Xyz(
        x = (0.4124564 * r + 0.3575761 * g + 0.1804375 * b) * 100,
        y = (0.2126729 * r + 0.7151522 * g + 0.0721750 * b) * 100,
        z = (0.0193339 * r + 0.1191920 * g + 0.9503041 * b) * 100,
    )
}
fun xyzToRgb(xyz: Xyz): Rgb {
    val x = xyz.x / 100; val y = xyz.y / 100; val z = xyz.z / 100
    return Rgb(
        linearToSrgb(3.2404542 * x - 1.5371385 * y - 0.4985314 * z),
        linearToSrgb(-0.9692660 * x + 1.8760108 * y + 0.0415560 * z),
        linearToSrgb(0.0556434 * x - 0.2040259 * y + 1.0572252 * z),
    )
}

// ---------- XYZ <-> Lab (D65 white point) ----------
private const val XN = 95.047; private const val YN = 100.0; private const val ZN = 108.883
private const val EPSILON = 216.0 / 24389.0
private const val KAPPA = 24389.0 / 27.0

private fun fLab(t: Double) = if (t > EPSILON) t.pow(1.0 / 3.0) else (KAPPA * t + 16.0) / 116.0
private fun fLabInv(t: Double) = if (t.pow(3.0) > EPSILON) t.pow(3.0) else (116.0 * t - 16.0) / KAPPA

fun xyzToLab(xyz: Xyz): Lab {
    val fx = fLab(xyz.x / XN); val fy = fLab(xyz.y / YN); val fz = fLab(xyz.z / ZN)
    return Lab(l = 116.0 * fy - 16.0, a = 500.0 * (fx - fy), b = 200.0 * (fy - fz))
}
fun labToXyz(lab: Lab): Xyz {
    val fy = (lab.l + 16.0) / 116.0
    val fx = fy + lab.a / 500.0
    val fz = fy - lab.b / 200.0
    return Xyz(x = fLabInv(fx) * XN, y = fLabInv(fy) * YN, z = fLabInv(fz) * ZN)
}

fun rgbToLab(rgb: Rgb): Lab = xyzToLab(rgbToXyz(rgb))
fun labToRgb(lab: Lab): Rgb = xyzToRgb(labToXyz(lab))

// ---------- Lab <-> LCH ----------
fun labToLch(lab: Lab): Lch {
    val c = sqrt(lab.a * lab.a + lab.b * lab.b)
    var h = Math.toDegrees(atan2(lab.b, lab.a))
    if (h < 0) h += 360.0
    return Lch(lab.l, c, h)
}
fun lchToLab(lch: Lch): Lab {
    val rad = Math.toRadians(normHue(lch.h))
    return Lab(lch.l, lch.c * cos(rad), lch.c * sin(rad))
}

// ---------- RGB <-> HSV ----------
fun rgbToHsv(rgb: Rgb): Hsv {
    val r = rgb.r / 255.0; val g = rgb.g / 255.0; val b = rgb.b / 255.0
    val mx = max(r, max(g, b)); val mn = min(r, min(g, b)); val d = mx - mn
    val h = when {
        d == 0.0 -> 0.0
        mx == r -> 60.0 * (((g - b) / d) % 6.0)
        mx == g -> 60.0 * (((b - r) / d) + 2.0)
        else -> 60.0 * (((r - g) / d) + 4.0)
    }.let { if (it < 0) it + 360.0 else it }
    val s = if (mx == 0.0) 0.0 else d / mx
    return Hsv(h, s, mx)
}
fun hsvToRgb(hsv: Hsv): Rgb {
    val c = hsv.v * hsv.s
    val hp = normHue(hsv.h) / 60.0
    val x = c * (1 - kotlin.math.abs(hp % 2 - 1))
    val (r1, g1, b1) = when (hp.toInt()) {
        0 -> Triple(c, x, 0.0); 1 -> Triple(x, c, 0.0); 2 -> Triple(0.0, c, x)
        3 -> Triple(0.0, x, c); 4 -> Triple(x, 0.0, c); else -> Triple(c, 0.0, x)
    }
    val m = hsv.v - c
    return Rgb(((r1 + m) * 255).roundToInt(), ((g1 + m) * 255).roundToInt(), ((b1 + m) * 255).roundToInt())
}

// ---------- RGB <-> HSL ----------
fun rgbToHsl(rgb: Rgb): Hsl {
    val r = rgb.r / 255.0; val g = rgb.g / 255.0; val b = rgb.b / 255.0
    val mx = max(r, max(g, b)); val mn = min(r, min(g, b)); val d = mx - mn
    val l = (mx + mn) / 2
    val h = when {
        d == 0.0 -> 0.0
        mx == r -> 60.0 * (((g - b) / d) % 6.0)
        mx == g -> 60.0 * (((b - r) / d) + 2.0)
        else -> 60.0 * (((r - g) / d) + 4.0)
    }.let { if (it < 0) it + 360.0 else it }
    val s = if (d == 0.0) 0.0 else d / (1 - kotlin.math.abs(2 * l - 1))
    return Hsl(h, s, l)
}
fun hslToRgb(hsl: Hsl): Rgb {
    val c = (1 - kotlin.math.abs(2 * hsl.l - 1)) * hsl.s
    val hp = normHue(hsl.h) / 60.0
    val x = c * (1 - kotlin.math.abs(hp % 2 - 1))
    val (r1, g1, b1) = when (hp.toInt()) {
        0 -> Triple(c, x, 0.0); 1 -> Triple(x, c, 0.0); 2 -> Triple(0.0, c, x)
        3 -> Triple(0.0, x, c); 4 -> Triple(x, 0.0, c); else -> Triple(c, 0.0, x)
    }
    val m = hsl.l - c / 2
    return Rgb(((r1 + m) * 255).roundToInt(), ((g1 + m) * 255).roundToInt(), ((b1 + m) * 255).roundToInt())
}

// ---------- RGB <-> CMYK (简单 max 模型) ----------
fun rgbToCmyk(rgb: Rgb): Cmyk {
    val r = rgb.r / 255.0; val g = rgb.g / 255.0; val b = rgb.b / 255.0
    val k = 1 - max(r, max(g, b))
    if (k >= 1.0) return Cmyk(0.0, 0.0, 0.0, 1.0)
    return Cmyk((1 - r - k) / (1 - k), (1 - g - k) / (1 - k), (1 - b - k) / (1 - k), k)
}
fun cmykToRgb(cmyk: Cmyk): Rgb {
    fun ch(c: Double) = (255 * (1 - c) * (1 - cmyk.k)).roundToInt().coerceIn(0, 255)
    return Rgb(ch(cmyk.c), ch(cmyk.m), ch(cmyk.y))
}
