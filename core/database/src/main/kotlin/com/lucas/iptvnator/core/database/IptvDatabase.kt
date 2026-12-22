package com.lucas.iptvnator.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.lucas.iptvnator.core.database.dao.FavoriteDao
import com.lucas.iptvnator.core.database.dao.PlaylistDao
import com.lucas.iptvnator.core.database.entity.FavoriteEntity
import com.lucas.iptvnator.core.database.entity.PlaylistEntity

@Database(
    entities = [PlaylistEntity::class, FavoriteEntity::class],
    version = 1,
    exportSchema = false
)
abstract class IptvDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
    abstract fun favoriteDao(): FavoriteDao

    companion object {
        @Volatile
        private var INSTANCE: IptvDatabase? = null

        fun getInstance(context: Context): IptvDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IptvDatabase::class.java,
                    "iptvnator.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
