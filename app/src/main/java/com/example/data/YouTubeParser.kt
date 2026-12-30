package com.example.data

import android.net.Uri

enum class YouTubeContentType(val storageValue: String, val label: String) {
  VIDEO("video", "Video"),
  SHORT("short", "Short"),
  PLAYLIST("playlist", "Playlist");

  companion object {
    fun fromStorage(value: String): YouTubeContentType =
      entries.firstOrNull { it.storageValue == value } ?: VIDEO
  }
}

data class ParsedYouTubeLink(
  val type: YouTubeContentType,
  val videoId: String? = null,
  val listId: String? = null,
  val normalizedUrl: String,
) {
  val thumbnailUrl: String?
    get() = videoId?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }

  val embedUrl: String
    get() =
      when {
        type == YouTubeContentType.PLAYLIST && !listId.isNullOrBlank() ->
          "https://www.youtube-nocookie.com/embed/videoseries?list=$listId&rel=0&modestbranding=1&playsinline=1"
        !videoId.isNullOrBlank() && !listId.isNullOrBlank() ->
          "https://www.youtube-nocookie.com/embed/$videoId?list=$listId&rel=0&modestbranding=1&playsinline=1"
        !videoId.isNullOrBlank() ->
          "https://www.youtube-nocookie.com/embed/$videoId?rel=0&modestbranding=1&playsinline=1"
        else -> "https://www.youtube-nocookie.com/embed/videoseries?list=${listId.orEmpty()}&rel=0&modestbranding=1"
      }

  val externalUrl: String
    get() =
      when {
        type == YouTubeContentType.PLAYLIST && !listId.isNullOrBlank() ->
          "https://www.youtube.com/playlist?list=$listId"
        type == YouTubeContentType.SHORT && !videoId.isNullOrBlank() ->
          "https://www.youtube.com/shorts/$videoId"
        !videoId.isNullOrBlank() && !listId.isNullOrBlank() ->
          "https://www.youtube.com/watch?v=$videoId&list=$listId"
        !videoId.isNullOrBlank() -> "https://www.youtube.com/watch?v=$videoId"
        else -> normalizedUrl
      }

  val displayIdSummary: String
    get() =
      when {
        type == YouTubeContentType.PLAYLIST -> "List: ${listId.orEmpty().take(16)}"
        !videoId.isNullOrBlank() && !listId.isNullOrBlank() ->
          "Video: $videoId · List"
        !videoId.isNullOrBlank() -> "ID: $videoId"
        else -> ""
      }
}

sealed class YouTubeParseResult {
  data class Success(val link: ParsedYouTubeLink) : YouTubeParseResult()

  data class Error(val message: String) : YouTubeParseResult()
}

object YouTubeParser {
  private val VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
  private val LIST_ID_REGEX = Regex("^[A-Za-z0-9_-]{10,80}$")

  fun parse(rawInput: String): YouTubeParseResult {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) {
      return YouTubeParseResult.Error("Tempel tautan YouTube terlebih dahulu.")
    }

    val candidate =
      when {
        trimmed.startsWith("http://", ignoreCase = true) ||
          trimmed.startsWith("https://", ignoreCase = true) -> trimmed
        trimmed.startsWith("www.", ignoreCase = true) ||
          trimmed.startsWith("youtube.com", ignoreCase = true) ||
          trimmed.startsWith("m.youtube.com", ignoreCase = true) ||
          trimmed.startsWith("youtu.be", ignoreCase = true) ||
          trimmed.startsWith("music.youtube.com", ignoreCase = true) -> "https://$trimmed"
        else ->
          return YouTubeParseResult.Error(
            "URL tidak dikenali. Gunakan tautan watch?v=, youtu.be/, shorts/, atau playlist?list=."
          )
      }

    val uri =
      try {
        Uri.parse(candidate)
      } catch (_: Exception) {
        return YouTubeParseResult.Error("Format URL tidak valid.")
      }

    val host = uri.host?.lowercase()?.removePrefix("www.")?.removePrefix("m.") ?: ""
    val segments = uri.pathSegments ?: emptyList()

    // youtu.be/VIDEO_ID[?list=LIST_ID]
    if (host == "youtu.be") {
      val videoId = segments.firstOrNull()?.trim().orEmpty()
      val listId = uri.getQueryParameter("list")?.trim()?.takeIf { LIST_ID_REGEX.matches(it) }
      if (!VIDEO_ID_REGEX.matches(videoId)) {
        return YouTubeParseResult.Error("ID video pada tautan youtu.be tidak valid.")
      }
      val normalized =
        if (listId != null) "https://www.youtube.com/watch?v=$videoId&list=$listId"
        else "https://www.youtube.com/watch?v=$videoId"
      return YouTubeParseResult.Success(
        ParsedYouTubeLink(
          type = YouTubeContentType.VIDEO,
          videoId = videoId,
          listId = listId,
          normalizedUrl = normalized,
        )
      )
    }

