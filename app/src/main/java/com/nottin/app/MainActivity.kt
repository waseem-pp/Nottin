package com.nottin.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.nottin.app.data.Prefs
import com.nottin.app.ui.AppRoot
import com.nottin.app.ui.theme.NottinTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Prefs.init(applicationContext)
        setContent { NottinTheme { AppRoot() } }
    }
}