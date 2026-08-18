package com.colortell.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.colortell.app.ui.navigation.ColorTellApp
import com.colortell.app.ui.theme.ColorTellTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppContainer.init(applicationContext)
        setContent {
            ColorTellTheme {
                ColorTellApp()
            }
        }
    }
}