    val isYouTubeHost =
      host == "youtube.com" || host == "music.youtube.com" || host == "youtube-nocookie.com"
    if (!isYouTubeHost) {
      return YouTubeParseResult.Error(
        "Hanya mendukung tautan YouTube (youtube.com atau youtu.be)."
      )
    }

    val pathFirst = segments.firstOrNull()?.lowercase().orEmpty()
    val queryVideoId = uri.getQueryParameter("v")?.trim()
    val queryListId = uri.getQueryParameter("list")?.trim()
    val validListId = queryListId?.takeIf { LIST_ID_REGEX.matches(it) }

    return when {
      // /shorts/VIDEO_ID
      pathFirst == "shorts" && segments.size >= 2 -> {
        val id = segments[1].trim()
        if (!VIDEO_ID_REGEX.matches(id)) {
          YouTubeParseResult.Error("ID YouTube Shorts tidak valid.")
        } else {
          YouTubeParseResult.Success(
            ParsedYouTubeLink(
              type = YouTubeContentType.SHORT,
              videoId = id,
              listId = null,
              normalizedUrl = "https://www.youtube.com/shorts/$id",
            )
          )
        }
      }

      // /embed/VIDEO_ID
      pathFirst == "embed" && segments.size >= 2 -> {
        val second = segments[1].trim()
        if (second == "videoseries" && validListId != null) {
          YouTubeParseResult.Success(
            ParsedYouTubeLink(
              type = YouTubeContentType.PLAYLIST,
              videoId = null,
              listId = validListId,
              normalizedUrl = "https://www.youtube.com/playlist?list=$validListId",
            )
          )
        } else if (VIDEO_ID_REGEX.matches(second)) {
          YouTubeParseResult.Success(
            ParsedYouTubeLink(
              type = YouTubeContentType.VIDEO,
              videoId = second,
              listId = validListId,
              normalizedUrl = "https://www.youtube.com/watch?v=$second",
            )
          )
        } else {
          YouTubeParseResult.Error("ID embed YouTube tidak valid.")
        }
      }

      // /playlist?list=LIST_ID
      pathFirst == "playlist" -> {
        if (validListId != null) {
          YouTubeParseResult.Success(
            ParsedYouTubeLink(
              type = YouTubeContentType.PLAYLIST,
              videoId = null,
              listId = validListId,
              normalizedUrl = "https://www.youtube.com/playlist?list=$validListId",
            )
          )
        } else {
          YouTubeParseResult.Error("ID playlist tidak ditemukan atau tidak valid.")
        }
      }

      // /watch?v=VIDEO_ID[&list=LIST_ID]
      !queryVideoId.isNullOrBlank() -> {
        if (!VIDEO_ID_REGEX.matches(queryVideoId)) {
          YouTubeParseResult.Error("ID video pada parameter v= tidak valid (harus 11 karakter).")
        } else {
          val normalized =
            if (validListId != null) "https://www.youtube.com/watch?v=$queryVideoId&list=$validListId"
            else "https://www.youtube.com/watch?v=$queryVideoId"
          YouTubeParseResult.Success(
            ParsedYouTubeLink(
              type = YouTubeContentType.VIDEO,
              videoId = queryVideoId,
              listId = validListId,
              normalizedUrl = normalized,
            )
          )
        }
      }

      // Fallback when list= is supplied without v=
      validListId != null -> {
        YouTubeParseResult.Success(
          ParsedYouTubeLink(
            type = YouTubeContentType.PLAYLIST,
            videoId = null,
            listId = validListId,
            normalizedUrl = "https://www.youtube.com/playlist?list=$validListId",
          )
        )
      }

      else ->
        YouTubeParseResult.Error(
          "Format tautan tidak dikenali. Gunakan watch?v=, youtu.be/, shorts/, atau playlist?list=."
        )
    }
  }

  /** Extracts first URL inside arbitrary shared text (e.g. from YouTube Share sheet). */
  fun extractUrlFromText(text: String): String {
    val urlRegex = Regex("https?://[^\\s]+", RegexOption.IGNORE_CASE)
    return urlRegex.find(text)?.value?.trimEnd('.', ',', ';', ')', ']') ?: text.trim()
  }
}
