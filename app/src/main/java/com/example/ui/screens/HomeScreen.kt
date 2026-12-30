package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FilterListOff
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.VideoItemDisplay
import com.example.data.VideoItemEntity
import com.example.ui.TubeBoxUiState
import com.example.ui.components.CopyrightFooter
import com.example.ui.components.EditorialFilterChip
import com.example.ui.components.TubeBoxLogoMark
import com.example.ui.components.VideoThumbnailBox
import com.example.ui.modals.editorialTextFieldColors
import com.example.ui.theme.ExampleBadgeBg
import com.example.ui.theme.ExampleBadgeText

@Composable
fun HomeScreen(
  state: TubeBoxUiState,
  onOpenAddModal: () -> Unit,
  onSyncAllChannels: () -> Unit,
  onSearchChange: (String) -> Unit,
  onSelectChannel: (Long?) -> Unit,
  onSelectTag: (String?) -> Unit,
  onToggleHideWatched: () -> Unit,
  onClearFilters: () -> Unit,
  onOpenPlayer: (VideoItemDisplay) -> Unit,
  onToggleWatched: (VideoItemEntity) -> Unit,
  onRequestDelete: (VideoItemDisplay) -> Unit,
  modifier: Modifier = Modifier,
) {
  val hasActiveFilter =
    state.selectedChannelId != null ||
      !state.selectedTag.isNullOrBlank() ||
      state.searchQuery.isNotBlank()

  Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    Column(
      modifier = Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.TopCenter)
    ) {
      // Compact editorial header
      Surface(color = MaterialTheme.colorScheme.background) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            TubeBoxLogoMark()
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = "TubeBox",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Text(
                text = "Kurasi video tanpa distraksi",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            if (state.hasLinkedChannels) {
              IconButton(
                enabled = !state.isSyncing,
                onClick = onSyncAllChannels,
                modifier = Modifier.testTag("home_sync_all_button"),
              ) {
                if (state.isSyncing && state.syncingChannelId == null) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                  )
                } else {
                  Icon(
                    imageVector = Icons.Outlined.Sync,
                    contentDescription = "Perbarui video dari semua channel",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(21.dp),
                  )
                }
              }
            }

            Button(
              onClick = onOpenAddModal,
              shape = RoundedCornerShape(8.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = Color.White,
                ),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("header_add_link_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Tempel Link",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
              )
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

      LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("home_video_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Search box
        item(key = "search_bar") {
          OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
              Text(
                text = "Cari judul, channel, atau tag...",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            leadingIcon = {
              Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            },
            trailingIcon = {
              if (state.searchQuery.isNotEmpty()) {
                IconButton(
                  onClick = { onSearchChange("") },
                  modifier = Modifier.testTag("clear_search_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Hapus pencarian",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = editorialTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("home_search_input"),
          )
        }

        // Horizontal filter row 1: Semua + Channels
        item(key = "channel_filters") {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            EditorialFilterChip(
              label = "Semua",
              countBadge = state.totalCount,
              selected = state.selectedChannelId == null,
              onClick = { onSelectChannel(null) },
              modifier = Modifier.testTag("filter_channel_all"),
            )
            state.channels.forEach { chCount ->
              EditorialFilterChip(
                label = chCount.channel.name,
                countBadge = chCount.totalCount,
                selected = state.selectedChannelId == chCount.channel.id,
                onClick = { onSelectChannel(chCount.channel.id) },
                modifier = Modifier.testTag("filter_channel_${chCount.channel.id}"),
              )
            }
          }
        }

        // Horizontal filter row 2: Tags + Hide watched toggle
        item(key = "tag_filters") {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              state.availableTags.forEach { tag ->
                val isSelected = state.selectedTag.equals(tag, ignoreCase = true)
                TagPill(
                  label = tag,
                  selected = isSelected,
                  onClick = { onSelectTag(tag) },
                )
              }
            }

            // Read-it-later queue control row
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text =
                  "${state.filteredVideos.size} tampil · ${state.unwatchedCount} belum ditonton",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              Row(
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                      if (state.hideWatched) MaterialTheme.colorScheme.primaryContainer
                      else MaterialTheme.colorScheme.surface
                    )
                    .border(
                      1.dp,
                      if (state.hideWatched) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outlineVariant,
                      RoundedCornerShape(8.dp),
                    )
                    .clickable(onClick = onToggleHideWatched)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("toggle_hide_watched"),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector =
                    if (state.hideWatched) Icons.Outlined.CheckCircle
                    else Icons.Outlined.RadioButtonUnchecked,
                  contentDescription = null,
                  tint =
                    if (state.hideWatched) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Sembunyikan selesai",
                  style = MaterialTheme.typography.labelMedium,
                  color =
                    if (state.hideWatched) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        // Video items or empty state
        if (state.filteredVideos.isEmpty()) {
          item(key = "empty_state") {
            EmptyFeedState(
              hasAnyVideos = state.totalCount > 0,
              hasActiveFilter = hasActiveFilter,
              hideWatched = state.hideWatched,
              onAddClick = onOpenAddModal,
              onResetFilters = {
                onClearFilters()
                if (state.hideWatched) onToggleHideWatched()
              },
            )
          }
        } else {
          items(items = state.filteredVideos, key = { it.item.id }) { display ->
            VideoItemCard(
              display = display,
              onClick = { onOpenPlayer(display) },
              onToggleWatched = { onToggleWatched(display.item) },
              onDelete = { onRequestDelete(display) },
            )
          }
        }

        item(key = "copyright_footer") {
          Spacer(modifier = Modifier.height(4.dp))
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
          CopyrightFooter()
        }
      }
    }
  }
}

@Composable
private fun TagPill(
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
          else MaterialTheme.colorScheme.surfaceVariant
        )
        .border(
          1.dp,
          if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
          RoundedCornerShape(6.dp),
        )
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 5.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = "#$label",
      style = MaterialTheme.typography.labelMedium,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      color =
        if (selected) MaterialTheme.colorScheme.onPrimaryContainer
        else MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
  }
}

