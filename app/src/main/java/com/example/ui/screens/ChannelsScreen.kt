package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChannelEntity
import com.example.data.ChannelWithCount
import com.example.data.ParsedYouTubeLink
import com.example.data.YouTubeContentType
import com.example.data.YouTubeParseResult
import com.example.data.YouTubeParser
import com.example.ui.modals.editorialTextFieldColors

@Composable
fun ChannelsScreen(
  channels: List<ChannelWithCount>,
  isSyncing: Boolean,
  syncingChannelId: Long?,
  hasLinkedChannels: Boolean,
  onAddChannel: (String) -> Unit,
  onImportChannelUrl: (ParsedYouTubeLink, String, String, (Boolean, String?) -> Unit) -> Unit,
  onSyncChannel: (ChannelEntity) -> Unit,
  onSyncAllChannels: () -> Unit,
  onRenameChannel: (ChannelEntity, String) -> Unit,
  onDeleteChannel: (ChannelEntity, Boolean) -> Unit,
  onOpenChannelInHome: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  var channelInput by remember { mutableStateOf("") }
  var editingChannel by remember { mutableStateOf<ChannelEntity?>(null) }
  var deletingChannel by remember { mutableStateOf<ChannelWithCount?>(null) }

  val parsedInput =
    remember(channelInput) {
      if (channelInput.isBlank()) null
      else YouTubeParser.parse(YouTubeParser.extractUrlFromText(channelInput))
    }
  val isChannelLink =
    parsedInput is YouTubeParseResult.Success &&
      parsedInput.link.type == YouTubeContentType.CHANNEL

  Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    Column(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.TopCenter)
    ) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Channel",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Tempel link channel untuk memuat semua videonya otomatis",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        if (hasLinkedChannels) {
          OutlinedButton(
            enabled = !isSyncing,
            onClick = onSyncAllChannels,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("sync_all_channels_button"),
          ) {
            if (isSyncing && syncingChannelId == null) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
              )
            } else {
              Icon(
                imageVector = Icons.Outlined.Sync,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Perbarui",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

      LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("channels_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Add new channel by YouTube link OR manual name
        item(key = "add_channel_card") {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Text(
                text = "Tambah Channel YouTube",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedTextField(
                  value = channelInput,
                  onValueChange = { channelInput = it },
                  enabled = !isSyncing,
                  placeholder = { Text("https://youtube.com/@channel atau nama") },
                  singleLine = true,
                  shape = RoundedCornerShape(8.dp),
                  colors = editorialTextFieldColors(),
                  modifier = Modifier.weight(1f).testTag("new_channel_name_input"),
                )
                Button(
                  enabled = !isSyncing && channelInput.isNotBlank(),
                  onClick = {
                    val trimmed = channelInput.trim()
                    if (isChannelLink && parsedInput is YouTubeParseResult.Success) {
                      onImportChannelUrl(parsedInput.link, "", "Belajar") { ok, _ ->
                        if (ok) channelInput = ""
                      }
                    } else if (trimmed.isNotEmpty()) {
                      onAddChannel(trimmed)
                      channelInput = ""
                    }
                  },
                  shape = RoundedCornerShape(8.dp),
                  colors =
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("add_channel_button"),
                ) {
                  if (isSyncing && syncingChannelId == null) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(18.dp),
                      strokeWidth = 2.dp,
                      color = Color.White,
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Outlined.Add,
                      contentDescription = if (isChannelLink) "Muat video channel" else "Tambah channel",
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text =
                  if (isChannelLink) {
                    "Link channel terdeteksi · ketuk + untuk memuat semua video terbarunya."
                  } else {
                    "Tempel link https://youtube.com/@nama atau ketik @nama untuk tarik video otomatis."
                  },
                style = MaterialTheme.typography.bodySmall,
                color =
                  if (isChannelLink) MaterialTheme.colorScheme.tertiary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        if (channels.isEmpty()) {
          item(key = "empty_channels") {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Icon(
                  imageVector = Icons.Outlined.FolderOpen,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(30.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = "Belum ada channel",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Tempel link channel YouTube di atas agar seluruh videonya langsung muncul di Beranda.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          items(items = channels, key = { it.channel.id }) { item ->
            val isLinked = !item.channel.youtubeChannelId.isNullOrBlank()
            val isThisSyncing = syncingChannelId == item.channel.id

            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { onOpenChannelInHome(item.channel.id) }
                  .testTag("channel_row_${item.channel.id}"),
            ) {
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier.size(38.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(MaterialTheme.colorScheme.primaryContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = item.channel.name.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = item.channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = buildString {
                      append("${item.totalCount} video · ${item.unwatchedCount} belum ditonton")
                      if (isLinked) append(" · RSS")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                if (isLinked) {
                  IconButton(
                    enabled = !isSyncing,
                    onClick = { onSyncChannel(item.channel) },
                    modifier = Modifier.testTag("sync_channel_${item.channel.id}"),
                  ) {
                    if (isThisSyncing) {
                      CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    } else {
                      Icon(
                        imageVector = Icons.Outlined.Sync,
                        contentDescription = "Perbarui video channel",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                }

                IconButton(
                  onClick = { editingChannel = item.channel },
                  modifier = Modifier.testTag("edit_channel_${item.channel.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit nama channel",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                  )
                }
                IconButton(
                  onClick = { deletingChannel = item },
                  modifier = Modifier.testTag("delete_channel_${item.channel.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Hapus channel",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  // Edit channel dialog
  editingChannel?.let { target ->
    var editedName by remember(target.id) { mutableStateOf(target.name) }
    AlertDialog(
      onDismissRequest = { editingChannel = null },
      containerColor = MaterialTheme.colorScheme.surface,
      shape = RoundedCornerShape(12.dp),
      title = { Text("Edit Nama Channel", style = MaterialTheme.typography.titleLarge) },
      text = {
        OutlinedTextField(
          value = editedName,
          onValueChange = { editedName = it },
          label = { Text("Nama channel") },
          singleLine = true,
          shape = RoundedCornerShape(8.dp),
          colors = editorialTextFieldColors(),
          modifier = Modifier.fillMaxWidth().testTag("edit_channel_name_input"),
        )
      },
      dismissButton = {
        TextButton(onClick = { editingChannel = null }) {
          Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (editedName.isNotBlank()) {
              onRenameChannel(target, editedName)
              editingChannel = null
            }
          },
          shape = RoundedCornerShape(8.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
          modifier = Modifier.testTag("save_edit_channel_button"),
        ) {
          Text("Simpan")
        }
      },
    )
  }

  // Delete channel dialog
  deletingChannel?.let { target ->
    var deleteItems by remember(target.channel.id) { mutableStateOf(false) }
    AlertDialog(
      onDismissRequest = { deletingChannel = null },
      containerColor = MaterialTheme.colorScheme.surface,
      shape = RoundedCornerShape(12.dp),
      title = { Text("Hapus Channel?", style = MaterialTheme.typography.titleLarge) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Hapus \"${target.channel.name}\" dari daftar channel Anda?",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (target.totalCount > 0) {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(6.dp))
                  .clickable { deleteItems = !deleteItems }
                  .padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Checkbox(checked = deleteItems, onCheckedChange = { deleteItems = it })
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Ikut hapus ${target.totalCount} video/playlist di dalamnya",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { deletingChannel = null }) {
          Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteChannel(target.channel, deleteItems)
            deletingChannel = null
          },
          shape = RoundedCornerShape(8.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = Color.White,
            ),
          modifier = Modifier.testTag("confirm_delete_channel_button"),
        ) {
          Text("Hapus")
        }
      },
    )
  }
}
