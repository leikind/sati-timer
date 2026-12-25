package be.profy.satitimer.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "meditation_sessions")
data class MeditationSession(
        @PrimaryKey val id: String = UUID.randomUUID().toString(),
        val durationSeconds: Int,
        val startTimestamp: Long,
        val endTimestamp: Long
)
