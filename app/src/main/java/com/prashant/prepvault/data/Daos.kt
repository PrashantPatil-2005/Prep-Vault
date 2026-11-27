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
interface InterviewDao {
    @Query("SELECT * FROM interviews ORDER BY dateTime ASC")
    fun observeAll(): Flow<List<Interview>>

    @Query("SELECT * FROM interviews WHERE status = 0 AND dateTime >= :now ORDER BY dateTime ASC")
    fun observeUpcoming(now: Long): Flow<List<Interview>>

    @Query("SELECT * FROM interviews WHERE id = :id")
    suspend fun get(id: Long): Interview?

    @Query("SELECT * FROM interviews WHERE id = :id")
    fun observe(id: Long): Flow<Interview?>

    /** Next upcoming interview, or the closest past one if none is ahead. */
    @Query("SELECT * FROM interviews ORDER BY (dateTime >= :now) DESC, ABS(dateTime - :now) ASC LIMIT 1")
    suspend fun closest(now: Long): Interview?

    @Query(
        """
        SELECT s.* FROM subjects s
        JOIN interview_focus f ON f.subjectId = s.id
        WHERE f.interviewId = :interviewId
        ORDER BY s.id
        """
    )
    fun observeFocusSubjects(interviewId: Long): Flow<List<Subject>>

    @Query("SELECT subjectId FROM interview_focus WHERE interviewId = :interviewId")
    suspend fun focusSubjectIds(interviewId: Long): List<Long>

    @Query("SELECT * FROM interviews")
    suspend fun all(): List<Interview>

    @Query("SELECT * FROM interview_focus")
    suspend fun allFocus(): List<InterviewFocus>

    @Insert
    suspend fun insert(interview: Interview): Long

    @Update
    suspend fun update(interview: Interview)

    @Delete
    suspend fun delete(interview: Interview)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(interviews: List<Interview>)

    /** Cascades to interview_focus. Used by backup import. */
    @Query("DELETE FROM interviews")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFocus(focus: List<InterviewFocus>)

    @Query("DELETE FROM interview_focus WHERE interviewId = :interviewId")
    suspend fun clearFocus(interviewId: Long)

    /** Replace the focus subjects of one interview in a single transaction. */
    @Transaction
    suspend fun setFocus(interviewId: Long, subjectIds: List<Long>) {
        clearFocus(interviewId)
        insertFocus(subjectIds.map { InterviewFocus(interviewId, it) })
    }
}
