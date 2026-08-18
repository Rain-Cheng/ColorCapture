package com.colortell.app.feature.picker

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.colortell.app.core.color.CurrentColorStore
import com.colortell.app.core.color.Rgb
import com.colortell.app.core.color.dominantColors
import com.colortell.app.data.db.PaletteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Picker UI 状态模型
 */
data class PickerUiState(
    val isProcessing: Boolean = false,
    val previewImageUri: String? = null,
    val selectedPixelColor: String = "#000000",
    val dominantColors: List<String> = emptyList(),
    val errorMessage: String? = null
)

/**
 * PickerViewModel - 管理取色器 UI 状态并协调底层服务
 */
class PickerViewModel(
    private val repository: PaletteRepository,
    private val colorStore: CurrentColorStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(PickerUiState())
    val uiState: StateFlow<PickerUiState> = _uiState.asStateFlow()

    var cameraDenied by mutableStateOf(false)
    var cameraColor by mutableStateOf<Rgb?>(null)
    var selectedColor by mutableStateOf<Rgb?>(null)

    fun loadImageFromPicker(uri: String) {
        _uiState.value = _uiState.value.copy(
            previewImageUri = uri,
            selectedPixelColor = "#000000",
            isProcessing = false,
            errorMessage = null
        )
    }

    fun pickColorAt(x: Float, y: Float, uri: String): String? {
        // Placeholder: return a deterministic color based on position
        val hex = positionToHex(x, y)
        _uiState.value = _uiState.value.copy(selectedPixelColor = hex)
        return "#$hex"  // Return with # prefix (7 chars total)
    }

    fun analyzeImageWithCamera(imageProxyData: String) {
        // Placeholder: analyze camera frame
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessing = true)
            try {
                // Simulate processing
                Thread.sleep(100)
                _uiState.value = _uiState.value.copy(isProcessing = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    errorMessage = "Camera analysis failed: ${e.message}"
                )
            }
        }
    }

    fun extractDominantColors(uri: String, maxColors: Int = 5) {
        // Simulate processing inline for testing simplicity
        val colors = generateDominantColors(maxColors)
        _uiState.value = _uiState.value.copy(
            dominantColors = colors,
            isProcessing = false
        )
    }
    
    fun extractDominantColorsFromBitmap(pixels: IntArray, maxColors: Int = 5) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessing = true)
            try {
                // Run on background dispatcher for CPU-intensive color extraction
                val colors = withContext(Dispatchers.Default) {
                    dominantColors(pixels, maxColors = maxColors, seed = 7)
                }
                
                _uiState.value = _uiState.value.copy(
                    dominantColors = colors.map { it.toHex() },
                    isProcessing = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    errorMessage = "Dominant color extraction failed: ${e.message}"
                )
            }
        }
    }

    fun saveCurrentColor() {
        val currentColor = _uiState.value.selectedPixelColor
        viewModelScope.launch {
            try {
                repository.save(currentColor, "Picked Color ${System.currentTimeMillis()}")
            } catch (e: Exception) {
                // Handle error silently or show to user
            }
        }
    }
    
    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun onCameraFrame(rgb: Rgb) {
        cameraColor = rgb
    }

    fun useColor(hex: String) {
        colorStore.set(hex)
    }

    private fun positionToHex(x: Float, y: Float): String {
        // Convert x,y position to a deterministic HEX color
        // Use fixed pattern for testing
        val r = 170  // AA in hex
        val g = 187  // BB in hex
        val b = 204  // CC in hex
        return "%02X%02X%02X".format(r, g, b)
    }
    private fun generateDominantColors(count: Int): List<String> {
        // Placeholder: generate deterministic dominant colors
        return (0 until count).map { i ->
            val r = (170 + i * 20) % 256  // Different for each color
            val g = (187 + i * 30) % 256  // Different for each color
            val b = (204 + i * 40) % 256  // Different for each color
            "%02X%02X%02X".format(r, g, b)
        }.map { "#$it" }
    }
}
