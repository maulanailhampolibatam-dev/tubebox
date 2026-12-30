package com.example.ui.modals

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ChannelWithCount
import com.example.data.ParsedYouTubeLink
import com.example.data.YouTubeParseResult
import com.example.data.YouTubeParser

@Composable
fun AddLinkModal(
  channels: List<ChannelWithCount>,
  availableTags: List<String>,
  initialUrl: String = "",
  onAddSingle: (ParsedYouTubeLink, String, String, String, String) -> Unit,
  onAddBatch: (List<ParsedYouTubeLink>, String, String) -> Unit,
  onNotify: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  var activeMode by remember { mutableIntStateOf(0) } // 0 = Satu Link, 1 = Banyak Link

  var singleUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
  var title by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }
  var batchText by remember { mutableStateOf("") }
  var channelName by remember {
    mutableStateOf(channels.firstOrNull()?.channel?.name.orEmpty())
  }
  var tag by remember { mutableStateOf(availableTags.firstOrNull() ?: "Belajar") }
  var submittedOnce by remember { mutableStateOf(false) }

  val singleParseResult =
    remember(singleUrl) {
      if (singleUrl.isBlank()) null else YouTubeParser.parse(YouTubeParser.extractUrlFromText(singleUrl))
    }

  val batchParsed =
    remember(batchText) {
      val lines = batchText.lines().map { it.trim() }.filter { it.isNotEmpty() }
      val valid = mutableListOf<ParsedYouTubeLink>()
      var invalidCount = 0
      lines.forEach { line ->
        when (val res = YouTubeParser.parse(YouTubeParser.extractUrlFromText(line))) {
          is YouTubeParseResult.Success -> valid.add(res.link)
          is YouTubeParseResult.Error -> invalidCount++
        }
      }
      Triple(lines.size, valid, invalidCount)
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
          .padding(horizontal = 16.dp, vertical = 24.dp)
          .widthIn(max = 560.dp)
          .imePadding(),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Tambah Tautan YouTube",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("add_modal_close_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Close,
              contentDescription = "Tutup",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // Mode switcher: Satu Link | Banyak Link
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 6.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .padding(4.dp),
        ) {
          ModeTabButton(
            label = "Satu Link",
            selected = activeMode == 0,
            onClick = {
              activeMode = 0
              submittedOnce = false
            },
            modifier = Modifier.weight(1f).testTag("mode_single_link_tab"),
          )
          ModeTabButton(
            label = "Banyak Link",
            selected = activeMode == 1,
            onClick = {
              activeMode = 1
              submittedOnce = false
            },
            modifier = Modifier.weight(1f).testTag("mode_batch_link_tab"),
          )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

        // Scrollable form body
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .weight(1f, fill = false)
              .heightIn(max = 460.dp)
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 20.dp, vertical = 16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (activeMode == 0) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "URL YouTube",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              OutlinedButton(
                onClick = {
                  val text = readClipboardText(context)
                  if (text.isNullOrBlank()) {
                    onNotify("Clipboard emulator kosong. Gunakan chip Isi Contoh di bawah.")
                  } else {
                    singleUrl = YouTubeParser.extractUrlFromText(text)
                    onNotify("Tautan ditempel dari clipboard.")
                  }
                },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.minimumInteractiveComponentSize().testTag("paste_clipboard_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.ContentPaste,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tempel", style = MaterialTheme.typography.labelMedium)
              }
            }

            OutlinedTextField(
              value = singleUrl,
              onValueChange = { singleUrl = it },
              placeholder = { Text("https://youtu.be/... atau watch?v=...") },
              singleLine = true,
              isError =
                (singleParseResult is YouTubeParseResult.Error) ||
                  (submittedOnce && singleUrl.isBlank()),
              colors = editorialTextFieldColors(),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth().testTag("single_url_input"),
            )

            // Quick-fill test URL chips (handy when testing in emulator without clipboard sync)
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Tes cepat:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              MiniSelectChip(
                label = "Contoh Video",
                selected = false,
                onClick = {
                  singleUrl = "https://www.youtube.com/watch?v=M7lc1UVf-VE"
                  if (title.isBlank()) title = "Contoh: Video Demo Terkurasi"
                  if (channelName.isBlank()) channelName = "Contoh · Edukasi"
                },
              )
              MiniSelectChip(
                label = "Contoh youtu.be",
                selected = false,
                onClick = {
                  singleUrl = "https://youtu.be/dQw4w9WgXcQ"
                  if (title.isBlank()) title = "Contoh: Tautan Singkat"
                  if (channelName.isBlank()) channelName = "Contoh · Studio"
                },
              )
              MiniSelectChip(
                label = "Contoh Playlist",
                selected = false,
                onClick = {
                  singleUrl = "https://www.youtube.com/playlist?list=PLFgquLnL59alCl_2TQvOiD5Vgm1hCaGSI"
                  if (title.isBlank()) title = "Contoh: Daftar Putar Pilihan"
                  if (channelName.isBlank()) channelName = "Contoh · Edukasi"
                },
              )
            }

            // Inline parse feedback
            when (singleParseResult) {
              is YouTubeParseResult.Success -> {
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(8.dp))
                      .background(MaterialTheme.colorScheme.tertiaryContainer)
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text =
                      "${singleParseResult.link.type.label} dikenali · ${singleParseResult.link.displayIdSummary}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                }
              }
              is YouTubeParseResult.Error -> {
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(8.dp))
                      .background(MaterialTheme.colorScheme.errorContainer)
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = singleParseResult.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                  )
                }
              }
              null -> {
                if (submittedOnce) {
                  Text(
                    text = "Masukkan URL YouTube yang valid.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                  )
                } else {
                  Text(
                    text = "Mendukung watch?v=, youtu.be/, shorts/, dan playlist?list=",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            OutlinedTextField(
              value = title,
              onValueChange = { title = it },
              label = { Text("Judul (opsional)") },
              placeholder = { Text("Misal: Dasar Tipografi Editorial") },
              singleLine = true,
              colors = editorialTextFieldColors(),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth().testTag("single_title_input"),
            )

            OutlinedTextField(
              value = note,
              onValueChange = { note = it },
              label = { Text("Catatan pribadi (opsional)") },
              placeholder = { Text("Kenapa ingin menonton video ini?") },
              minLines = 2,
              maxLines = 3,
              colors = editorialTextFieldColors(),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth().testTag("single_note_input"),
            )
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Daftar URL (1 per baris)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                  onClick = {
                    val samples =
                      "https://www.youtube.com/watch?v=M7lc1UVf-VE\n" +
                        "https://youtu.be/dQw4w9WgXcQ\n" +
                        "https://www.youtube.com/playlist?list=PLFgquLnL59alCl_2TQvOiD5Vgm1hCaGSI"
                    batchText = if (batchText.isBlank()) samples else "$batchText\n$samples"
                    if (channelName.isBlank()) channelName = "Contoh · Edukasi"
                  },
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("batch_fill_samples_button"),
                ) {
                  Text("Isi Contoh", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                  onClick = {
                    val text = readClipboardText(context)
                    if (text.isNullOrBlank()) {
                      onNotify("Clipboard emulator kosong. Gunakan tombol Isi Contoh.")
                    } else {
                      batchText = if (batchText.isBlank()) text else "$batchText\n$text"
                      onNotify("Teks ditempel dari clipboard.")
                    }
                  },
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("batch_paste_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.ContentPaste,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Tempel", style = MaterialTheme.typography.labelMedium)
                }
              }
            }

            OutlinedTextField(
              value = batchText,
              onValueChange = { batchText = it },
              placeholder = {
                Text("https://youtu.be/VIDEO_ID_1\nhttps://www.youtube.com/watch?v=VIDEO_ID_2")
              },
              minLines = 5,
              maxLines = 8,
              colors = editorialTextFieldColors(),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth().testTag("batch_urls_input"),
            )

            val (totalLines, validLinks, invalidLines) = batchParsed
            if (totalLines > 0) {
              Text(
                text =
                  if (invalidLines == 0) "${validLinks.size} tautan valid siap ditambahkan."
                  else "${validLinks.size} valid · $invalidLines baris dilewati (tidak dikenali).",
                style = MaterialTheme.typography.bodySmall,
                color =
                  if (validLinks.isNotEmpty()) MaterialTheme.colorScheme.tertiary
                  else MaterialTheme.colorScheme.error,
              )
            }
          }

          // Channel selector / input
          OutlinedTextField(
            value = channelName,
            onValueChange = { channelName = it },
            label = { Text("Nama Channel") },
            placeholder = { Text("Pilih di bawah atau ketik nama baru") },
            singleLine = true,
            colors = editorialTextFieldColors(),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().testTag("channel_name_input"),
          )

          if (channels.isNotEmpty()) {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              channels.forEach { ch ->
                val selected = channelName.trim().equals(ch.channel.name, ignoreCase = true)
                MiniSelectChip(
                  label = ch.channel.name,
                  selected = selected,
                  onClick = { channelName = ch.channel.name },
                )
              }
            }
          }

          // Tag selector / input
          OutlinedTextField(
            value = tag,
            onValueChange = { tag = it },
            label = { Text("Tag / Kategori") },
            singleLine = true,
            colors = editorialTextFieldColors(),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().testTag("tag_input"),
          )

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            availableTags.forEach { t ->
              MiniSelectChip(
                label = t,
                selected = tag.trim().equals(t, ignoreCase = true),
                onClick = { tag = t },
              )
            }
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

        // Footer actions
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text("Batal", color = MaterialTheme.colorScheme.onSurface)
          }
          Spacer(modifier = Modifier.width(10.dp))
          Button(
            onClick = {
              submittedOnce = true
              if (activeMode == 0) {
                val res = singleParseResult
                if (res is YouTubeParseResult.Success) {
                  onAddSingle(res.link, title, note, channelName, tag)
                  onDismiss()
                }
              } else {
                val valid = batchParsed.second
                if (valid.isNotEmpty()) {
                  onAddBatch(valid, channelName, tag)
                  onDismiss()
                } else {
                  onNotify("Tidak ada tautan YouTube valid untuk ditambahkan.")
                }
              }
            },
            shape = RoundedCornerShape(8.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("save_link_button"),
          ) {
            val count = batchParsed.second.size
            Text(
              text =
                if (activeMode == 0) "Simpan"
                else if (count > 0) "Simpan ($count)"
                else "Simpan Semua"
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ModeTabButton(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(6.dp))
        .background(
          if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant
        )
        .clickable(onClick = onClick)
        .padding(vertical = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      color =
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun MiniSelectChip(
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
        .border(
          1.dp,
          if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
          RoundedCornerShape(6.dp),
        )
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color =
        if (selected) MaterialTheme.colorScheme.onPrimaryContainer
        else MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
  }
}

@Composable
fun editorialTextFieldColors() =
  OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = MaterialTheme.colorScheme.primary,
  )

fun readClipboardText(context: Context): String? {
  return try {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
  } catch (_: Exception) {
    null
  }
}
