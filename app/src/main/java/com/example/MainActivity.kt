package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.data.YouTubeParser
import com.example.ui.TubeBoxApp
import com.example.ui.TubeBoxViewModel
import com.example.ui.theme.TubeBoxTheme

class MainActivity : ComponentActivity() {
  private val viewModel: TubeBoxViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // Light editorial edge-to-edge system bars matching #F7F7F5 canvas
    enableEdgeToEdge(
      statusBarStyle =
        SystemBarStyle.light(
          android.graphics.Color.TRANSPARENT,
          android.graphics.Color.TRANSPARENT,
        ),
      navigationBarStyle =
        SystemBarStyle.light(
          android.graphics.Color.TRANSPARENT,
          android.graphics.Color.TRANSPARENT,
        ),
    )
    handleShareIntent(intent)

    setContent {
      TubeBoxTheme {
        TubeBoxApp(viewModel = viewModel)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleShareIntent(intent)
  }

  private fun handleShareIntent(intent: Intent?) {
    if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
      val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
      if (!shared.isNullOrBlank()) {
        val extracted = YouTubeParser.extractUrlFromText(shared)
        viewModel.setPendingSharedUrl(extracted)
      }
    }
  }
}
