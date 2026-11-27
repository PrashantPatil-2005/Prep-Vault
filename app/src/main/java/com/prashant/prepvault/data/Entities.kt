package com.prashant.prepvault.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

// All dates are epoch millis (Long). No type converters.
// Entities are @Serializable so the JSON backup writes them as-is.

@Entity(
    tableName = "subjects",
    indices = [Index(value = ["name"], unique = true)],
)
@Serializable
data class Subject(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Templated subjects (Projects, Research) pre-fill shortNotes for new topics. */
    val isTemplated: Boolean = false,
)

object TopicStatus {
    const val NOT_STARTED = 0
    const val LEARNING = 1
    const val DONE = 2
}

@Entity(
    tableName = "topics",
    foreignKeys = [
        ForeignKey(
            entity = Subject::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("subjectId"), Index("nextReview")],
)
@Serializable
data class Topic(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val title: String,
    val oneLiner: String,
    val shortNotes: String = "",
    val driveLink: String = "",
    val status: Int = TopicStatus.NOT_STARTED,
    val confidence: Int = Spaced.DEFAULT_CONFIDENCE,
    val targetDate: Long? = null,
    val stage: Int = 0,
    val nextReview: Long? = null,
    val lastReviewed: Long? = null,
)

object Difficulty {
    const val EASY = 0
    const val MEDIUM = 1
    const val HARD = 2
}

@Entity(tableName = "problems", indices = [Index("nextReview")])
@Serializable
data class Problem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val link: String = "",
    val platform: String = "LeetCode",
    val pattern: String = "",
    val difficulty: Int = Difficulty.MEDIUM,
    val insight: String = "",
    val solved: Boolean = false,
    val stage: Int = 0,
    val nextReview: Long? = null,
    val lastReviewed: Long? = null,
)

object InterviewRound {
    const val OA = "OA"
    const val TECHNICAL = "Technical"
    const val HR = "HR"
    const val MANAGERIAL = "Managerial"
    val all = listOf(OA, TECHNICAL, HR, MANAGERIAL)
}

object InterviewStatus {
    const val UPCOMING = 0
    const val DONE = 1
    const val SELECTED = 2
    const val REJECTED = 3
}

@Entity(tableName = "interviews", indices = [Index("dateTime")])
@Serializable
data class Interview(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val company: String,
    val role: String = "",
    val dateTime: Long,
    val round: String = InterviewRound.TECHNICAL,
    val status: Int = InterviewStatus.UPCOMING,
    val jdLink: String = "",
    val notes: String = "",
)

@Entity(
    tableName = "interview_focus",
    primaryKeys = ["interviewId", "subjectId"],
    foreignKeys = [
        ForeignKey(
            entity = Interview::class,
            parentColumns = ["id"],
            childColumns = ["interviewId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = Subject::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("subjectId")],
)
@Serializable
data class InterviewFocus(
    val interviewId: Long,
    val subjectId: Long,
)

/** Library/Home row: a subject plus how many topics it has, how many are done, and how many are due. */
data class SubjectWithCounts(
    val id: Long,
    val name: String,
    val isTemplated: Boolean,
    val topicCount: Int,
    val doneCount: Int,
    val dueCount: Int,
)
