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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.ui.modals.editorialTextFieldColors

@Composable
fun ChannelsScreen(
  channels: List<ChannelWithCount>,
  onAddChannel: (String) -> Unit,
  onRenameChannel: (ChannelEntity, String) -> Unit,
  onDeleteChannel: (ChannelEntity, Boolean) -> Unit,
  onOpenChannelInHome: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  var newChannelName by remember { mutableStateOf("") }
  var editingChannel by remember { mutableStateOf<ChannelEntity?>(null) }
  var deletingChannel by remember { mutableStateOf<ChannelWithCount?>(null) }

  Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    Column(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.TopCenter)
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp)
      ) {
        Text(
          text = "Channel",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "Kelompokkan tontonan berdasarkan sumber favorit",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

      LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("channels_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Add new channel card
        item(key = "add_channel_card") {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Text(
                text = "Tambah Channel Baru",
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
                  value = newChannelName,
                  onValueChange = { newChannelName = it },
                  placeholder = { Text("Misal: GadgetIn, Kuliah Singkat") },
                  singleLine = true,
                  shape = RoundedCornerShape(8.dp),
                  colors = editorialTextFieldColors(),
                  modifier = Modifier.weight(1f).testTag("new_channel_name_input"),
                )
                Button(
                  onClick = {
                    val trimmed = newChannelName.trim()
                    if (trimmed.isNotEmpty()) {
                      onAddChannel(trimmed)
                      newChannelName = ""
                    }
                  },
                  shape = RoundedCornerShape(8.dp),
                  colors =
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("add_channel_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Tambah",
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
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
                  text = "Tambahkan nama channel di atas atau saat menempel tautan.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          items(items = channels, key = { it.channel.id }) { item ->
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
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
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
                    text =
                      "${item.totalCount} item · ${item.unwatchedCount} belum ditonton",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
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

  // Delete channel dialog with option to also remove items inside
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
