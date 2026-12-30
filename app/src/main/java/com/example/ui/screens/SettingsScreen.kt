package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.TubeBoxUiState
import com.example.ui.components.ConfirmationModal
import com.example.ui.components.CopyrightFooter
import com.example.ui.components.TubeBoxLogoMark
import com.example.ui.modals.editorialTextFieldColors
import com.example.ui.modals.readClipboardText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
  state: TubeBoxUiState,
  onToggleHideWatched: (Boolean) -> Unit,
  onBuildExportJson: suspend () -> String,
  onImportJson: (String, Boolean, (Boolean) -> Unit) -> Unit,
  onDeleteExamples: () -> Unit,
  onClearAllData: () -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var showPasteImportDialog by remember { mutableStateOf(false) }
  var showClearAllDialog by remember { mutableStateOf(false) }
  var showDeleteExamplesDialog by remember { mutableStateOf(false) }

  // Zero-permission SAF document saver for JSON backup
  val saveJsonLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
      uri ->
      if (uri != null) {
        scope.launch {
          val json = onBuildExportJson()
          val saved =
            withContext(Dispatchers.IO) {
              try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                  out.write(json.toByteArray(Charsets.UTF_8))
                }
                true
              } catch (_: Exception) {
                false
              }
            }
          if (saved) onNotify("File cadangan JSON berhasil disimpan.")
          else onNotify("Gagal menyimpan file JSON.")
        }
      }
    }

  // Zero-permission SAF document picker for JSON restore
  val openJsonLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        scope.launch {
          val raw =
            withContext(Dispatchers.IO) {
              try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                  input.bufferedReader(Charsets.UTF_8).readText()
                }
              } catch (_: Exception) {
                null
              }
            }
          if (raw.isNullOrBlank()) {
            onNotify("File JSON tidak bisa dibaca atau kosong.")
          } else {
            onImportJson(raw, false) {}
          }
        }
      }
    }

  Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    Column(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.TopCenter)
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp)
      ) {
        Text(
          text = "Pengaturan",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "Cadangan lokal, preferensi tampilan, dan informasi aplikasi",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

      LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("settings_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Library summary (strictly local inventory, anti-FOMO)
        item(key = "library_summary") {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              SummaryMetric(label = "Total Item", value = state.totalCount)
              SummaryMetric(label = "Antrean", value = state.unwatchedCount)
              SummaryMetric(label = "Selesai", value = state.watchedCount)
              SummaryMetric(label = "Channel", value = state.channels.size)
            }
          }
        }

        // Display preference
        item(key = "display_prefs") {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                  text = "Sembunyikan item selesai",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Jaga Beranda tetap rapi seperti daftar baca nanti",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = state.hideWatched,
                onCheckedChange = onToggleHideWatched,
                colors =
                  SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                  ),
                modifier = Modifier.testTag("settings_hide_watched_switch"),
              )
            }
          }
        }

        // Backup & Transfer (Export / Import JSON)
        item(key = "backup_section") {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "Cadangkan & Pindah Perangkat",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text =
                  "Seluruh data tersimpan lokal di perangkat. Export ke JSON untuk mencadangkan atau memindahkan ke HP lain.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = {
                    scope.launch {
                      val json = onBuildExportJson()
                      val cm =
                        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                      cm?.setPrimaryClip(ClipData.newPlainText("TubeBox JSON", json))
                      onNotify("JSON cadangan disalin ke clipboard.")
                    }
                  },
                  shape = RoundedCornerShape(8.dp),
                  colors =
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("export_copy_json_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Salin JSON", maxLines = 1)
                }

                OutlinedButton(
                  onClick = { saveJsonLauncher.launch("tubebox-backup.json") },
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("export_file_json_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    "Unduh .json",
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = {
                    openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                  },
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("import_file_json_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.UploadFile,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    "Pilih File",
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                  )
                }

                OutlinedButton(
                  onClick = { showPasteImportDialog = true },
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("import_paste_json_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.ContentPaste,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    "Paste JSON",
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }

        // Data cleanup section
        item(key = "data_cleanup") {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "Kelola Data Lokal",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )

              if (state.exampleCount > 0) {
                OutlinedButton(
                  onClick = { showDeleteExamplesDialog = true },
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("delete_examples_button"),
                ) {
                  Text(
                    text = "Hapus Item Contoh (${state.exampleCount})",
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }

              OutlinedButton(
                onClick = { showClearAllDialog = true },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("clear_all_data_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.DeleteSweep,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Hapus Semua Data",
                  color = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }

        // About & Copyright Card
        item(key = "about_copyright") {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                TubeBoxLogoMark(modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "TubeBox · v1.0",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Kurasi video YouTube pribadi berbasis lokal. Tanpa login, tanpa API Key, tanpa pelacakan, dan bebas distraksi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(10.dp))
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
              CopyrightFooter(modifier = Modifier.padding(top = 4.dp))
            }
          }
        }
      }
    }
  }

  // Paste JSON import modal
  if (showPasteImportDialog) {
    var rawJson by remember { mutableStateOf("") }
    var replaceAll by remember { mutableStateOf(false) }

    AlertDialog(
      onDismissRequest = { showPasteImportDialog = false },
      containerColor = MaterialTheme.colorScheme.surface,
      shape = RoundedCornerShape(12.dp),
      title = { Text("Import JSON", style = MaterialTheme.typography.titleLarge) },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth().imePadding(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Tempel teks JSON cadangan:",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
              onClick = {
                val clip = readClipboardText(context)
                if (!clip.isNullOrBlank()) rawJson = clip
                else onNotify("Clipboard kosong.")
              }
            ) {
              Text("Tempel", color = MaterialTheme.colorScheme.primary)
            }
          }

          OutlinedTextField(
            value = rawJson,
            onValueChange = { rawJson = it },
            placeholder = { Text("{\"format\": \"tubebox-backup\", ...}") },
            minLines = 5,
            maxLines = 8,
            shape = RoundedCornerShape(8.dp),
            colors = editorialTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("import_json_textarea"),
          )

          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .clickable { replaceAll = !replaceAll }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(checked = replaceAll, onCheckedChange = { replaceAll = it })
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Ganti seluruh data saat ini",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { showPasteImportDialog = false }) {
          Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onImportJson(rawJson, replaceAll) { ok ->
              if (ok) showPasteImportDialog = false
            }
          },
          shape = RoundedCornerShape(8.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
          modifier = Modifier.testTag("confirm_import_json_button"),
        ) {
          Text("Pulihkan")
        }
      },
    )
  }

  if (showDeleteExamplesDialog) {
    ConfirmationModal(
      title = "Hapus Item Contoh?",
      message = "Semua item berlabel Contoh akan dihapus dari TubeBox.",
      confirmLabel = "Hapus Contoh",
      isDestructive = true,
      onConfirm = {
        onDeleteExamples()
        showDeleteExamplesDialog = false
      },
      onDismiss = { showDeleteExamplesDialog = false },
    )
  }

  if (showClearAllDialog) {
    ConfirmationModal(
      title = "Hapus Semua Data?",
      message =
        "Tindakan ini akan menghapus seluruh channel, video, playlist, dan catatan di perangkat ini. Pastikan Anda sudah membuat cadangan JSON jika diperlukan.",
      confirmLabel = "Hapus Semua",
      isDestructive = true,
      onConfirm = {
        onClearAllData()
        showClearAllDialog = false
      },
      onDismiss = { showClearAllDialog = false },
    )
  }
}

@Composable
private fun SummaryMetric(label: String, value: Int) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value.toString(),
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
