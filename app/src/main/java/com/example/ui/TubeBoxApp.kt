package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.VideoItemDisplay
import com.example.ui.components.ConfirmationModal
import com.example.ui.components.TubeBoxLogoMark
import com.example.ui.modals.AddLinkModal
import com.example.ui.modals.PlayerModal
import com.example.ui.screens.ChannelsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen

@Composable
fun TubeBoxApp(viewModel: TubeBoxViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val pendingSharedUrl by viewModel.pendingSharedUrl.collectAsStateWithLifecycle()

  var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
  var showAddModal by remember { mutableStateOf(false) }
  var initialAddUrl by remember { mutableStateOf("") }
  var activePlayerId by remember { mutableStateOf<Long?>(null) }
  var deletingVideo by remember { mutableStateOf<VideoItemDisplay?>(null) }

  val snackbarHostState = remember { SnackbarHostState() }

  // Observe snackbar / toast messages
  LaunchedEffect(viewModel) {
    viewModel.toastMessages.collect { message ->
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
    }
  }

  // Open Quick Add modal automatically when a YouTube link is shared into TubeBox
  LaunchedEffect(pendingSharedUrl) {
    val shared = pendingSharedUrl
    if (!shared.isNullOrBlank()) {
      initialAddUrl = shared
      currentTab = AppTab.HOME
      showAddModal = true
      viewModel.setPendingSharedUrl(null)
    }
  }

  // Support Android system Back button on secondary tabs
  BackHandler(enabled = currentTab != AppTab.HOME) { currentTab = AppTab.HOME }

  val activePlayerDisplay =
    remember(activePlayerId, state.allVideos) {
      activePlayerId?.let { id -> state.allVideos.firstOrNull { it.item.id == id } }
    }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 700.dp

    if (useRail) {
      // Adaptive layout for tablets / foldables / landscape desktop
      Row(
        modifier =
          Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
      ) {
        NavigationRail(
          containerColor = MaterialTheme.colorScheme.surface,
          header = {
            TubeBoxLogoMark(modifier = Modifier.padding(top = 12.dp, bottom = 12.dp))
          },
          modifier = Modifier.fillMaxHeight(),
        ) {
          Spacer(modifier = Modifier.weight(0.1f))
          AppTab.entries.forEach { tab ->
            val selected = currentTab == tab
            NavigationRailItem(
              selected = selected,
              onClick = { currentTab = tab },
              icon = { TabIcon(tab = tab, selected = selected) },
              label = { Text(tab.label) },
              colors =
                NavigationRailItemDefaults.colors(
                  selectedIconColor = MaterialTheme.colorScheme.primary,
                  selectedTextColor = MaterialTheme.colorScheme.primary,
                  indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
              modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}"),
            )
          }
          Spacer(modifier = Modifier.weight(1f))
        }

        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

        Scaffold(
          containerColor = MaterialTheme.colorScheme.background,
          contentWindowInsets = WindowInsets(0, 0, 0, 0),
          snackbarHost = { TubeBoxSnackbarHost(snackbarHostState) },
          modifier = Modifier.weight(1f),
        ) { innerPadding ->
          TabContent(
            currentTab = currentTab,
            state = state,
            viewModel = viewModel,
            onOpenAddModal = {
              initialAddUrl = ""
              showAddModal = true
            },
            onOpenPlayer = { activePlayerId = it.item.id },
            onRequestDelete = { deletingVideo = it },
            onOpenChannelInHome = { channelId ->
              viewModel.setChannelFilterDirect(channelId)
              currentTab = AppTab.HOME
            },
            modifier = Modifier.padding(innerPadding),
          )
        }
      }
    } else {
      // Mobile-first compact layout with thin bottom navigation bar
      Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { TubeBoxSnackbarHost(snackbarHostState) },
        bottomBar = {
          Box(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.surface,
              tonalElevation = 0.dp,
              windowInsets = WindowInsets.navigationBars,
            ) {
              AppTab.entries.forEach { tab ->
                val selected = currentTab == tab
                NavigationBarItem(
                  selected = selected,
                  onClick = { currentTab = tab },
                  icon = { TabIcon(tab = tab, selected = selected) },
                  label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                  colors =
                    NavigationBarItemDefaults.colors(
                      selectedIconColor = MaterialTheme.colorScheme.primary,
                      selectedTextColor = MaterialTheme.colorScheme.primary,
                      indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                      unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                      unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                  modifier = Modifier.testTag("nav_bottom_${tab.name.lowercase()}"),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        TabContent(
          currentTab = currentTab,
          state = state,
          viewModel = viewModel,
          onOpenAddModal = {
            initialAddUrl = ""
            showAddModal = true
          },
          onOpenPlayer = { activePlayerId = it.item.id },
          onRequestDelete = { deletingVideo = it },
          onOpenChannelInHome = { channelId ->
            viewModel.setChannelFilterDirect(channelId)
            currentTab = AppTab.HOME
          },
          modifier = Modifier.padding(innerPadding),
        )
      }
    }
  }

  // Quick Add / Channel Auto-Import / Batch modal
  if (showAddModal) {
    AddLinkModal(
      channels = state.channels,
      availableTags = state.availableTags,
      isSyncing = state.isSyncing,
      initialUrl = initialAddUrl,
      onAddChannelUrl = { parsed, customName, tag, onDone ->
        viewModel.importChannelFromUrl(parsed, customName, tag, onDone)
      },
      onAddSingle = { parsed, title, note, chName, tag ->
        viewModel.addSingleVideo(parsed, title, note, chName, tag)
      },
      onAddBatch = { links, chName, tag, onDone ->
        viewModel.addBatchLinks(links, chName, tag, onDone)
      },
      onNotify = { viewModel.notifyMessage(it) },
      onDismiss = {
        showAddModal = false
        initialAddUrl = ""
      },
    )
  }

  // Distraction-free YouTube iframe modal player
  activePlayerDisplay?.let { display ->
    PlayerModal(
      display = display,
      channels = state.channels,
      availableTags = state.availableTags,
      onToggleWatched = { viewModel.toggleWatched(it) },
      onUpdateDetails = { item, title, note, chName, tag ->
        viewModel.updateVideo(item, title, note, chName, tag)
      },
      onRequestDelete = { target -> deletingVideo = target },
      onNotify = { viewModel.notifyMessage(it) },
      onDismiss = { activePlayerId = null },
    )
  }

  // Delete confirmation modal (zero native browser confirm())
  deletingVideo?.let { target ->
    ConfirmationModal(
      title = "Hapus Item?",
      message = "\"${target.item.title}\" akan dihapus dari daftar TubeBox.",
      confirmLabel = "Hapus",
      isDestructive = true,
      onConfirm = {
        if (activePlayerId == target.item.id) activePlayerId = null
        viewModel.deleteVideo(target.item.id)
        deletingVideo = null
      },
      onDismiss = { deletingVideo = null },
    )
  }
}

@Composable
private fun TabContent(
  currentTab: AppTab,
  state: TubeBoxUiState,
  viewModel: TubeBoxViewModel,
  onOpenAddModal: () -> Unit,
  onOpenPlayer: (VideoItemDisplay) -> Unit,
  onRequestDelete: (VideoItemDisplay) -> Unit,
  onOpenChannelInHome: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  when (currentTab) {
    AppTab.HOME ->
      HomeScreen(
        state = state,
        onOpenAddModal = onOpenAddModal,
        onSyncAllChannels = viewModel::syncAllChannels,
        onSearchChange = viewModel::setSearchQuery,
        onSelectChannel = viewModel::selectChannelFilter,
        onSelectTag = viewModel::selectTagFilter,
        onToggleHideWatched = { viewModel.setHideWatched(!state.hideWatched) },
        onClearFilters = viewModel::clearFilters,
        onOpenPlayer = onOpenPlayer,
        onToggleWatched = viewModel::toggleWatched,
        onRequestDelete = onRequestDelete,
        modifier = modifier,
      )

    AppTab.CHANNELS ->
      ChannelsScreen(
        channels = state.channels,
        isSyncing = state.isSyncing,
        syncingChannelId = state.syncingChannelId,
        hasLinkedChannels = state.hasLinkedChannels,
        onAddChannel = viewModel::addChannel,
        onImportChannelUrl = viewModel::importChannelFromUrl,
        onSyncChannel = viewModel::syncChannel,
        onSyncAllChannels = viewModel::syncAllChannels,
        onRenameChannel = viewModel::renameChannel,
        onDeleteChannel = viewModel::deleteChannel,
        onOpenChannelInHome = onOpenChannelInHome,
        modifier = modifier,
      )

    AppTab.SETTINGS ->
      SettingsScreen(
        state = state,
        onToggleHideWatched = viewModel::setHideWatched,
        onBuildExportJson = viewModel::buildExportJson,
        onImportJson = viewModel::importJson,
        onLoadExamples = viewModel::loadSampleExamples,
        onDeleteExamples = viewModel::deleteExampleVideos,
        onClearAllData = viewModel::clearAllData,
        onNotify = viewModel::notifyMessage,
        modifier = modifier,
      )
  }
}

@Composable
private fun TabIcon(tab: AppTab, selected: Boolean) {
  val icon =
    when (tab) {
      AppTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
      AppTab.CHANNELS -> if (selected) Icons.Filled.Folder else Icons.Outlined.Folder
      AppTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
    }
  Icon(imageVector = icon, contentDescription = tab.label)
}

@Composable
private fun TubeBoxSnackbarHost(hostState: SnackbarHostState) {
  SnackbarHost(hostState = hostState) { data ->
    Snackbar(
      snackbarData = data,
      shape = RoundedCornerShape(8.dp),
      containerColor = MaterialTheme.colorScheme.onSurface,
      contentColor = Color.White,
    )
  }
}
