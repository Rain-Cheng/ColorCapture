package com.colortell.app.core.color

data class Rgb(val r: Int, val g: Int, val b: Int) {
    init {
        require(r in 0..255 && g in 0..255 && b in 0..255) { "RGB components must be 0..255" }
    }
    fun toHex(): String = "#%02X%02X%02X".format(r, g, b)
}

data class Xyz(val x: Double, val y: Double, val z: Double)
data class Lab(val l: Double, val a: Double, val b: Double)
data class Lch(val l: Double, val c: Double, val h: Double)
data class Hsv(val h: Double, val s: Double, val v: Double) // h: 0..360, s/v: 0..1
data class Hsl(val h: Double, val s: Double, val l: Double) // h: 0..360, s/l: 0..1
data class Cmyk(val c: Double, val m: Double, val y: Double, val k: Double) // 0..1
