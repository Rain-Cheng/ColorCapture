package com.colortell.app.data.colorbook

import org.json.JSONObject

fun parseColorBook(json: String): ColorBook {
    val obj = JSONObject(json)
    val arr = obj.getJSONArray("colors")
    val colors = (0 until arr.length()).map { i ->
        val c = arr.getJSONObject(i)
        ColorEntry(
            name = c.getString("name"),
            hex = c.getString("hex").uppercase(),
            alias = c.optString("alias", ""),
        )
    }
    return ColorBook(obj.getString("bookId"), obj.getString("bookName"), colors)
}

/** 按名称/别名/HEX 子串匹配，忽略大小写。 */
fun searchColors(books: List<ColorBook>, query: String): List<Pair<ColorBook, ColorEntry>> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return emptyList()
    return books.flatMap { book ->
        book.colors
            .filter { it.name.lowercase().contains(q) || it.alias.lowercase().contains(q) || it.hex.lowercase().contains(q) }
            .map { book to it }
    }
}
