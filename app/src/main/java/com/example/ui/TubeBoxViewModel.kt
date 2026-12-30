package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChannelEntity
import com.example.data.ChannelWithCount
import com.example.data.DEFAULT_TAGS
import com.example.data.ParsedYouTubeLink
import com.example.data.TubeBoxDatabase
import com.example.data.TubeBoxRepository
import com.example.data.VideoItemDisplay
import com.example.data.VideoItemEntity
import com.example.data.YouTubeContentType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
  HOME("Beranda"),
  CHANNELS("Channel"),
  SETTINGS("Pengaturan"),
}

data class TubeBoxUiState(
  val channels: List<ChannelWithCount> = emptyList(),
  val allVideos: List<VideoItemDisplay> = emptyList(),
  val filteredVideos: List<VideoItemDisplay> = emptyList(),
  val availableTags: List<String> = DEFAULT_TAGS,
  val selectedChannelId: Long? = null,
  val selectedTag: String? = null,
  val searchQuery: String = "",
  val hideWatched: Boolean = false,
  val totalCount: Int = 0,
  val unwatchedCount: Int = 0,
  val watchedCount: Int = 0,
  val exampleCount: Int = 0,
  val hasLinkedChannels: Boolean = false,
  val isSyncing: Boolean = false,
  val syncingChannelId: Long? = null,
)

class TubeBoxViewModel(application: Application) : AndroidViewModel(application) {
  private val repository: TubeBoxRepository

  private val selectedChannelId = MutableStateFlow<Long?>(null)
  private val selectedTag = MutableStateFlow<String?>(null)
  private val searchQuery = MutableStateFlow("")
  private val isSyncing = MutableStateFlow(false)
  private val syncingChannelId = MutableStateFlow<Long?>(null)

  private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val toastMessages = _toastMessages.asSharedFlow()

  private val _pendingSharedUrl = MutableStateFlow<String?>(null)
  val pendingSharedUrl: StateFlow<String?> = _pendingSharedUrl

  init {
    val db = TubeBoxDatabase.getInstance(application)
    repository = TubeBoxRepository(db.dao(), application)
    viewModelScope.launch { repository.seedExamplesIfFirstLaunch() }
  }

  private val filtersFlow = combine(selectedChannelId, selectedTag, searchQuery) { ch, tag, q ->
    Triple(ch, tag, q)
  }

  private val syncStateFlow = combine(isSyncing, syncingChannelId) { syncing, chId ->
    syncing to chId
  }

