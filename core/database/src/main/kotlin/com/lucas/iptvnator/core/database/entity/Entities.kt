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


)
