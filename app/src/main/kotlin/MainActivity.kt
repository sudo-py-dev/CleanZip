package com.cleanzip.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cleanzip.app.ui.theme.AppTheme
import com.cleanzip.app.ui.theme.Appearance

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val desk = (application as CleanZipApp).desk
        setContent { AppTheme(Appearance.SYSTEM) { AppRoot(desk) } }
    }
}
