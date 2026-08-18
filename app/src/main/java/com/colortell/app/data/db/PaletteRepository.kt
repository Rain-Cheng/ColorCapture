package com.colortell.app.data.db

import android.content.Context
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

interface PaletteRepository {
    suspend fun save(hex: String, name: String)
}

class RealPaletteRepository(context: Context) : PaletteRepository {
    private val dao = AppDatabase.get(context).paletteDao()

    override suspend fun save(hex: String, name: String) {
        dao.insert(
            PaletteEntity(
                name = name,
                colorsJson = PaletteJsonCodec.encode(listOf(hex)),
                createdAt = System.currentTimeMillis(),
            )
        )
    }
}
