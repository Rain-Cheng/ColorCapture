package com.colortell.app

import android.content.Context
import com.colortell.app.data.db.PaletteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** 全局当前颜色（HEX，大写带 #），贯穿四个功能页。 */
class CurrentColorStore {
    private val _current = MutableStateFlow("#FF8A5C")
    val current: StateFlow<String> = _current
    fun set(hex: String) { _current.value = hex.uppercase() }
}

object AppContainer {
    val colorStore = CurrentColorStore()
    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    /** 懒加载：首次访问时创建，避免初始化顺序依赖。 */
    val paletteRepository: PaletteRepository by lazy { PaletteRepository(appContext) }
}
