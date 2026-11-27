package com.prashant.prepvault.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/*
 * Revision ordering everywhere: due first, then lowest confidence, then oldest lastReviewed.
 * SQLite sorts NULL first in ASC, so never-reviewed items come before reviewed ones.
 * ":cutoff" is the start of tomorrow (Spaced.dueCutoff()); nextReview < cutoff means due.
 */

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subjects ORDER BY id")
    fun observeAll(): Flow<List<Subject>>

    @Query(
        """
        SELECT s.id, s.name, s.isTemplated,
               COUNT(t.id) AS topicCount,
               COALESCE(SUM(CASE WHEN t.status = 2 THEN 1 ELSE 0 END), 0) AS doneCount,
               COALESCE(SUM(CASE WHEN t.nextReview IS NOT NULL AND t.nextReview < :cutoff THEN 1 ELSE 0 END), 0) AS dueCount
        FROM subjects s
        LEFT JOIN topics t ON t.subjectId = s.id
        GROUP BY s.id
        ORDER BY s.id
        """
    )
    fun observeWithCounts(cutoff: Long): Flow<List<SubjectWithCounts>>

    @Query("SELECT * FROM subjects WHERE id = :id")
    suspend fun get(id: Long): Subject?

    @Query("SELECT * FROM subjects WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): Subject?

    @Query("SELECT COUNT(*) FROM subjects")
    suspend fun count(): Int

    @Query("SELECT * FROM subjects")
    suspend fun all(): List<Subject>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(subjects: List<Subject>)

    @Insert
    suspend fun insert(subject: Subject): Long

    @Update
    suspend fun update(subject: Subject)

    @Delete
    suspend fun delete(subject: Subject)

    /** Cascades to topics and interview_focus. Used by backup import. */
    @Query("DELETE FROM subjects")
    suspend fun deleteAll()
}

@Dao
interface TopicDao {
    @Query("SELECT * FROM topics WHERE subjectId = :subjectId ORDER BY title COLLATE NOCASE")
    fun observeBySubject(subjectId: Long): Flow<List<Topic>>

    @Query("SELECT * FROM topics WHERE id = :id")
    fun observe(id: Long): Flow<Topic?>

    @Query("SELECT * FROM topics WHERE id = :id")
    suspend fun get(id: Long): Topic?

    @Query(
        """
        SELECT * FROM topics
        WHERE nextReview IS NOT NULL AND nextReview < :cutoff
        ORDER BY confidence ASC, lastReviewed ASC
        """
    )
    fun observeDue(cutoff: Long): Flow<List<Topic>>

    @Query(
        """
        SELECT * FROM topics
        WHERE nextReview IS NOT NULL AND nextReview < :cutoff
        ORDER BY confidence ASC, lastReviewed ASC
        """
    )
    suspend fun due(cutoff: Long): List<Topic>

    @Query(
        """
        SELECT * FROM topics
        WHERE subjectId IN (:subjectIds)
        ORDER BY (nextReview IS NOT NULL AND nextReview < :cutoff) DESC,
                 confidence ASC, lastReviewed ASC
        """
    )
    suspend fun forSubjectsRevisionOrder(subjectIds: List<Long>, cutoff: Long): List<Topic>

    /** Candidates for the daily one-liner: due or low confidence (<= 2). */
    @Query(
        """
        SELECT * FROM topics
        WHERE (nextReview IS NOT NULL AND nextReview < :cutoff) OR confidence <= 2
        """
    )
    suspend fun oneLinerCandidates(cutoff: Long): List<Topic>

    @Query("SELECT * FROM topics ORDER BY RANDOM() LIMIT 1")
    suspend fun random(): Topic?

    @Query("SELECT * FROM topics")
    suspend fun all(): List<Topic>

    @Insert
    suspend fun insert(topic: Topic): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(topics: List<Topic>)

    @Update
    suspend fun update(topic: Topic)

    @Delete
    suspend fun delete(topic: Topic)
}

@Dao
interface ProblemDao {
    @Query("SELECT * FROM problems ORDER BY id DESC")
    fun observeAll(): Flow<List<Problem>>

    @Query("SELECT * FROM problems WHERE id = :id")
    suspend fun get(id: Long): Problem?

    @Query(
        """
        SELECT * FROM problems
        WHERE nextReview IS NOT NULL AND nextReview < :cutoff
        ORDER BY lastReviewed ASC
        """
    )
    fun observeDue(cutoff: Long): Flow<List<Problem>>

    @Query(
        """
        SELECT * FROM problems
        WHERE nextReview IS NOT NULL AND nextReview < :cutoff
        ORDER BY lastReviewed ASC
        """
    )
    suspend fun due(cutoff: Long): List<Problem>

    @Query("SELECT COUNT(*) FROM problems WHERE nextReview IS NOT NULL AND nextReview < :cutoff")
    suspend fun dueCount(cutoff: Long): Int

    @Query(
        """
        SELECT * FROM problems
        ORDER BY (nextReview IS NOT NULL AND nextReview < :cutoff) DESC, lastReviewed ASC
        """
    )
    suspend fun allRevisionOrder(cutoff: Long): List<Problem>

    @Query("SELECT * FROM problems")
    suspend fun all(): List<Problem>

