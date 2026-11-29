package com.prashant.prepvault.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** How many cards were answered on one local day (java.time epoch day). Added in Room v5. */
@Entity(tableName = "study_days")
@Serializable
data class StudyDay(
    @PrimaryKey val day: Long,
    val reviews: Int,
)

@Dao
interface StudyDao {
    @Query("SELECT * FROM study_days ORDER BY day")
    fun observeAll(): Flow<List<StudyDay>>

    @Query("SELECT * FROM study_days ORDER BY day")
    suspend fun all(): List<StudyDay>

    /** Adds one review to [day]. Written without UPSERT so it works on minSdk 26's SQLite. */
    @Query(
        "INSERT OR REPLACE INTO study_days (day, reviews) " +
            "VALUES (:day, COALESCE((SELECT reviews FROM study_days WHERE day = :day), 0) + 1)",
    )
    suspend fun addReview(day: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(days: List<StudyDay>)

    @Query("DELETE FROM study_days")
    suspend fun deleteAll()
}

/** Pure streak math. [today] is an epoch day. */
object StreakRules {
    /**
     * Consecutive days with at least one review, ending today. A streak that reached yesterday
     * still counts: today isn't over yet.
     */
    fun current(days: List<StudyDay>, today: Long): Int {
        val studied = days.filter { it.reviews > 0 }.map { it.day }.toSet()
        var day = if (today in studied) today else today - 1
        var length = 0
        while (day in studied) {
            length++
            day--
        }
        return length
    }

    /** Reviews in the last 7 days, today included. */
    fun lastWeek(days: List<StudyDay>, today: Long): Int =
        days.filter { it.day in (today - 6)..today }.sumOf { it.reviews }
}
