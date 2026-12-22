package com.lucas.iptvnator.core.model

data class XtreamVodStream(
    val stream_id: Int,
    val name: String,
    val stream_icon: String? = null,
    val category_id: String? = null,
    val container_extension: String? = "mp4",
    val rating: String? = null
)

data class XtreamSeries(
    val series_id: Int,
    val name: String,
    val cover: String? = null,
    val category_id: String? = null,
    val plot: String? = null,
    val rating: String? = null
)

data class VodItem(
    val id: String,
    val name: String,
    val streamUrl: String,
    val logoUrl: String? = null,
    val group: String = "Filmes",
    val extension: String = "mp4",
    val rating: String? = null
)

data class SeriesItem(
    val id: String,
    val name: String,
    val coverUrl: String? = null,
    val group: String = "Séries",
    val plot: String? = null,
    val rating: String? = null
)