    @Insert
    suspend fun insert(problem: Problem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(problems: List<Problem>)

    @Update
    suspend fun update(problem: Problem)

    @Delete
    suspend fun delete(problem: Problem)

    @Query("DELETE FROM problems")
    suspend fun deleteAll()
}

@Dao
interface ReminderDao {
    /** Built-ins first, then by time of day. */
    @Query("SELECT * FROM reminders ORDER BY isBuiltIn DESC, timeMinutes ASC, id ASC")
    fun observeAll(): Flow<List<Reminder>>

    @Query("SELECT * FROM reminders")
    suspend fun all(): List<Reminder>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun get(id: Long): Reminder?

    @Query("SELECT * FROM reminders WHERE kind = :kind LIMIT 1")
    suspend fun byKind(kind: Int): Reminder?

    @Insert
    suspend fun insert(reminder: Reminder): Long

    @Update
    suspend fun update(reminder: Reminder)

    @Delete
    suspend fun delete(reminder: Reminder)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(reminders: List<Reminder>)

    @Query("DELETE FROM reminders")
    suspend fun deleteAll()
}

@Dao
interface ApplicationDao {
    // ---- Applications ----
    @Query("SELECT * FROM applications ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<Application>>

    @Query("SELECT * FROM applications WHERE id = :id")
    fun observe(id: Long): Flow<Application?>

    @Query("SELECT * FROM applications WHERE id = :id")
    suspend fun get(id: Long): Application?

    @Query("SELECT * FROM applications")
    suspend fun all(): List<Application>

    @Insert
    suspend fun insert(application: Application): Long

    @Update
    suspend fun update(application: Application)

    @Delete
    suspend fun delete(application: Application)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(applications: List<Application>)

    /** Cascades to rounds and application_focus. Used by backup import. */
    @Query("DELETE FROM applications")
    suspend fun deleteAll()

    // ---- Rounds ----
    @Query("SELECT * FROM rounds ORDER BY applicationId, position")
    fun observeAllRounds(): Flow<List<Round>>

    @Query("SELECT * FROM rounds WHERE applicationId = :applicationId ORDER BY position")
    fun observeRounds(applicationId: Long): Flow<List<Round>>

    @Query("SELECT * FROM rounds WHERE applicationId = :applicationId ORDER BY position")
    suspend fun rounds(applicationId: Long): List<Round>

    @Query("SELECT * FROM rounds WHERE id = :id")
    suspend fun getRound(id: Long): Round?

    @Query("SELECT * FROM rounds")
    suspend fun allRounds(): List<Round>

    @Insert
    suspend fun insertRound(round: Round): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRounds(rounds: List<Round>)

    @Update
    suspend fun updateRounds(rounds: List<Round>)

    @Delete
    suspend fun deleteRound(round: Round)

    /**
     * Scheduled rounds of in-progress applications, soonest first, including past ones
     * (result pending). Callers split on dateTime >= now.
     */
    @Query(
        """
        SELECT r.id AS roundId, r.applicationId, r.name, r.dateTime, a.company
        FROM rounds r JOIN applications a ON a.id = r.applicationId
        WHERE a.status = 0 AND r.status = 1 AND r.dateTime IS NOT NULL
        ORDER BY r.dateTime ASC
        """
    )
    fun observeScheduledRounds(): Flow<List<RoundWithCompany>>

    @Query(
        """
        SELECT r.id AS roundId, r.applicationId, r.name, r.dateTime, a.company
        FROM rounds r JOIN applications a ON a.id = r.applicationId
        WHERE a.status = 0 AND r.status = 1 AND r.dateTime IS NOT NULL
        ORDER BY (r.dateTime >= :now) DESC, ABS(r.dateTime - :now) ASC
        LIMIT 1
        """
    )
    suspend fun closestScheduledRound(now: Long): RoundWithCompany?

    /** Replace all rounds of one application (used by flow changes, reorder, undo). */
    @Transaction
    suspend fun replaceRounds(application: Application, rounds: List<Round>) {
        update(application)
        val keep = rounds.map { it.id }.toSet()
        rounds(application.id).filter { it.id !in keep }.forEach { deleteRound(it) }
        upsertRounds(rounds)
    }

    // ---- Focus ----
    @Query(
        """
        SELECT s.* FROM subjects s
        JOIN application_focus f ON f.subjectId = s.id
        WHERE f.applicationId = :applicationId
        ORDER BY s.id
        """
    )
    fun observeFocusSubjects(applicationId: Long): Flow<List<Subject>>

    @Query("SELECT subjectId FROM application_focus WHERE applicationId = :applicationId")
    suspend fun focusSubjectIds(applicationId: Long): List<Long>

    @Query("SELECT * FROM application_focus")
    suspend fun allFocus(): List<ApplicationFocus>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFocus(focus: List<ApplicationFocus>)

    @Query("DELETE FROM application_focus WHERE applicationId = :applicationId")
    suspend fun clearFocus(applicationId: Long)

    @Transaction
    suspend fun setFocus(applicationId: Long, subjectIds: List<Long>) {
        clearFocus(applicationId)
        insertFocus(subjectIds.map { ApplicationFocus(applicationId, it) })
    }

    /** New application with its default rounds and focus, in one transaction. */
    @Transaction
    suspend fun create(application: Application, roundNames: List<String>, subjectIds: List<Long>): Long {
        val id = insert(application)
        roundNames.forEachIndexed { i, name -> insertRound(Round(applicationId = id, position = i, name = name)) }
        insertFocus(subjectIds.map { ApplicationFocus(id, it) })
        return id
    }
}
