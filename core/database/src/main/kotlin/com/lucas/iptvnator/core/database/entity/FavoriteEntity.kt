package com.lucas.iptvnator.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val channelId: String,
    val name: String,
    val streamUrl: String,
    val logoUrl: String? = null,
    val group: String = "Ao Vivo"
)
