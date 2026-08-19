package com.colortell.app.feature.tools

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.colortell.app.AppContainer
import com.colortell.app.core.color.Cmyk
import com.colortell.app.core.color.Hsl
import com.colortell.app.core.color.Hsv
import com.colortell.app.core.color.Lab
import com.colortell.app.core.color.Lch
import com.colortell.app.core.color.Rgb
import com.colortell.app.core.color.cmykToRgb
import com.colortell.app.core.color.deltaE2000
import com.colortell.app.core.color.deltaE76
import com.colortell.app.core.color.hexToRgb
import com.colortell.app.core.color.hslToRgb
import com.colortell.app.core.color.hsvToRgb
import com.colortell.app.core.color.labToLch
import com.colortell.app.core.color.labToRgb
import com.colortell.app.core.color.lchToLab
import com.colortell.app.core.color.rgbToCmyk
import com.colortell.app.core.color.rgbToHsl
import com.colortell.app.core.color.rgbToHsv
import com.colortell.app.core.color.rgbToLab
import com.colortell.app.data.colorbook.ColorBookRepository
import com.colortell.app.data.colorbook.ColorEntry

enum class EditSource { HEX, RGB, LAB, LCH, CMYK, HSV, HSL }

class ToolsViewModel(app: Application) : AndroidViewModel(app) {

    private val store = AppContainer.colorStore
    private var currentRgb: Rgb = hexToRgb(store.current.value)

    var hexField by mutableStateOf(currentRgb.toHex())
    var rgbField by mutableStateOf("${currentRgb.r}, ${currentRgb.g}, ${currentRgb.b}")
    var labField by mutableStateOf("")
    var lchField by mutableStateOf("")
    var cmykField by mutableStateOf("")
    var hsvField by mutableStateOf("")
    var hslField by mutableStateOf("")

    init { syncAll(EditSource.HEX) }

    fun onFieldEdit(source: EditSource, text: String) {
        val rgb: Rgb? = try {
            when (source) {
                EditSource.HEX -> hexToRgb(text)
                EditSource.RGB -> parseRgb(text)
                EditSource.LAB -> labToRgb(parseLab(text))
                EditSource.LCH -> labToRgb(lchToLab(parseLch(text)))
                EditSource.CMYK -> cmykToRgb(parseCmyk(text))
                EditSource.HSV -> hsvToRgb(parseHsv(text))
                EditSource.HSL -> hslToRgb(parseHsl(text))
            }
        } catch (e: Exception) { null }
        if (rgb == null) {
            when (source) {
                EditSource.HEX -> hexField = text
                EditSource.RGB -> rgbField = text
                EditSource.LAB -> labField = text
                EditSource.LCH -> lchField = text
                EditSource.CMYK -> cmykField = text
                EditSource.HSV -> hsvField = text
                EditSource.HSL -> hslField = text
            }
            return
        }
        currentRgb = rgb
        store.set(rgb.toHex())
        syncAll(source)
    }

    private fun syncAll(skip: EditSource) {
        val rgb = currentRgb
        if (skip != EditSource.HEX) hexField = rgb.toHex()
        if (skip != EditSource.RGB) rgbField = "${rgb.r}, ${rgb.g}, ${rgb.b}"
        val lab = rgbToLab(rgb)
        if (skip != EditSource.LAB) labField = f1(lab.l) + ", " + f1(lab.a) + ", " + f1(lab.b)
        val lch = labToLch(lab)
        if (skip != EditSource.LCH) lchField = f1(lch.l) + ", " + f1(lch.c) + ", " + f1(lch.h)
        val cmyk = rgbToCmyk(rgb)
        if (skip != EditSource.CMYK) cmykField = p(cmyk.c) + ", " + p(cmyk.m) + ", " + p(cmyk.y) + ", " + p(cmyk.k)
        val hsv = rgbToHsv(rgb)
        if (skip != EditSource.HSV) hsvField = f1(hsv.h) + ", " + p(hsv.s) + ", " + p(hsv.v)
        val hsl = rgbToHsl(rgb)
        if (skip != EditSource.HSL) hslField = f1(hsl.h) + ", " + p(hsl.s) + ", " + p(hsl.l)
    }

    private fun f1(v: Double) = "%.1f".format(v)
    private fun p(v: Double) = "%.1f%%".format(v * 100)

    private fun nums(text: String): List<Double> =
        text.replace("%", "").split(",").map { it.trim().toDouble() }

    private fun parseRgb(t: String): Rgb {
        val n = nums(t); require(n.size == 3)
        return Rgb(n[0].toInt(), n[1].toInt(), n[2].toInt())
    }
    private fun parseLab(t: String): Lab { val n = nums(t); require(n.size == 3); return Lab(n[0], n[1], n[2]) }
    private fun parseLch(t: String): Lch { val n = nums(t); require(n.size == 3); return Lch(n[0], n[1], n[2]) }
    private fun parseCmyk(t: String): Cmyk { val n = nums(t); require(n.size == 4); return Cmyk(n[0] / 100, n[1] / 100, n[2] / 100, n[3] / 100) }
    private fun parseHsv(t: String): Hsv { val n = nums(t); require(n.size == 3); return Hsv(n[0], n[1] / 100, n[2] / 100) }
    private fun parseHsl(t: String): Hsl { val n = nums(t); require(n.size == 3); return Hsl(n[0], n[1] / 100, n[2] / 100) }

    // ---------- 色差 ----------
    var colorA by mutableStateOf("#FFFFFF")
    var colorB by mutableStateOf("#000000")

    fun deltaEResult(): Pair<Double, Double>? = try {
        val labA = rgbToLab(hexToRgb(colorA)); val labB = rgbToLab(hexToRgb(colorB))
        deltaE2000(labA, labB) to deltaE76(labA, labB)
    } catch (e: Exception) { null }

    // ---------- 最近颜色 ----------
    var queryColor by mutableStateOf(store.current.value)
    var nearest by mutableStateOf<List<Triple<Double, String, ColorEntry>>>(emptyList()) // (dE, bookName, entry)

    fun findNearest() {
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val books = ColorBookRepository.books(getApplication())
                val target = rgbToLab(hexToRgb(queryColor))
                nearest = books.flatMap { book ->
                    book.colors.map { entry ->
                        val dE = deltaE2000(target, rgbToLab(hexToRgb(entry.hex)))
                        Triple(dE, book.bookName, entry)
                    }
                }.sortedBy { it.first }.take(3)
            } catch (_: Exception) {
                nearest = emptyList()
            }
        }
    }
}
