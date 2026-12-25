package be.profy.satitimer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MeditationSessionDao {
    @Insert suspend fun insertSession(session: MeditationSession)

    @Query("SELECT * FROM meditation_sessions ORDER BY startTimestamp DESC")
    fun getAllSessions(): Flow<List<MeditationSession>>

    @Query("SELECT SUM(durationSeconds) FROM meditation_sessions")
    suspend fun getTotalSecondsMediated(): Int?

    @Query("SELECT * FROM meditation_sessions ORDER BY startTimestamp DESC LIMIT :limit")
    suspend fun getRecentSessions(limit: Int): List<MeditationSession>

    @Query("SELECT COUNT(*) FROM meditation_sessions")
    suspend fun getSessionCount(): Int

    @Query("DELETE FROM meditation_sessions")
    suspend fun deleteAllSessions()
}
