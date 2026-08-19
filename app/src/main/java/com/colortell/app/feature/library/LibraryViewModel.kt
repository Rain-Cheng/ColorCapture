package com.colortell.app.feature.library

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.colortell.app.AppContainer
import com.colortell.app.data.colorbook.ColorBook
import com.colortell.app.data.colorbook.ColorBookRepository
import com.colortell.app.data.colorbook.ColorEntry
import com.colortell.app.data.colorbook.searchColors

class LibraryViewModel(app: Application) : AndroidViewModel(app) {

    val books: List<ColorBook> = ColorBookRepository.books(app)
    var selectedBook by mutableIntStateOf(0)
    var query by mutableStateOf("")
    var detail by mutableStateOf<ColorEntry?>(null)

    val searchResults: List<Pair<ColorBook, ColorEntry>>
        get() = searchColors(books, query)

    fun setAsCurrent(hex: String) = AppContainer.colorStore.set(hex)
}
