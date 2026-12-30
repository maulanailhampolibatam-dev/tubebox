package com.example.data

import org.json.JSONArray
import org.json.JSONObject

object TubeBoxJsonBackup {
  private const val FORMAT_NAME = "tubebox-backup"
  private const val FORMAT_VERSION = 2

  fun encode(channels: List<ChannelEntity>, items: List<VideoItemEntity>): String {
    val root = JSONObject()
    root.put("format", FORMAT_NAME)
    root.put("version", FORMAT_VERSION)
    root.put("exportedAt", System.currentTimeMillis())

    val channelNameById = channels.associate { it.id to it.name }

    val channelsJson = JSONArray()
    channels.forEach { channel ->
      channelsJson.put(
        JSONObject().apply {
          put("id", channel.id)
          put("name", channel.name)
          put("createdAt", channel.createdAt)
          put("youtubeChannelId", channel.youtubeChannelId ?: JSONObject.NULL)
          put("sourceUrl", channel.sourceUrl ?: JSONObject.NULL)
          put("defaultTag", channel.defaultTag)
          put("lastSyncedAt", channel.lastSyncedAt)
        }
      )
    }
    root.put("channels", channelsJson)

    val itemsJson = JSONArray()
    items.forEach { item ->
      itemsJson.put(
        JSONObject().apply {
          put("type", item.type)
          put("videoId", item.videoId ?: JSONObject.NULL)
          put("listId", item.listId ?: JSONObject.NULL)
          put("title", item.title)
          put("note", item.note)
          put("channelName", item.channelId?.let { channelNameById[it] } ?: "")
          put("tag", item.tag)
          put("originalUrl", item.originalUrl)
          put("isWatched", item.isWatched)
          put("isExample", item.isExample)
          put("createdAt", item.createdAt)
        }
      )
    }
    root.put("items", itemsJson)
    return root.toString(2)
  }

  sealed class DecodeResult {
    data class Success(val channels: List<ImportedChannel>, val items: List<ImportedItem>) :
      DecodeResult()

    data class Error(val message: String) : DecodeResult()
  }

  data class ImportedChannel(
    val name: String,
    val youtubeChannelId: String? = null,
    val sourceUrl: String? = null,
    val defaultTag: String = "Belajar",
    val lastSyncedAt: Long = 0L,
  )

  data class ImportedItem(
    val type: String,
    val videoId: String?,
    val listId: String?,
    val title: String,
    val note: String,
    val channelName: String,
    val tag: String,
    val originalUrl: String,
    val isWatched: Boolean,
    val isExample: Boolean,
    val createdAt: Long,
  )

  fun decode(rawJson: String): DecodeResult {
    val trimmed = rawJson.trim()
    if (trimmed.isEmpty()) {
      return DecodeResult.Error("Teks JSON kosong.")
    }

    return try {
      val root = JSONObject(trimmed)
      val importedChannels = mutableListOf<ImportedChannel>()
      val oldChannelIdToName = mutableMapOf<Long, String>()

      val channelsArr = root.optJSONArray("channels")
      if (channelsArr != null) {
        for (i in 0 until channelsArr.length()) {
          val obj = channelsArr.optJSONObject(i) ?: continue
          val name = obj.optString("name", "").trim()
          if (name.isNotEmpty()) {
            importedChannels.add(
              ImportedChannel(
                name = name,
                youtubeChannelId =
                  obj.optString("youtubeChannelId", "").takeIf { it.isNotBlank() && it != "null" },
                sourceUrl =
                  obj.optString("sourceUrl", "").takeIf { it.isNotBlank() && it != "null" },
                defaultTag = obj.optString("defaultTag", "Belajar").trim().ifEmpty { "Belajar" },
                lastSyncedAt = obj.optLong("lastSyncedAt", 0L),
              )
            )
            val oldId = obj.optLong("id", -1L)
            if (oldId >= 0) oldChannelIdToName[oldId] = name
          }
        }
      }

      val itemsArr = root.optJSONArray("items") ?: root.optJSONArray("videos")
        ?: return DecodeResult.Error("Format JSON tidak memiliki daftar 'items'.")

      val items = mutableListOf<ImportedItem>()
      for (i in 0 until itemsArr.length()) {
        val obj = itemsArr.optJSONObject(i) ?: continue
        val rawUrl = obj.optString("originalUrl", obj.optString("url", "")).trim()
        val parsed = YouTubeParser.parse(rawUrl)

        val videoId =
          obj.optString("videoId", "").takeIf { it.isNotBlank() && it != "null" }
            ?: (parsed as? YouTubeParseResult.Success)?.link?.videoId
        val listId =
          obj.optString("listId", "").takeIf { it.isNotBlank() && it != "null" }
            ?: (parsed as? YouTubeParseResult.Success)?.link?.listId

        if (videoId == null && listId == null) continue

        val type =
          obj.optString("type", "").takeIf { it in listOf("video", "short", "playlist") }
            ?: (parsed as? YouTubeParseResult.Success)?.link?.type?.storageValue
            ?: if (videoId != null) "video" else "playlist"

        val channelName =
          obj.optString("channelName", "").trim().ifEmpty {
            val oldChId = obj.optLong("channelId", -1L)
            oldChannelIdToName[oldChId].orEmpty()
          }

        val normalizedUrl =
          rawUrl.ifEmpty {
            (parsed as? YouTubeParseResult.Success)?.link?.normalizedUrl
              ?: if (videoId != null) "https://www.youtube.com/watch?v=$videoId"
              else "https://www.youtube.com/playlist?list=$listId"
          }

        items.add(
          ImportedItem(
            type = type,
            videoId = videoId,
            listId = listId,
            title = obj.optString("title", "").trim().ifEmpty { "Video Tanpa Judul" },
            note = obj.optString("note", "").trim(),
            channelName = channelName,
            tag = obj.optString("tag", "Belajar").trim().ifEmpty { "Belajar" },
            originalUrl = normalizedUrl,
            isWatched = obj.optBoolean("isWatched", false),
            isExample = obj.optBoolean("isExample", false),
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
          )
        )
      }

      if (items.isEmpty() && importedChannels.isEmpty()) {
        DecodeResult.Error("Tidak ada data valid yang ditemukan di JSON tersebut.")
      } else {
        DecodeResult.Success(channels = importedChannels, items = items)
      }
    } catch (_: Exception) {
      DecodeResult.Error("JSON tidak valid. Periksa kembali format teks atau file Anda.")
    }
  }
}
