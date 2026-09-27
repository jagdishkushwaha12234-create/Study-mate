package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.BoardDrawing
import com.example.data.model.Flashcard
import com.example.data.model.GeneratedQuestion
import com.example.data.model.StudyNote
import com.example.data.model.StudyReminder
import com.example.data.model.TutorMessage

@Database(
    entities = [
        StudyNote::class,
        Flashcard::class,
        GeneratedQuestion::class,
        TutorMessage::class,
        BoardDrawing::class,
        StudyReminder::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studyDao(): StudyDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "studymate_db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
