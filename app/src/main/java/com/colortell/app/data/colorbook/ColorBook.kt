package com.colortell.app.data.colorbook

data class ColorEntry(val name: String, val hex: String, val alias: String = "")
data class ColorBook(val bookId: String, val bookName: String, val colors: List<ColorEntry>)
