package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [ChannelEntity::class, VideoItemEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class TubeBoxDatabase : RoomDatabase() {
  abstract fun dao(): TubeBoxDao

  companion object {
    @Volatile private var INSTANCE: TubeBoxDatabase? = null

    fun getInstance(context: Context): TubeBoxDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                TubeBoxDatabase::class.java,
                "tubebox_local.db",
              )
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
