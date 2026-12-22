package com.lucas.iptvnator.core.model

data class XtreamCredentials(
    val serverUrl: String,
    val username: String,
    val password: String,
    val userAgent: String = "IptvnatorForAndroid/1.0"
)

data class Channel(
    val id: String,
    val name: String,
    val streamUrl: String,
    val logoUrl: String? = null,
    val group: String = "Geral"
)

data class XtreamCategory(
    val category_id: String,
    val category_name: String
)

data class XtreamLiveStream(
    val stream_id: Int,
    val name: String,
    val stream_icon: String? = null,
    val category_id: String? = null
)
