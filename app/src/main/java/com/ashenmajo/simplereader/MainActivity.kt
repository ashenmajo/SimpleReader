package com.ashenmajo.simplereader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ashenmajo.simplereader.ui.MainScreen
import com.ashenmajo.simplereader.ui.theme.简阅Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            简阅Theme {
                MainScreen()
            }
        }
    }
}
