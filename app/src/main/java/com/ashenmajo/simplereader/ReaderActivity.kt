package com.ashenmajo.simplereader

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import com.ashenmajo.simplereader.ui.ReaderPage
import com.ashenmajo.simplereader.ui.theme.简阅Theme

class ReaderActivity : ComponentActivity() {

    companion object {
        const val EXTRA_URI = "extra_uri"
        const val EXTRA_TITLE = "extra_title"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val uri = intent.getStringExtra(EXTRA_URI)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "未知书籍"
        if (uri == null) {
            (this as Activity).finish()
            return
        }

        setContent {
            简阅Theme {
                ReaderPage(
                    modifier = Modifier,
                    uri = uri.toUri(),
                    title = title,
                )
            }
        }
    }
}
