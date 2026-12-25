package be.profy.satitimer.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [MeditationSession::class], version = 1, exportSchema = false)
abstract class MeditationDatabase : RoomDatabase() {
    abstract fun meditationSessionDao(): MeditationSessionDao

    companion object {
        @Volatile private var instance: MeditationDatabase? = null

        fun getDatabase(context: Context): MeditationDatabase =
            instance
                ?: synchronized(this) {
                    val database =
                        Room
                            .databaseBuilder(
                                context.applicationContext,
                                MeditationDatabase::class.java,
                                "meditation_database",
                            ).build()
                    instance = database
                    database
                }
    }
}
