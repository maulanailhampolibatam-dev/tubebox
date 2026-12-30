package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class TubeBoxRepository(
  private val dao: TubeBoxDao,
  context: Context,
) {
  private val prefs = context.applicationContext.getSharedPreferences("tubebox_prefs", Context.MODE_PRIVATE)

  val channelsFlow: Flow<List<ChannelEntity>> = dao.observeChannels()
  val videosFlow: Flow<List<VideoItemEntity>> = dao.observeVideos()

  private val _hideWatched = MutableStateFlow(prefs.getBoolean(KEY_HIDE_WATCHED, false))
  val hideWatched: Flow<Boolean> = _hideWatched.asStateFlow()

  fun setHideWatched(hide: Boolean) {
    prefs.edit().putBoolean(KEY_HIDE_WATCHED, hide).apply()
    _hideWatched.value = hide
  }

  suspend fun seedExamplesIfFirstLaunch() {
    if (prefs.getBoolean(KEY_SEEDED, false)) return
    val existingVideos = dao.countVideos()
    val existingChannels = dao.countChannels()
    if (existingVideos == 0 && existingChannels == 0) {
      loadSampleExamples()
    }
    prefs.edit().putBoolean(KEY_SEEDED, true).apply()
  }

  suspend fun loadSampleExamples() {
    val now = System.currentTimeMillis()
    val chDev = ensureChannel("Contoh · Edukasi") ?: dao.insertChannel(ChannelEntity(name = "Contoh · Edukasi", createdAt = now - 3000))
    val chDesign = ensureChannel("Contoh · Studio") ?: dao.insertChannel(ChannelEntity(name = "Contoh · Studio", createdAt = now - 2000))

    dao.insertVideos(
      listOf(
        VideoItemEntity(
          type = YouTubeContentType.VIDEO.storageValue,
          videoId = "M7lc1UVf-VE",
          listId = null,
          title = "Contoh: Pengenalan Pemutar YouTube Terkurasi",
          note = "Item contoh untuk mencoba pemutar bebas distraksi. Bisa langsung ditandai selesai atau dihapus.",
          channelId = chDev,
          tag = "Belajar",
          originalUrl = "https://www.youtube.com/watch?v=M7lc1UVf-VE",
          isWatched = false,
          isExample = true,
          createdAt = now - 1000,
        ),
        VideoItemEntity(
          type = YouTubeContentType.VIDEO.storageValue,
          videoId = "dQw4w9WgXcQ",
          listId = null,
          title = "Contoh: Catatan Tontonan Santai Akhir Pekan",
          note = "Tersimpan lokal di perangkat Anda tanpa login dan tanpa pelacakan algoritma.",
          channelId = chDesign,
          tag = "Hiburan",
          originalUrl = "https://youtu.be/dQw4w9WgXcQ",
          isWatched = false,
          isExample = true,
          createdAt = now - 2000,
        ),
        VideoItemEntity(
          type = YouTubeContentType.PLAYLIST.storageValue,
          videoId = null,
          listId = "PLFgquLnL59alCl_2TQvOiD5Vgm1hCaGSI",
          title = "Contoh: Daftar Putar (Playlist) Tanpa Thumbnail",
          note = "Contoh tampilan fallback netral untuk tautan playlist YouTube.",
          channelId = chDev,
          tag = "Tutorial",
          originalUrl = "https://www.youtube.com/playlist?list=PLFgquLnL59alCl_2TQvOiD5Vgm1hCaGSI",
          isWatched = true,
          isExample = true,
          createdAt = now - 3000,
        ),
      )
    )
  }

  suspend fun ensureChannel(name: String): Long? {
    val clean = name.trim()
    if (clean.isEmpty()) return null
    val existing = dao.findChannelByName(clean)
    return existing?.id ?: dao.insertChannel(ChannelEntity(name = clean))
  }

  suspend fun addChannel(name: String): Long? {
    val clean = name.trim()
    if (clean.isEmpty()) return null
    val existing = dao.findChannelByName(clean)
    return existing?.id ?: dao.insertChannel(ChannelEntity(name = clean))
  }

  suspend fun renameChannel(channel: ChannelEntity, newName: String) {
    val clean = newName.trim()
    if (clean.isEmpty()) return
    dao.updateChannel(channel.copy(name = clean))
  }

  suspend fun deleteChannel(channel: ChannelEntity, deleteItemsInside: Boolean) {
    if (deleteItemsInside) {
      dao.deleteVideosByChannelId(channel.id)
    }
    dao.deleteChannel(channel)
  }

  suspend fun addVideo(
    parsed: ParsedYouTubeLink,
    title: String,
    note: String,
    channelName: String,
    tag: String,
  ): Long {
    val channelId = ensureChannel(channelName)
    val finalTitle =
      title.trim().ifEmpty {
        when (parsed.type) {
          YouTubeContentType.PLAYLIST -> "Playlist YouTube (${parsed.listId?.take(8).orEmpty()})"
          YouTubeContentType.SHORT -> "YouTube Short (${parsed.videoId.orEmpty()})"
          YouTubeContentType.VIDEO -> "Video YouTube (${parsed.videoId.orEmpty()})"
        }
      }
    val finalTag = tag.trim().ifEmpty { "Belajar" }
    return dao.insertVideo(
      VideoItemEntity(
        type = parsed.type.storageValue,
        videoId = parsed.videoId,
        listId = parsed.listId,
        title = finalTitle,
        note = note.trim(),
        channelId = channelId,
        tag = finalTag,
        originalUrl = parsed.normalizedUrl,
        isWatched = false,
        isExample = false,
      )
    )
  }

  suspend fun addBatchVideos(
    links: List<ParsedYouTubeLink>,
    channelName: String,
    tag: String,
  ): Int {
    if (links.isEmpty()) return 0
    val channelId = ensureChannel(channelName)
    val finalTag = tag.trim().ifEmpty { "Belajar" }
    val now = System.currentTimeMillis()
    val entities =
      links.mapIndexed { index, parsed ->
        val defaultTitle =
          when (parsed.type) {
            YouTubeContentType.PLAYLIST -> "Playlist (${parsed.listId?.take(8).orEmpty()})"
            YouTubeContentType.SHORT -> "Short (${parsed.videoId.orEmpty()})"
            YouTubeContentType.VIDEO -> "Video (${parsed.videoId.orEmpty()})"
          }
        VideoItemEntity(
          type = parsed.type.storageValue,
          videoId = parsed.videoId,
          listId = parsed.listId,
          title = defaultTitle,
          note = "",
          channelId = channelId,
          tag = finalTag,
          originalUrl = parsed.normalizedUrl,
          isWatched = false,
          isExample = false,
          createdAt = now - index, // preserve pasted order
        )
      }
    dao.insertVideos(entities)
    return entities.size
  }

  suspend fun updateVideoDetails(
    video: VideoItemEntity,
    newTitle: String,
    newNote: String,
    newChannelName: String,
    newTag: String,
  ) {
    val channelId = ensureChannel(newChannelName)
    dao.updateVideo(
      video.copy(
        title = newTitle.trim().ifEmpty { video.title },
        note = newNote.trim(),
        channelId = channelId,
        tag = newTag.trim().ifEmpty { "Belajar" },
      )
    )
  }

  suspend fun toggleWatched(video: VideoItemEntity) {
    dao.setWatched(video.id, !video.isWatched)
  }

  suspend fun deleteVideo(id: Long) {
    dao.deleteVideoById(id)
  }

  suspend fun deleteExampleVideos() {
    dao.deleteExampleVideos()
  }

  suspend fun exportJson(): String {
    val channels = dao.getChannelsSnapshot()
    val videos = dao.getVideosSnapshot()
    return TubeBoxJsonBackup.encode(channels, videos)
  }

  suspend fun importJson(rawJson: String, replaceExisting: Boolean): Pair<Int, String?> {
    return when (val decoded = TubeBoxJsonBackup.decode(rawJson)) {
      is TubeBoxJsonBackup.DecodeResult.Error -> 0 to decoded.message
      is TubeBoxJsonBackup.DecodeResult.Success -> {
        if (replaceExisting) {
          dao.clearVideos()
          dao.clearChannels()
        }
        decoded.channelNames.forEach { ensureChannel(it) }
        val toInsert =
          decoded.items.map { item ->
            val chId = if (item.channelName.isNotBlank()) ensureChannel(item.channelName) else null
            VideoItemEntity(
              type = item.type,
              videoId = item.videoId,
              listId = item.listId,
              title = item.title,
              note = item.note,
              channelId = chId,
              tag = item.tag,
              originalUrl = item.originalUrl,
              isWatched = item.isWatched,
              isExample = item.isExample,
              createdAt = item.createdAt,
            )
          }
        dao.insertVideos(toInsert)
        toInsert.size to null
      }
    }
  }

  suspend fun clearAllData() {
    dao.clearVideos()
    dao.clearChannels()
    prefs.edit().putBoolean(KEY_SEEDED, true).apply()
  }

  companion object {
    private const val KEY_HIDE_WATCHED = "hide_watched"
    private const val KEY_SEEDED = "examples_seeded_v1"
  }
}
