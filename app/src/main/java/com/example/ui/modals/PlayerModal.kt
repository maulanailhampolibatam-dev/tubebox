package com.example.ui.modals

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ChannelWithCount
import com.example.data.VideoItemDisplay
import com.example.data.VideoItemEntity

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PlayerModal(
  display: VideoItemDisplay,
  channels: List<ChannelWithCount>,
  availableTags: List<String>,
  onToggleWatched: (VideoItemEntity) -> Unit,
  onUpdateDetails: (VideoItemEntity, String, String, String, String) -> Unit,
  onRequestDelete: (VideoItemDisplay) -> Unit,
  onNotify: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val item = display.item
  var isEditing by remember(item.id) { mutableStateOf(false) }

  var editTitle by remember(item.id, item.title) { mutableStateOf(item.title) }
  var editNote by remember(item.id, item.note) { mutableStateOf(item.note) }
  var editChannel by remember(item.id, display.channelName) {
    mutableStateOf(if (display.channelName == "Tanpa Channel") "" else display.channelName)
  }
  var editTag by remember(item.id, item.tag) { mutableStateOf(item.tag) }

  val webView =
    remember(item.id, item.embedUrl) {
      WebView(context).apply {
        layoutParams =
          ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
          )
        setBackgroundColor(android.graphics.Color.BLACK)
        settings.apply {
          javaScriptEnabled = true
          domStorageEnabled = true
          mediaPlaybackRequiresUserGesture = false
          loadWithOverviewMode = true
          useWideViewPort = true
          mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        }
        webChromeClient = WebChromeClient()
        webViewClient =
          object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
              view: WebView?,
              request: WebResourceRequest?,
            ): Boolean {
              val url = request?.url?.toString() ?: return false
              return if (
                url.contains("youtube-nocookie.com") ||
                  url.contains("youtube.com/embed") ||
                  url.contains("googlevideo.com")
              ) {
                false
              } else {
                openExternalUrl(context, url, onNotify)
                true
              }
            }
          }
        val html = buildEmbedHtml(item.embedUrl)
        loadDataWithBaseURL("https://www.youtube-nocookie.com", html, "text/html", "utf-8", null)
      }
    }

  DisposableEffect(webView) {
    onDispose {
      webView.stopLoading()
      webView.loadUrl("about:blank")
      webView.onPause()
      webView.destroy()
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 20.dp)
          .widthIn(max = 680.dp)
          .imePadding(),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Header bar
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Text(
              text = item.contentType.label,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = " · ${display.channelName}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
            )
          }

          IconButton(
            onClick = { isEditing = !isEditing },
            modifier = Modifier.testTag("player_edit_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Edit,
              contentDescription = "Edit judul atau catatan",
              tint =
                if (isEditing) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("player_close_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Close,
              contentDescription = "Tutup pemutar",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // Distraction-free 16:9 YouTube iframe container
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .aspectRatio(16f / 9f)
              .background(Color.Black),
        ) {
          AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
          )
        }

        // Body (title, note, or quick edit form)
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(max = 300.dp)
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (isEditing) {
            OutlinedTextField(
              value = editTitle,
              onValueChange = { editTitle = it },
              label = { Text("Judul") },
              singleLine = true,
              shape = RoundedCornerShape(8.dp),
              colors = editorialTextFieldColors(),
              modifier = Modifier.fillMaxWidth().testTag("player_edit_title_input"),
            )
            OutlinedTextField(
              value = editNote,
              onValueChange = { editNote = it },
              label = { Text("Catatan") },
              minLines = 2,
              maxLines = 4,
              shape = RoundedCornerShape(8.dp),
              colors = editorialTextFieldColors(),
              modifier = Modifier.fillMaxWidth().testTag("player_edit_note_input"),
            )
            OutlinedTextField(
              value = editChannel,
              onValueChange = { editChannel = it },
              label = { Text("Channel") },
              singleLine = true,
              shape = RoundedCornerShape(8.dp),
              colors = editorialTextFieldColors(),
              modifier = Modifier.fillMaxWidth(),
            )
            if (channels.isNotEmpty()) {
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                channels.forEach { ch ->
                  SmallChoiceChip(
                    label = ch.channel.name,
                    selected = editChannel.equals(ch.channel.name, ignoreCase = true),
                    onClick = { editChannel = ch.channel.name },
                  )
                }
              }
            }
            OutlinedTextField(
              value = editTag,
              onValueChange = { editTag = it },
              label = { Text("Tag") },
              singleLine = true,
              shape = RoundedCornerShape(8.dp),
              colors = editorialTextFieldColors(),
              modifier = Modifier.fillMaxWidth(),
            )
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              availableTags.forEach { t ->
                SmallChoiceChip(
                  label = t,
                  selected = editTag.equals(t, ignoreCase = true),
                  onClick = { editTag = t },
                )
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End,
            ) {
              OutlinedButton(
                onClick = { isEditing = false },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Text("Batal", color = MaterialTheme.colorScheme.onSurface)
              }
              Spacer(modifier = Modifier.width(8.dp))
              Button(
                onClick = {
                  onUpdateDetails(item, editTitle, editNote, editChannel, editTag)
                  isEditing = false
                },
                shape = RoundedCornerShape(8.dp),
                colors =
                  ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.minimumInteractiveComponentSize().testTag("player_save_edit_button"),
              ) {
                Text("Simpan")
              }
            }
          } else {
            Text(
              text = item.title,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (item.note.isNotBlank()) {
              Text(
                text = item.note,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              text = "Tag: ${item.tag} · Jika embed dinonaktifkan kreator, gunakan tombol Buka di YouTube.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            )
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

        // Bottom player controls: Tutup | Buka di YouTube | Tandai Selesai | Hapus
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = { onToggleWatched(item) },
              shape = RoundedCornerShape(8.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor =
                    if (item.isWatched) MaterialTheme.colorScheme.tertiary
                    else MaterialTheme.colorScheme.primary,
                  contentColor = Color.White,
                ),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("player_toggle_watched_button"),
            ) {
              Icon(
                imageVector =
                  if (item.isWatched) Icons.Outlined.CheckCircle
                  else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (item.isWatched) "Selesai" else "Tandai Selesai",
                maxLines = 1,
              )
            }

            OutlinedButton(
              onClick = { openExternalUrl(context, item.externalUrl, onNotify) },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("player_open_youtube_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Buka di YouTube",
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedButton(
              onClick = { onRequestDelete(display) },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("player_delete_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Hapus", color = MaterialTheme.colorScheme.error)
            }

            OutlinedButton(
              onClick = onDismiss,
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("player_footer_close_button"),
            ) {
              Text("Tutup", color = MaterialTheme.colorScheme.onSurface)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SmallChoiceChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  Box(
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(6.dp))
        .background(
          if (selected) MaterialTheme.colorScheme.primaryContainer
          else MaterialTheme.colorScheme.background
        )
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color =
        if (selected) MaterialTheme.colorScheme.onPrimaryContainer
        else MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

private fun buildEmbedHtml(embedUrl: String): String {
  return """
    <!DOCTYPE html>
    <html>
      <head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
        <style>
          * { margin: 0; padding: 0; box-sizing: border-box; }
          html, body { width: 100%; height: 100%; background: #000000; overflow: hidden; }
          iframe { width: 100%; height: 100%; border: 0; }
        </style>
      </head>
      <body>
        <iframe
          src="$embedUrl"
          title="YouTube video player"
          allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
          referrerpolicy="strict-origin-when-cross-origin"
          allowfullscreen>
        </iframe>
      </body>
    </html>
  """.trimIndent()
}

private fun openExternalUrl(
  context: android.content.Context,
  url: String,
  onNotify: (String) -> Unit,
) {
  try {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    context.startActivity(intent)
  } catch (_: Exception) {
    onNotify("Tidak dapat membuka tautan eksternal.")
  }
}
