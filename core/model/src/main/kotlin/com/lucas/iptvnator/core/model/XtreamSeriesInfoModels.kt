package com.lucas.iptvnator.core.model

data class XtreamSeriesInfoResponse(
    val seasons: List<XtreamSeason>? = null,
    val episodes: Map<String, List<XtreamEpisode>>? = null
)

data class XtreamSeason(
    val season_number: Int? = null,
    val name: String? = null,
    val cover: String? = null,
    val episode_count: Int? = null
)

data class XtreamEpisode(
    val id: String,
    val episode_num: Int? = null,
    val title: String? = null,
    val container_extension: String? = "mp4",
    val season: Int? = null,
    val info: XtreamEpisodeInfo? = null
)

data class XtreamEpisodeInfo(
    val movie_image: String? = null,
    val plot: String? = null,
    val duration: String? = null
)

data class EpisodeItem(
    val id: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val streamUrl: String,
    val extension: String = "mp4",
    val thumbnailUrl: String? = null,
    val plot: String? = null,
    val duration: String? = null
)
