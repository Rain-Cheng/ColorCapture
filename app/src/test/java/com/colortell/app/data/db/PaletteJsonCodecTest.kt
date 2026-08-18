package com.colortell.app.data.db

import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * 色板收藏的纯逻辑单测：colorsJson 编解码。
 * Room 实体/DAO 行为依赖 Android 运行时，由编译期 KSP 校验 + 后续集成任务覆盖。
 */
class PaletteJsonCodecTest {

    @Test
    fun `encode colors to json array string`() {
        val json = PaletteJsonCodec.encode(listOf("#FF8A5C", "#06D6A0"))
        assertEquals("""["#FF8A5C","#06D6A0"]""", json)
    }

    @Test
    fun `encode empty list yields empty json array`() {
        assertEquals("[]", PaletteJsonCodec.encode(emptyList()))
    }

    @Test
    fun `decode json array back to colors`() {
        val colors = PaletteJsonCodec.decode("""["#FF8A5C","#06D6A0","#112233"]""")
        assertEquals(listOf("#FF8A5C", "#06D6A0", "#112233"), colors)
    }

    @Test
    fun `decode empty json array yields empty list`() {
        assertEquals(emptyList<String>(), PaletteJsonCodec.decode("[]"))
    }

    @Test
    fun `roundtrip preserves order and values`() {
        val original = listOf("#000000", "#FFFFFF", "#ABCDEF", "#123456")
        assertEquals(original, PaletteJsonCodec.decode(PaletteJsonCodec.encode(original)))
    }

    @Test
    fun `decode invalid json throws JSONException`() {
        assertThrows(JSONException::class.java) {
            PaletteJsonCodec.decode("not json")
        }
    }
}
