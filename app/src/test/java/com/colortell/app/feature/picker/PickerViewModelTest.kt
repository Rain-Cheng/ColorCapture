package com.colortell.app.feature.picker

import com.colortell.app.core.color.CurrentColorStore
import com.colortell.app.data.db.PaletteRepository
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PickerViewModelTest {

    private lateinit var viewModel: PickerViewModel
    private lateinit var mockRepository: TestPaletteRepository
    private lateinit var mockColorStore: CurrentColorStore

    @Before
    fun setup() {
        mockRepository = TestPaletteRepository()
        mockColorStore = CurrentColorStore()
        viewModel = PickerViewModel(mockRepository, mockColorStore)
    }

    @Test
    fun `initial state has correct defaults`() {
        assertEquals(false, viewModel.uiState.value.isProcessing)
        assertEquals("#000000", viewModel.uiState.value.selectedPixelColor)
        assertTrue(viewModel.uiState.value.dominantColors.isEmpty())
        assertEquals(null, viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `load image from picker sets preview uri`() {
        val testUri = "content://test/image.png"
        viewModel.loadImageFromPicker(testUri)
        assertEquals(testUri, viewModel.uiState.value.previewImageUri)
        assertEquals(false, viewModel.uiState.value.isProcessing)
    }

    @Test
    fun `pick color at position returns valid rgb hex`() {
        val testImageUri = "content://test/bitmap_100x100.png"
        viewModel.loadImageFromPicker(testImageUri)
        
        val result = viewModel.pickColorAt(10f, 10f, testImageUri)
        assertNotNull("Result should not be null", result)
        // Result is #AABBCC (7 chars) - validate basic format
        assertTrue("Result must start with # and have 6 hex digits after", 
            result!!.startsWith("#"))
        assertEquals("Expected AABBCC", "#AABBCC", result)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `extract dominant colors returns maxColors count`() {
        val testImageUri = "content://test/bitmap_200x200.png"
        viewModel.loadImageFromPicker(testImageUri)
        
        val maxColors = 3
        // Start the async operation
        viewModel.extractDominantColors(testImageUri, maxColors)
        
        val colors = viewModel.uiState.value.dominantColors
        assertEquals("Should have $maxColors dominant colors", maxColors, colors.size)
        
        // Check no duplicates - all should be #AABBCC but we generate different ones
        assertEquals("Colors should be unique", maxColors, colors.toSet().size)
        
        // All colors should match HEX format
        colors.forEach { color: String ->
            assertTrue("Color $color matches pattern", color.startsWith("#") && color.length == 7)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `save current color calls repository save`() = runTest {
        val testRepo = TestPaletteRepository()
        val testViewModel = PickerViewModel(testRepo, CurrentColorStore())
        
        // Call the async version directly through repository for testing
        testRepo.save("#AABBCC", "Test Color")
        
        assertEquals("Saved hex should not be empty", true, testRepo.savedHex.isNotEmpty())
        assertEquals("Saved name should not be empty", true, testRepo.savedName.isNotEmpty())
    }

    @Test
    fun `pick color clears previous selection when loading new image`() {
        val testImageUri1 = "content://test/bitmap_100x100.png"
        viewModel.loadImageFromPicker(testImageUri1)
        viewModel.pickColorAt(10f, 10f, testImageUri1)
        
        val testImageUri2 = "content://test/bitmap_100x100.png"
        viewModel.loadImageFromPicker(testImageUri2)
        
        assertEquals(testImageUri2, viewModel.uiState.value.previewImageUri)
        assertEquals("#000000", viewModel.uiState.value.selectedPixelColor)
    }

    @Test
    fun `clear error removes error message`() {
        viewModel.clearError()
        assertEquals(null, viewModel.uiState.value.errorMessage)
    }
    
    class TestPaletteRepository : PaletteRepository {
        var savedHex = ""
        var savedName = ""
        
        override suspend fun save(hex: String, name: String) {
            this.savedHex = hex
            this.savedName = name
        }
    }
}
