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
import com.prashant.prepvault.data.Round
import com.prashant.prepvault.data.Subject
import com.prashant.prepvault.data.Topic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Current backup format (v2): applications with rounds. */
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
)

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
    fun toV2(): Backup = Backup(
        version = BackupManager.VERSION,
        exportedAt = exportedAt,
        subjects = subjects,
        topics = topics,
        problems = problems,
        applications = interviews.map { LegacyInterviewMapping.toApplication(it, exportedAt) },
        rounds = interviews.map { LegacyInterviewMapping.toRound(it) },
        applicationFocus = interviewFocus.map { LegacyInterviewMapping.toFocus(it) },
    )
}

data class BackupCounts(val subjects: Int, val topics: Int, val problems: Int, val applications: Int, val rounds: Int) {
    override fun toString() =
        "$subjects subjects, $topics topics, $problems problems, $applications applications, $rounds rounds"
}

/** JSON export/import of the whole database through Storage Access Framework URIs. */
class BackupManager(private val context: Context, private val db: AppDatabase) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun export(uri: Uri): BackupCounts = withContext(Dispatchers.IO) {
        val apps = db.applicationDao()
        val backup = Backup(
            exportedAt = System.currentTimeMillis(),
            subjects = db.subjectDao().all().sortedBy { it.id },
            topics = db.topicDao().all(),
            problems = db.problemDao().all(),
            applications = apps.all(),
            rounds = apps.allRounds(),
            applicationFocus = apps.allFocus(),
        )
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("Couldn't open the file for writing")
        out.bufferedWriter().use { it.write(json.encodeToString(Backup.serializer(), backup)) }
        backup.counts()
    }

    /** Parses v1 or v2 JSON into the current format. */
    fun decode(text: String): Backup {
        val version = try {
            json.parseToJsonElement(text).jsonObject["version"]?.jsonPrimitive?.int ?: 1
        } catch (e: Exception) {
            throw IllegalArgumentException("Not a PrepVault backup file", e)
        }
        require(version <= VERSION) { "Backup is from a newer app version" }
        return try {
            if (version == 1) json.decodeFromString(BackupV1.serializer(), text).toV2()
            else json.decodeFromString(Backup.serializer(), text)
        } catch (e: Exception) {
            throw IllegalArgumentException("Not a PrepVault backup file", e)
        }
    }

    /** Replaces ALL current data with the backup, in one transaction. Returns what was imported. */
    suspend fun import(uri: Uri): Backup = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: error("Couldn't open the file")
        val backup = decode(input.bufferedReader().use { it.readText() })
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
        }
        backup
    }

    companion object {
        const val VERSION = 2
    }
}

fun Backup.counts() = BackupCounts(subjects.size, topics.size, problems.size, applications.size, rounds.size)