@Composable
private fun VideoItemCard(
  display: VideoItemDisplay,
  onClick: () -> Unit,
  onToggleWatched: () -> Unit,
  onDelete: () -> Unit,
) {
  val item = display.item

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .testTag("video_card_${item.id}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
      VideoThumbnailBox(
        thumbnailUrl = item.thumbnailUrl,
        contentType = item.contentType,
        isWatched = item.isWatched,
        contentDescription = "Thumbnail ${item.title}",
      )

      Spacer(modifier = Modifier.height(10.dp))

      // Metadata badges row: Channel · Tag · Contoh badge
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = display.channelName,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
        Text(
          text = "·",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = item.tag,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
        if (item.isExample) {
          Spacer(modifier = Modifier.width(2.dp))
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(4.dp))
                .background(ExampleBadgeBg)
                .padding(horizontal = 6.dp, vertical = 1.dp)
          ) {
            Text(
              text = "Contoh",
              style = MaterialTheme.typography.labelSmall,
              color = ExampleBadgeText,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      Text(
        text = item.title,
        style = MaterialTheme.typography.titleMedium,
        color =
          if (item.isWatched) MaterialTheme.colorScheme.onSurfaceVariant
          else MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      if (item.note.isNotBlank()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = item.note,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(modifier = Modifier.height(8.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)

      // Bottom card action row (anti-FOMO: only watch status + delete)
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(6.dp))
              .clickable(onClick = onToggleWatched)
              .padding(horizontal = 6.dp, vertical = 6.dp)
              .testTag("toggle_watched_${item.id}"),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector =
              if (item.isWatched) Icons.Outlined.CheckCircle
              else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint =
              if (item.isWatched) MaterialTheme.colorScheme.tertiary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (item.isWatched) "Selesai" else "Tandai Selesai",
            style = MaterialTheme.typography.labelMedium,
            color =
              if (item.isWatched) MaterialTheme.colorScheme.tertiary
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        IconButton(
          onClick = onDelete,
          modifier = Modifier.testTag("delete_video_${item.id}"),
        ) {
          Icon(
            imageVector = Icons.Outlined.DeleteOutline,
            contentDescription = "Hapus video",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun EmptyFeedState(
  hasAnyVideos: Boolean,
  hasActiveFilter: Boolean,
  hideWatched: Boolean,
  onAddClick: () -> Unit,
  onResetFilters: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp, horizontal = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector =
          if (hasAnyVideos && (hasActiveFilter || hideWatched)) Icons.Outlined.FilterListOff
          else Icons.Outlined.VideoLibrary,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(34.dp),
      )
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text =
          when {
            !hasAnyVideos -> "Kotak tontonan masih kosong"
            hideWatched && !hasActiveFilter -> "Semua video sudah selesai ditonton"
            else -> "Tidak ada item yang cocok"
          },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text =
          when {
            !hasAnyVideos -> "Tempel link YouTube pertama Anda untuk mulai mengkurasi tontonan."
            hideWatched && !hasActiveFilter ->
              "Tampilkan item selesai atau tambahkan tautan baru ke antrean."
            else -> "Coba ubah kata kunci, channel, atau tag yang dipilih."
          },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(16.dp))

      if (hasAnyVideos && (hasActiveFilter || hideWatched)) {
        OutlinedButton(
          onClick = onResetFilters,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("reset_filters_button"),
        ) {
          Text("Reset Filter", color = MaterialTheme.colorScheme.onSurface)
        }
      } else {
        Button(
          onClick = onAddClick,
          shape = RoundedCornerShape(8.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("empty_add_button"),
        ) {
          Text("Tempel Link YouTube")
        }
      }
    }
  }
}
