package com.prashant.prepvault.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.prashant.prepvault.data.AppDatabase
import com.prashant.prepvault.data.Application
import com.prashant.prepvault.data.ApplicationFocus
import com.prashant.prepvault.data.LegacyInterview
import com.prashant.prepvault.data.LegacyInterviewFocus
import com.prashant.prepvault.data.LegacyInterviewMapping
import com.prashant.prepvault.data.Problem
import com.prashant.prepvault.data.Profile
import com.prashant.prepvault.data.ProfileStore
import com.prashant.prepvault.data.Reminder
import com.prashant.prepvault.data.Round
import com.prashant.prepvault.data.Spaced
import com.prashant.prepvault.data.StudyDay
import com.prashant.prepvault.data.Subject
import com.prashant.prepvault.data.Topic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Current backup format (v5): applications with rounds, reminders, problem confidence, the
 * profile and study days (older files keep the current streak). v2 to v4 files decode into this class too: missing `reminders` -> empty list,
 * missing problem `confidence` -> 3, missing `profile` -> null (import keeps the current one).
 * [version] keeps the file's own version so import knows what was included.
 */
@Serializable
data class Backup(
    val version: Int = BackupManager.VERSION,
    val exportedAt: Long,
    val subjects: List<Subject>,
    val topics: List<Topic>,
    val problems: List<Problem>,
    val applications: List<Application>,
    val rounds: List<Round>,
    val applicationFocus: List<ApplicationFocus>,
    val reminders: List<Reminder> = emptyList(),
    val profile: Profile? = null,
    val studyDays: List<StudyDay> = emptyList(),
) {
    val hasStudyDays: Boolean get() = version >= 5

    /** v1 and v2 backups have no reminders: import keeps the current ones. */
    val hasReminders: Boolean get() = version >= 3
}

/** v1 format (one interview = one round). Only read, converted on import. */
@Serializable
private data class BackupV1(
    val version: Int = 1,
    val exportedAt: Long,
    val subjects: List<Subject>,
    val topics: List<Topic>,
    val problems: List<Problem>,
    val interviews: List<LegacyInterview>,
    val interviewFocus: List<LegacyInterviewFocus>,
) {
    /** Same mapping and ids as the Room v1 -> v2 migration. */
    fun toCurrent(): Backup = Backup(
        version = 1,
        exportedAt = exportedAt,
        subjects = subjects,
        topics = topics,
        problems = problems,
        applications = interviews.map { LegacyInterviewMapping.toApplication(it, exportedAt) },
        rounds = interviews.map { LegacyInterviewMapping.toRound(it) },
        applicationFocus = interviewFocus.map { LegacyInterviewMapping.toFocus(it) },
    )
}

data class BackupCounts(
    val subjects: Int,
    val topics: Int,
    val problems: Int,
    val applications: Int,
    val rounds: Int,
    val reminders: Int?,
) {
    override fun toString() =
        "$subjects subjects, $topics topics, $problems problems, $applications applications, $rounds rounds" +
            (reminders?.let { ", $it reminders" } ?: " (reminders kept)")
}

/** Pure JSON encode/decode for backups (no Android), so it can be unit-tested. */
object BackupCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(backup: Backup): String = json.encodeToString(Backup.serializer(), backup)

    /** Parses v1 to v5 JSON into the current format. Out-of-range confidence is clamped to 1..5. */
    fun decode(text: String): Backup {
        val version = try {
            json.parseToJsonElement(text).jsonObject["version"]?.jsonPrimitive?.int ?: 1
        } catch (e: Exception) {
            throw IllegalArgumentException("Not a PrepVault backup file", e)
        }
        require(version <= BackupManager.VERSION) { "Backup is from a newer app version" }
        val backup = try {
            if (version == 1) json.decodeFromString(BackupV1.serializer(), text).toCurrent()
            else json.decodeFromString(Backup.serializer(), text)
        } catch (e: Exception) {
            throw IllegalArgumentException("Not a PrepVault backup file", e)
        }
        return backup.copy(
            problems = backup.problems.map {
                it.copy(confidence = it.confidence.coerceIn(Spaced.MIN_CONFIDENCE, Spaced.MAX_CONFIDENCE))
            },
        )
    }
}

/** JSON export/import of the whole database through Storage Access Framework URIs. */
class BackupManager(
    private val context: Context,
    private val db: AppDatabase,
    private val profileStore: ProfileStore,
) {
    /** Held by import, export and auto backup so they never overlap. */
    val lock = BackupLock()

    /** The whole database, read in one transaction so the file is consistent. */
    private suspend fun snapshot(): Backup = db.withTransaction {
        val apps = db.applicationDao()
        Backup(
            exportedAt = System.currentTimeMillis(),
            subjects = db.subjectDao().all().sortedBy { it.id },
            topics = db.topicDao().all(),
            problems = db.problemDao().all(),
            applications = apps.all(),
            rounds = apps.allRounds(),
            applicationFocus = apps.allFocus(),
            reminders = db.reminderDao().all(),
            profile = profileStore.current,
            studyDays = db.studyDao().all(),
        )
    }

    /** Same JSON as a manual export. Callers must already hold [lock]. */
    suspend fun snapshotJson(): String = BackupCodec.encode(snapshot())

    suspend fun export(uri: Uri): BackupCounts = withContext(Dispatchers.IO) {
        lock.withLock {
            val backup = snapshot()
            val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("Couldn't open the file for writing")
            out.bufferedWriter().use { it.write(BackupCodec.encode(backup)) }
            backup.counts()
        }
    }

    /** Replaces ALL current data with the backup, in one transaction. Returns what was imported. */
    suspend fun import(uri: Uri): Backup = withContext(Dispatchers.IO) {
        lock.withLock { importLocked(uri) }
    }

    private suspend fun importLocked(uri: Uri): Backup {
        val input = context.contentResolver.openInputStream(uri) ?: error("Couldn't open the file")
        val backup = BackupCodec.decode(input.bufferedReader().use { it.readText() })
        require(backup.subjects.isNotEmpty()) { "Backup has no subjects" }

        val apps = db.applicationDao()
        db.withTransaction {
            // Deleting subjects and applications cascades to topics, rounds and focus rows.
            apps.deleteAll()
            db.subjectDao().deleteAll()
            db.problemDao().deleteAll()

            db.subjectDao().insertAll(backup.subjects)
            val subjectIds = backup.subjects.map { it.id }.toSet()
            db.topicDao().upsertAll(backup.topics.filter { it.subjectId in subjectIds })
            db.problemDao().upsertAll(backup.problems)
            apps.upsertAll(backup.applications)
            val appIds = backup.applications.map { it.id }.toSet()
            apps.upsertRounds(backup.rounds.filter { it.applicationId in appIds })
            apps.insertFocus(backup.applicationFocus.filter { it.applicationId in appIds && it.subjectId in subjectIds })

            if (backup.hasStudyDays) {
                db.studyDao().deleteAll()
                db.studyDao().upsertAll(backup.studyDays)
            }

            if (backup.hasReminders) {
                db.reminderDao().deleteAll()
                db.reminderDao().upsertAll(backup.reminders)
            }
        }
        backup.profile?.let(profileStore::save)
        return backup
    }

    companion object {
        const val VERSION = 5
    }
}

fun Backup.counts() = BackupCounts(
    subjects.size, topics.size, problems.size, applications.size, rounds.size,
    reminders.size.takeIf { hasReminders },
)
