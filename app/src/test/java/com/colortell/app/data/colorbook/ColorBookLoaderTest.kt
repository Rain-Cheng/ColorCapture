package com.colortell.app.data.colorbook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorBookLoaderTest {

    private val sample = """
        {"bookId":"test","bookName":"测试库","colors":[
          {"name":"胭脂","hex":"#9D2933","alias":"YANZHI"},
          {"name":"月白","hex":"#D6ECF0","alias":"YUEBAI"}
        ]}
    """.trimIndent()

    @Test
    fun parseBook() {
        val book = parseColorBook(sample)
        assertEquals("test", book.bookId)
        assertEquals(2, book.colors.size)
        assertEquals("#9D2933", book.colors[0].hex)
    }

    @Test
    fun searchByNameAliasAndHex() {
        val book = parseColorBook(sample)
        assertEquals(1, searchColors(listOf(book), "胭脂").size)
        assertEquals(1, searchColors(listOf(book), "yanzhi").size)   // 别名不区分大小写
        assertEquals(1, searchColors(listOf(book), "#d6ecf0").size)  // HEX 不区分大小写
        assertTrue(searchColors(listOf(book), "不存在").isEmpty())
    }
}