  val uiState: StateFlow<TubeBoxUiState> =
    combine(
        repository.channelsFlow,
        repository.videosFlow,
        repository.hideWatched,
        filtersFlow,
        syncStateFlow,
      ) { channels, videos, hideWatched, (chFilter, tagFilter, query), (syncing, syncChId) ->
        val channelNameMap = channels.associate { it.id to it.name }

        val countsByChannel = videos.groupBy { it.channelId }
        val channelWithCounts =
          channels.map { ch ->
            val list = countsByChannel[ch.id].orEmpty()
            ChannelWithCount(
              channel = ch,
              totalCount = list.size,
              unwatchedCount = list.count { !it.isWatched },
            )
          }

        val activeChannelFilter =
          chFilter?.takeIf { id -> channels.any { it.id == id } }

        val displays =
          videos.map { item ->
            VideoItemDisplay(
              item = item,
              channelName = item.channelId?.let { channelNameMap[it] } ?: "Tanpa Channel",
            )
          }

        val allTags =
          (DEFAULT_TAGS + videos.map { it.tag.trim() }.filter { it.isNotEmpty() })
            .distinctBy { it.lowercase() }

        val normalizedQuery = query.trim().lowercase()

        val filtered =
          displays.filter { display ->
            val item = display.item
            if (hideWatched && item.isWatched) return@filter false
            if (activeChannelFilter != null && item.channelId != activeChannelFilter) {
              return@filter false
            }
            if (!tagFilter.isNullOrBlank() && !item.tag.equals(tagFilter, ignoreCase = true)) {
              return@filter false
            }
            if (normalizedQuery.isNotEmpty()) {
              val hay =
                "${item.title} ${item.note} ${display.channelName} ${item.tag}".lowercase()
              if (!hay.contains(normalizedQuery)) return@filter false
            }
            true
          }

        val watched = videos.count { it.isWatched }
        TubeBoxUiState(
          channels = channelWithCounts,
          allVideos = displays,
          filteredVideos = filtered,
          availableTags = allTags,
          selectedChannelId = activeChannelFilter,
          selectedTag = tagFilter,
          searchQuery = query,
          hideWatched = hideWatched,
          totalCount = videos.size,
          unwatchedCount = videos.size - watched,
          watchedCount = watched,
          exampleCount = videos.count { it.isExample },
          hasLinkedChannels = channels.any { !it.youtubeChannelId.isNullOrBlank() },
          isSyncing = syncing,
          syncingChannelId = syncChId,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TubeBoxUiState(),
      )

  fun setPendingSharedUrl(url: String?) {
    _pendingSharedUrl.value = url?.takeIf { it.isNotBlank() }
  }

  fun selectChannelFilter(channelId: Long?) {
    selectedChannelId.value = if (selectedChannelId.value == channelId) null else channelId
  }

  fun setChannelFilterDirect(channelId: Long?) {
    selectedChannelId.value = channelId
  }

  fun selectTagFilter(tag: String?) {
    selectedTag.value =
      if (tag != null && selectedTag.value.equals(tag, ignoreCase = true)) null else tag
  }

  fun setSearchQuery(query: String) {
    searchQuery.value = query
  }

  fun clearFilters() {
    selectedChannelId.value = null
    selectedTag.value = null
    searchQuery.value = ""
  }

  fun setHideWatched(hide: Boolean) {
    repository.setHideWatched(hide)
  }

  fun notifyMessage(message: String) {
    _toastMessages.tryEmit(message)
  }

  fun importChannelFromUrl(
    parsed: ParsedYouTubeLink,
    customChannelName: String,
    tag: String,
    onResult: (Boolean, String?) -> Unit = { _, _ -> },
  ) {
    viewModelScope.launch {
      isSyncing.value = true
      val outcome = repository.importChannelFromUrl(parsed, customChannelName, tag)
      isSyncing.value = false
      if (outcome.errorMessage != null) {
        onResult(false, outcome.errorMessage)
        _toastMessages.emit(outcome.errorMessage)
      } else {
        val msg =
          if (outcome.addedCount > 0) {
            "${outcome.addedCount} video dari \"${outcome.channelName}\" berhasil dimuat."
          } else {
            "Channel \"${outcome.channelName}\" tersinkron (${outcome.totalFeedCount} video sudah ada)."
          }
        _toastMessages.emit(msg)
        onResult(true, null)
      }
    }
  }

  fun syncChannel(channel: ChannelEntity) {
    if (isSyncing.value) return
    viewModelScope.launch {
      isSyncing.value = true
      syncingChannelId.value = channel.id
      val outcome = repository.syncExistingChannel(channel)
      syncingChannelId.value = null
      isSyncing.value = false
      if (outcome.errorMessage != null) {
        _toastMessages.emit(outcome.errorMessage)
      } else if (outcome.addedCount > 0) {
        _toastMessages.emit("${outcome.addedCount} video baru dari \"${outcome.channelName}\".")
      } else {
        _toastMessages.emit("\"${outcome.channelName}\" sudah terbaru.")
      }
    }
  }

  fun syncAllChannels() {
    if (isSyncing.value) return
    viewModelScope.launch {
      isSyncing.value = true
      val (channelsSynced, totalAdded) = repository.syncAllLinkedChannels()
      isSyncing.value = false
      when {
        channelsSynced == 0 ->
          _toastMessages.emit("Belum ada channel yang terhubung dengan link YouTube.")
        totalAdded > 0 ->
          _toastMessages.emit("$totalAdded video baru dimuat dari $channelsSynced channel.")
        else ->
          _toastMessages.emit("Semua $channelsSynced channel sudah terbaru.")
      }
    }
  }

  fun addSingleVideo(
    parsed: ParsedYouTubeLink,
    title: String,
    note: String,
    channelName: String,
    tag: String,
  ) {
    viewModelScope.launch {
      repository.addVideo(parsed, title, note, channelName, tag)
      _toastMessages.emit("Tautan ditambahkan ke TubeBox.")
    }
  }

  fun addBatchLinks(
    links: List<ParsedYouTubeLink>,
    channelName: String,
    tag: String,
    onDone: (Boolean, String?) -> Unit = { _, _ -> },
  ) {
    viewModelScope.launch {
      val channelLinks = links.filter { it.type == YouTubeContentType.CHANNEL }
      val mediaLinks = links.filter { it.type != YouTubeContentType.CHANNEL }
      var addedVideos = 0
      var failedChannels = 0

      if (channelLinks.isNotEmpty()) {
        isSyncing.value = true
        for (chLink in channelLinks) {
          val outcome =
            repository.importChannelFromUrl(
              parsed = chLink,
              customChannelName = if (channelLinks.size == 1) channelName else "",
              tag = tag,
            )
          if (outcome.errorMessage != null) failedChannels++
          else addedVideos += outcome.addedCount
        }
        isSyncing.value = false
      }

      if (mediaLinks.isNotEmpty()) {
        addedVideos += repository.addBatchVideos(mediaLinks, channelName, tag)
      }

      if (addedVideos > 0 && failedChannels == 0) {
        _toastMessages.emit("$addedVideos video berhasil ditambahkan.")
        onDone(true, null)
      } else if (addedVideos > 0) {
        _toastMessages.emit("$addedVideos video masuk ($failedChannels channel gagal dimuat).")
        onDone(true, null)
      } else if (failedChannels > 0) {
        val err = "Gagal memuat video dari $failedChannels link channel."
        _toastMessages.emit(err)
        onDone(false, err)
      } else {
        _toastMessages.emit("Semua video tersebut sudah ada di daftar.")
        onDone(true, null)
      }
    }
  }

  fun updateVideo(
    video: VideoItemEntity,
    newTitle: String,
    newNote: String,
    newChannelName: String,
    newTag: String,
  ) {
    viewModelScope.launch {
      repository.updateVideoDetails(video, newTitle, newNote, newChannelName, newTag)
      _toastMessages.emit("Perubahan disimpan.")
    }
  }

  fun toggleWatched(video: VideoItemEntity) {
    viewModelScope.launch {
      repository.toggleWatched(video)
      val msg = if (!video.isWatched) "Ditandai selesai ditonton." else "Dikembalikan ke antrean."
      _toastMessages.emit(msg)
    }
  }

  fun deleteVideo(videoId: Long) {
    viewModelScope.launch {
      repository.deleteVideo(videoId)
      _toastMessages.emit("Item dihapus.")
    }
  }

  fun loadSampleExamples() {
    viewModelScope.launch {
      repository.loadSampleExamples()
      _toastMessages.emit("3 item contoh berhasil dimuat.")
    }
  }

  fun deleteExampleVideos() {
    viewModelScope.launch {
      repository.deleteExampleVideos()
      _toastMessages.emit("Semua item contoh dihapus.")
    }
  }

  fun addChannel(name: String) {
    val clean = name.trim()
    if (clean.isEmpty()) {
      notifyMessage("Nama channel tidak boleh kosong.")
      return
    }
    viewModelScope.launch {
      repository.addChannel(clean)
      _toastMessages.emit("Channel \"$clean\" tersimpan.")
    }
  }

  fun renameChannel(channel: ChannelEntity, newName: String) {
    val clean = newName.trim()
    if (clean.isEmpty()) {
      notifyMessage("Nama channel tidak boleh kosong.")
      return
    }
    viewModelScope.launch {
      repository.renameChannel(channel, clean)
      _toastMessages.emit("Nama channel diperbarui.")
    }
  }

  fun deleteChannel(channel: ChannelEntity, deleteItemsInside: Boolean) {
    viewModelScope.launch {
      repository.deleteChannel(channel, deleteItemsInside)
      if (selectedChannelId.value == channel.id) {
        selectedChannelId.value = null
      }
      _toastMessages.emit(
        if (deleteItemsInside) "Channel & isinya dihapus." else "Channel dihapus."
      )
    }
  }

  suspend fun buildExportJson(): String = repository.exportJson()

  fun importJson(rawJson: String, replaceExisting: Boolean, onDone: (Boolean) -> Unit = {}) {
    viewModelScope.launch {
      val (count, error) = repository.importJson(rawJson, replaceExisting)
      if (error != null) {
        _toastMessages.emit(error)
        onDone(false)
      } else {
        _toastMessages.emit("Berhasil mengimpor $count item.")
        onDone(true)
      }
    }
  }

  fun clearAllData() {
    viewModelScope.launch {
      repository.clearAllData()
      clearFilters()
      _toastMessages.emit("Semua data lokal telah dihapus.")
    }
  }
}
