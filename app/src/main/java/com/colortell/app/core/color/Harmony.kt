package com.colortell.app.core.color

enum class HarmonyType(val label: String) {
    COMPLEMENTARY("互补色"),
    ANALOGOUS("类似色"),
    MONOCHROMATIC("单色系"),
    TRIADIC("三角色"),
    SPLIT_COMPLEMENTARY("分裂互补"),
}

private fun rotateHue(rgb: Rgb, degrees: Double): Rgb {
    val hsv = rgbToHsv(rgb)
    val h = (hsv.h + degrees) % 360.0
    return hsvToRgb(hsv.copy(h = if (h < 0) h + 360 else h))
}

/**
 * 返回搭配色列表（不含基准色本身，且互不重复）。
 * 单色系返回恰好 4 个同色相、明度阶梯不同的颜色。
 * 注意：无彩色基准色（s=0 的灰/黑/白）下，色相旋转对其无效，
 * 色相类方案（互补/类似/三角/分裂互补）将返回空列表。
 */
fun harmony(type: HarmonyType, base: Rgb): List<Rgb> = when (type) {
    HarmonyType.COMPLEMENTARY -> listOf(rotateHue(base, 180.0))
    HarmonyType.ANALOGOUS -> listOf(rotateHue(base, -30.0), rotateHue(base, 30.0))
    HarmonyType.TRIADIC -> listOf(rotateHue(base, 120.0), rotateHue(base, 240.0))
    HarmonyType.SPLIT_COMPLEMENTARY -> listOf(rotateHue(base, 150.0), rotateHue(base, 210.0))
    HarmonyType.MONOCHROMATIC -> {
        val hsv = rgbToHsv(base)
        val candidates = listOf(0.25, 0.45, 0.65, 0.85, 1.0)
            .filter { v -> kotlin.math.abs(v - hsv.v) > 1e-3 }
            .map { v -> hsvToRgb(hsv.copy(v = v)) }
            .filter { it != base }
            .distinct()
        candidates.take(4)
    }
}.filter { it != base }.distinct()
