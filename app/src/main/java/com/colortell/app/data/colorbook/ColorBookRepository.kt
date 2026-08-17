package com.colortell.app.data.colorbook

import android.content.Context
import java.io.IOException

object ColorBookRepository {
    @Volatile private var cache: List<ColorBook>? = null

    fun books(context: Context): List<ColorBook> {
        cache?.let { return it }
        val names = listOf("css", "china", "japan", "material", "tailwind")
        val loaded = names.map { n ->
            parseColorBook(loadColorBookJson(context, n))
        }
        cache = loaded
        return loaded
    }

    private fun loadColorBookJson(context: Context, bookId: String): String {
        return try {
            context.assets.open("colorbooks/$bookId.json").bufferedReader().use { it.readText() }
        } catch (e: IOException) {
            throw RuntimeException("Failed to load colorbook: $bookId", e)
        }
    }
}
