package com.colortell.app.core.color

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class Rgb(val r: Int, val g: Int, val b: Int) {
    init {
        require(r in 0..255 && g in 0..255 && b in 0..255) { "RGB components must be 0..255" }
    }
    fun toHex(): String = "#%02X%02X%02X".format(r, g, b)
}

// CIE XYZ，D65 白点，0..100 标度（Y=100 为参考白）
data class Xyz(val x: Double, val y: Double, val z: Double)
// CIELAB，D65 白点，L: 0..100，a/b 无固定范围
data class Lab(val l: Double, val a: Double, val b: Double)
// LCH(ab)，L 同 Lab，c >= 0，h 为 0..360 度
data class Lch(val l: Double, val c: Double, val h: Double) {
    init {
        require(c >= 0.0) { "Chroma must be >= 0" }
    }
}
data class Hsv(val h: Double, val s: Double, val v: Double) // h: 0..360, s/v: 0..1
data class Hsl(val h: Double, val s: Double, val l: Double) // h: 0..360, s/l: 0..1
data class Cmyk(val c: Double, val m: Double, val y: Double, val k: Double) // 0..1

/** 全局当前颜色（HEX，大写带#），贯穿四个功能页。 */
class CurrentColorStore {
    private val _current = MutableStateFlow("#FF8A5C")
    val current: StateFlow<String> = _current
    fun set(hex: String) { _current.value = hex.uppercase() }
}
