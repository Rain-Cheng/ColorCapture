package com.colortell.app.feature.palette

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.colortell.app.AppContainer
import com.colortell.app.core.color.HarmonyType
import com.colortell.app.core.color.Rgb
import com.colortell.app.core.color.harmony
import com.colortell.app.core.color.hexToRgb
import com.colortell.app.data.db.SavedPalette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PaletteViewModel(app: Application) : AndroidViewModel(app) {

    private val store = AppContainer.colorStore

    val baseHex: StateFlow<String> = store.current

    val savedPalettes = AppContainer.paletteRepository.palettes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var saveMessage by mutableStateOf<String?>(null)

    fun schemesFor(hex: String): Map<HarmonyType, List<Rgb>> {
        val base = hexToRgb(hex)
        return HarmonyType.entries.associateWith { harmony(it, base) }
    }

    fun saveScheme(hex: String, type: HarmonyType) {
        val colors = listOf(hex) + schemesFor(hex)[type].orEmpty().map { it.toHex() }
        val name = "${type.label} " + SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date())
        viewModelScope.launch {
            AppContainer.paletteRepository.save(name, colors)
            saveMessage = "已保存：$name"
        }
    }

    fun deletePalette(p: SavedPalette) {
        viewModelScope.launch { AppContainer.paletteRepository.delete(p.id) }
    }

    fun renamePalette(p: SavedPalette, name: String) {
        viewModelScope.launch { AppContainer.paletteRepository.rename(p.id, name) }
    }

    fun setBase(hex: String) = store.set(hex)
}
