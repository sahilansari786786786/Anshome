package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [AnswerEntity::class, FriendEntity::class, ChatMessageEntity::class],
  version = 3,
  exportSchema = false,
)
abstract class AnswerDatabase : RoomDatabase() {
  abstract fun answerDao(): AnswerDao
  abstract fun friendDao(): FriendDao

  companion object {
    @Volatile
    private var INSTANCE: AnswerDatabase? = null

    fun getInstance(context: Context): AnswerDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          AnswerDatabase::class.java,
          "answer_home_db",
        )
          .fallbackToDestructiveMigration(true)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
