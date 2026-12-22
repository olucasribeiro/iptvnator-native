package com.lucas.iptvnator.core.network

import com.lucas.iptvnator.core.model.Channel
import com.lucas.iptvnator.core.model.XtreamCredentials

object XtreamLoader {
    suspend fun loadLiveChannelsWithCategories(credentials: XtreamCredentials): List<Channel> {
        val api = XtreamClientFactory.create(credentials)

        // Busca as categorias para mapear category_id (número) -> category_name (nome real)
        val categoriesMap = try {
            api.getLiveCategories(
                username = credentials.username,
                password = credentials.password
            ).associate { it.category_id to it.category_name }
        } catch (_: Exception) {
            emptyMap()
        }

        val liveStreams = api.getLiveStreams(
            username = credentials.username,
            password = credentials.password
        )

        return liveStreams.map { stream ->
            val categoryName = stream.category_id
                ?.let { categoriesMap[it] }
                ?.takeIf { it.isNotBlank() }
                ?: "Ao Vivo"

            Channel(
                id = stream.stream_id.toString(),
                name = stream.name,
                streamUrl = XtreamClientFactory.buildLiveStreamUrl(
                    credentials = credentials,
                    streamId = stream.stream_id,
                    extension = "ts"
                ),
                logoUrl = stream.stream_icon,
                group = categoryName
            )
        }
    }
}
