package com.lucas.iptvnator.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // "XTREAM" ou "M3U"
    val serverUrl: String,
    val username: String? = null,
    val password: String? = null,
    val userAgent: String = "IptvnatorForAndroid/1.0",
    val isActive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val streamId: String,
    val playlistId: Long,
    val name: String,
    val streamUrl: String,
    val logoUrl: String? = null,
    val groupName: String = "Geral",
    val addedAt: Long = System.currentTimeMillis()
)
