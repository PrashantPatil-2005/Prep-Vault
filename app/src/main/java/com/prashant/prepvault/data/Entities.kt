package com.prashant.prepvault.data

import androidx.room.ColumnInfo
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
    /** 1..5, same scale as topics. Column added in v4; the default covers old rows and old backups. */
    @ColumnInfo(defaultValue = "3") val confidence: Int = Spaced.DEFAULT_CONFIDENCE,
)

// ---- Interview process: one Application per company, with ordered Rounds ----

object ApplicationStatus {
    const val IN_PROGRESS = 0
    const val OFFER = 1
    const val REJECTED = 2
    const val WITHDRAWN = 3
    val all = listOf(IN_PROGRESS, OFFER, REJECTED, WITHDRAWN)
}

object RoundStatus {
    const val NOT_SCHEDULED = 0
    const val SCHEDULED = 1
    const val CLEARED = 2
    const val NOT_CLEARED = 3
    const val SKIPPED = 4
    val all = listOf(NOT_SCHEDULED, SCHEDULED, CLEARED, NOT_CLEARED, SKIPPED)

    /** Rounds that are finished as far as "current round" is concerned. */
    fun isPassed(status: Int) = status == CLEARED || status == SKIPPED
}

object RoundNames {
    /** Rounds every new application starts with. */
    val DEFAULTS = listOf("OA", "Technical 1", "Technical 2", "HR")

    /** Quick-pick names in the round editor; "Custom" in the UI opens free text. */
    val QUICK_PICKS = listOf("OA", "Technical", "System Design", "Managerial", "HR", "Group Discussion", "Final")
}

@Entity(tableName = "applications")
@Serializable
data class Application(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val company: String,
    val role: String = "",
    val status: Int = ApplicationStatus.IN_PROGRESS,
    val jdLink: String = "",
    val notes: String = "",
    val createdAt: Long = 0,
)

@Entity(
    tableName = "rounds",
    foreignKeys = [
        ForeignKey(
            entity = Application::class,
            parentColumns = ["id"],
            childColumns = ["applicationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("applicationId"), Index("dateTime")],
)
@Serializable
data class Round(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val applicationId: Long,
    /** 0-based order inside the application; kept dense (0..n-1). */
    val position: Int,
    val name: String,
    val dateTime: Long? = null,
    val status: Int = RoundStatus.NOT_SCHEDULED,
    val notes: String = "",
) {
    /** Display-only state: scheduled, but its time has passed and no result is recorded yet. */
    fun isResultPending(now: Long = System.currentTimeMillis()): Boolean =
        status == RoundStatus.SCHEDULED && dateTime != null && dateTime < now
}

@Entity(
    tableName = "application_focus",
    primaryKeys = ["applicationId", "subjectId"],
    foreignKeys = [
        ForeignKey(
            entity = Application::class,
            parentColumns = ["id"],
            childColumns = ["applicationId"],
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
data class ApplicationFocus(
    val applicationId: Long,
    val subjectId: Long,
)

/** An application with all its rounds, ordered by position. */
data class ApplicationWithRounds(
    val application: Application,
    val rounds: List<Round>,
)

/** A round plus its application's company, for Home, notifications and debug. */
data class RoundWithCompany(
    val roundId: Long,
    val applicationId: Long,
    val name: String,
    val dateTime: Long?,
    val company: String,
)

// ---- Reminders (Room v3): built-in daily one-liner / DSA due, plus custom text reminders ----

object ReminderKind {
    const val CUSTOM_TEXT = 0
    /** Random one-liner from due or low-confidence topics. */
    const val DAILY_ONE_LINER = 1
    /** DSA problems due; only posts when at least one is due. */
    const val DSA_DUE = 2
}

object RepeatType {
    const val ONCE = 0
    const val DAILY = 1
    /** weekdaysMask bit 0 = Monday ... bit 6 = Sunday. Weekly = one bit. */
    const val WEEKDAYS = 2
    /** Every intervalDays days, counted from startDate. */
    const val EVERY_N_DAYS = 3
    val all = listOf(ONCE, DAILY, WEEKDAYS, EVERY_N_DAYS)
}

object LinkType {
    const val NONE = 0
    const val SUBJECT = 1
    const val TOPIC = 2
    const val APPLICATION = 3
    val all = listOf(NONE, SUBJECT, TOPIC, APPLICATION)
}

@Entity(tableName = "reminders")
@Serializable
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val kind: Int = ReminderKind.CUSTOM_TEXT,
    val repeatType: Int = RepeatType.DAILY,
    /** Minutes after local midnight, 0..1439. */
    val timeMinutes: Int = 9 * 60,
    val weekdaysMask: Int = 0,
    val intervalDays: Int = 1,
    /** Start of a local day, epoch millis. ONCE fires on this day; EVERY_N_DAYS counts from it. */
    val startDate: Long,
    val linkType: Int = LinkType.NONE,
    val linkId: Long = 0,
    val enabled: Boolean = true,
    /** The two seeded reminders: editable (time, repeat, enabled) but not deletable. */
    val isBuiltIn: Boolean = false,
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
