package com.colortell.app.data.db

import android.content.Context
import com.colortell.app.core.color.hexToRgb
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

data class SavedPalette(val id: Long, val name: String, val colors: List<String>, val createdAt: Long)

/** colorsJson 与颜色列表之间的编解码（纯逻辑，可单测）。 */
object PaletteJsonCodec {
    fun encode(colors: List<String>): String {
        val arr = JSONArray()
        colors.forEach { arr.put(it) }
        return arr.toString()
    }

    fun decode(colorsJson: String): List<String> {
        val arr = JSONArray(colorsJson)
        return (0 until arr.length()).map { arr.getString(it) }
    }
}

class PaletteRepository(context: Context) {
    private val dao = AppDatabase.get(context).paletteDao()

    fun palettes(): Flow<List<SavedPalette>> = dao.observeAll().map { list ->
        list.mapNotNull { e ->
            runCatching {
                val colors = PaletteJsonCodec.decode(e.colorsJson)
                // 除 JSON 结构外再校验每个色值均为合法 HEX，
                // 脏数据行直接丢弃，避免 UI 层 hexToRgb 崩溃
                require(colors.all { runCatching { hexToRgb(it) }.isSuccess }) { "Invalid HEX in palette ${e.id}" }
                SavedPalette(e.id, e.name, colors, e.createdAt)
            }.getOrNull()
        }
    }

    suspend fun save(name: String, colors: List<String>) {
        dao.insert(
            PaletteEntity(
                name = name,
                colorsJson = PaletteJsonCodec.encode(colors),
                createdAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun rename(id: Long, name: String) = dao.rename(id, name)

    suspend fun delete(id: Long) = dao.delete(id)
}
