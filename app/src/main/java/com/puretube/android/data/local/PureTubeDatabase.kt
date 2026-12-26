package com.puretube.android.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WatchHistoryEntity::class,
        FavoriteVideoEntity::class,
        SubscriptionEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PureTubeDatabase : RoomDatabase() {
    abstract fun dao(): PureTubeDao

    companion object {
        @Volatile
        private var instance: PureTubeDatabase? = null

        fun getInstance(context: Context): PureTubeDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PureTubeDatabase::class.java,
                    "puretube.db"
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
        }
    }
}
