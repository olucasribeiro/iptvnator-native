package com.lucas.iptvnator.core.network

import com.lucas.iptvnator.core.model.Channel
import com.lucas.iptvnator.core.model.SeriesItem
import com.lucas.iptvnator.core.model.VodItem
import com.lucas.iptvnator.core.model.XtreamCredentials

object XtreamLoader {
    suspend fun loadLiveChannelsWithCategories(credentials: XtreamCredentials): List<Channel> {
        val api = XtreamClientFactory.create(credentials)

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

    suspend fun loadVodWithCategories(credentials: XtreamCredentials): List<VodItem> {
        val api = XtreamClientFactory.create(credentials)

        val categoriesMap = try {
            api.getVodCategories(
                username = credentials.username,
                password = credentials.password
            ).associate { it.category_id to it.category_name }
        } catch (_: Exception) {
            emptyMap()
        }

        val vodStreams = api.getVodStreams(
            username = credentials.username,
            password = credentials.password
        )

        return vodStreams.map { vod ->
            val ext = vod.container_extension?.takeIf { it.isNotBlank() } ?: "mp4"
            val categoryName = vod.category_id
                ?.let { categoriesMap[it] }
                ?.takeIf { it.isNotBlank() }
                ?: "Filmes"

            VodItem(
                id = vod.stream_id.toString(),
                name = vod.name,
                streamUrl = XtreamClientFactory.buildMovieStreamUrl(
                    credentials = credentials,
                    streamId = vod.stream_id,
                    extension = ext
                ),
                logoUrl = vod.stream_icon,
                group = categoryName,
                extension = ext,
                rating = vod.rating
            )
        }
    }

    suspend fun loadSeriesWithCategories(credentials: XtreamCredentials): List<SeriesItem> {
        val api = XtreamClientFactory.create(credentials)

        val categoriesMap = try {
            api.getSeriesCategories(
                username = credentials.username,
                password = credentials.password
            ).associate { it.category_id to it.category_name }
        } catch (_: Exception) {
            emptyMap()
        }

        val seriesList = api.getSeries(
            username = credentials.username,
            password = credentials.password
        )

        return seriesList.map { series ->
            val categoryName = series.category_id
                ?.let { categoriesMap[it] }
                ?.takeIf { it.isNotBlank() }
                ?: "Séries"

            SeriesItem(
                id = series.series_id.toString(),
                name = series.name,
                coverUrl = series.cover,
                group = categoryName,
                plot = series.plot,
                rating = series.rating
            )
        }
    }
}
