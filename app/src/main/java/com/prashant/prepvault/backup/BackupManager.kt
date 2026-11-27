package com.prashant.prepvault.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.prashant.prepvault.data.AppDatabase
import com.prashant.prepvault.data.Interview
import com.prashant.prepvault.data.InterviewFocus
import com.prashant.prepvault.data.Problem
import com.prashant.prepvault.data.Subject
import com.prashant.prepvault.data.Topic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Backup(
    val version: Int = BackupManager.VERSION,
    val exportedAt: Long,
    val subjects: List<Subject>,
    val topics: List<Topic>,
    val problems: List<Problem>,
    val interviews: List<Interview>,
    val interviewFocus: List<InterviewFocus>,
)

data class BackupCounts(val subjects: Int, val topics: Int, val problems: Int, val interviews: Int) {
    override fun toString() = "$subjects subjects, $topics topics, $problems problems, $interviews interviews"
}

/** JSON export/import of the whole database through Storage Access Framework URIs. */
class BackupManager(private val context: Context, private val db: AppDatabase) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun export(uri: Uri): BackupCounts = withContext(Dispatchers.IO) {
        val backup = Backup(
            exportedAt = System.currentTimeMillis(),
            subjects = db.subjectDao().all().sortedBy { it.id },
            topics = db.topicDao().all(),
            problems = db.problemDao().all(),
            interviews = db.interviewDao().all(),
            interviewFocus = db.interviewDao().allFocus(),
        )
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("Couldn't open the file for writing")
        out.bufferedWriter().use { it.write(json.encodeToString(Backup.serializer(), backup)) }
        backup.counts()
    }

    /** Replaces ALL current data with the backup, in one transaction. Returns what was imported. */
    suspend fun import(uri: Uri): Backup = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: error("Couldn't open the file")
        val text = input.bufferedReader().use { it.readText() }
        val backup = try {
            json.decodeFromString(Backup.serializer(), text)
        } catch (e: Exception) {
            throw IllegalArgumentException("Not a PrepVault backup file", e)
        }
        require(backup.version <= VERSION) { "Backup is from a newer app version" }
        require(backup.subjects.isNotEmpty()) { "Backup has no subjects" }

        db.withTransaction {
            // Deleting subjects and interviews cascades to topics and interview_focus.
            db.interviewDao().deleteAll()
            db.subjectDao().deleteAll()
            db.problemDao().deleteAll()

            db.subjectDao().insertAll(backup.subjects)
            val subjectIds = backup.subjects.map { it.id }.toSet()
            db.topicDao().upsertAll(backup.topics.filter { it.subjectId in subjectIds })
            db.problemDao().upsertAll(backup.problems)
            db.interviewDao().upsertAll(backup.interviews)
            val interviewIds = backup.interviews.map { it.id }.toSet()
            db.interviewDao().insertFocus(
                backup.interviewFocus.filter { it.interviewId in interviewIds && it.subjectId in subjectIds }
            )
        }
        backup
    }

    companion object {
        const val VERSION = 1
    }
}

fun Backup.counts() = BackupCounts(subjects.size, topics.size, problems.size, interviews.size)
