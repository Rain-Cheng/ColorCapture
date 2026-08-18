package com.colortell.app

import android.content.Context
import com.colortell.app.core.color.CurrentColorStore
import com.colortell.app.data.db.PaletteRepository
import com.colortell.app.data.db.RealPaletteRepository

object AppContainer {
    val colorStore = CurrentColorStore()
    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    /** 懒加载：首次访问时创建，避免初始化顺序依赖。 */
    val paletteRepository: PaletteRepository by lazy { RealPaletteRepository(appContext) }
}
