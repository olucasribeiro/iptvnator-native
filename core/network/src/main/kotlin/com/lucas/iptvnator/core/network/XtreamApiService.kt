package com.lucas.iptvnator.core.network

import com.lucas.iptvnator.core.model.XtreamCategory
import com.lucas.iptvnator.core.model.XtreamCredentials
import com.lucas.iptvnator.core.model.XtreamLiveStream
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface XtreamApi {
    @GET("player_api.php")
    suspend fun getLiveCategories(
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("action") action: String = "get_live_categories"
    ): List<XtreamCategory>

    @GET("player_api.php")
    suspend fun getLiveStreams(
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("action") action: String = "get_live_streams",
        @Query("category_id") categoryId: String? = null
    ): List<XtreamLiveStream>
}

object XtreamClientFactory {
    fun create(credentials: XtreamCredentials): XtreamApi {
        val baseUrl = credentials.serverUrl.trimEnd('/') + "/"
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", credentials.userAgent)
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(req)
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(XtreamApi::class.java)
    }

    fun buildLiveStreamUrl(
        credentials: XtreamCredentials,
        streamId: Int,
        extension: String = "ts"
    ): String {
        val base = credentials.serverUrl.trimEnd('/')
        return "$base/live/${credentials.username}/${credentials.password}/$streamId.$extension"
    }
}
