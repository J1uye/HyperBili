package com.j1uye.hyperbili

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.j1uye.hyperbili.ui.HyperBiliApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as HyperBiliApplication
        setContent {
            HyperBiliApp(app = app)
        }
    }
}
