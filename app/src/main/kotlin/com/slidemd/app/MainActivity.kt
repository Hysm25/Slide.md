package com.slidemd.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.slidemd.app.theme.SlideMDTheme
import com.slidemd.app.ui.SlideMDApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            SlideMDTheme {
                SlideMDApp()
            }
        }
    }
}
