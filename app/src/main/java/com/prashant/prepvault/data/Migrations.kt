package com.prashant.prepvault.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.serialization.Serializable

/**
 * v1 -> v2: "one interview = one round" becomes "one application with ordered rounds".
 * Each old interview becomes one Application plus one Round (same id for both), and
 * interview_focus becomes application_focus. No destructive fallback.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // CREATE statements must match the generated schemas/2.json exactly.
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `applications` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`company` TEXT NOT NULL, `role` TEXT NOT NULL, `status` INTEGER NOT NULL, `jdLink` TEXT NOT NULL, " +
                "`notes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `rounds` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`applicationId` INTEGER NOT NULL, `position` INTEGER NOT NULL, `name` TEXT NOT NULL, " +
                "`dateTime` INTEGER, `status` INTEGER NOT NULL, `notes` TEXT NOT NULL, " +
                "FOREIGN KEY(`applicationId`) REFERENCES `applications`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_rounds_applicationId` ON `rounds` (`applicationId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_rounds_dateTime` ON `rounds` (`dateTime`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `application_focus` (`applicationId` INTEGER NOT NULL, " +
                "`subjectId` INTEGER NOT NULL, PRIMARY KEY(`applicationId`, `subjectId`), " +
                "FOREIGN KEY(`applicationId`) REFERENCES `applications`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_application_focus_subjectId` ON `application_focus` (`subjectId`)")

        // Old status: 0 upcoming, 1 done, 2 selected, 3 rejected. See LegacyInterviewMapping.
        db.execSQL(
            "INSERT INTO `applications` (`id`, `company`, `role`, `status`, `jdLink`, `notes`, `createdAt`) " +
                "SELECT `id`, `company`, `role`, CASE `status` WHEN 2 THEN 1 WHEN 3 THEN 2 ELSE 0 END, " +
                "`jdLink`, `notes`, ? FROM `interviews`",
            arrayOf<Any>(System.currentTimeMillis()),
        )
        db.execSQL(
            "INSERT INTO `rounds` (`id`, `applicationId`, `position`, `name`, `dateTime`, `status`, `notes`) " +
                "SELECT `id`, `id`, 0, `round`, `dateTime`, CASE `status` WHEN 0 THEN 1 WHEN 3 THEN 3 ELSE 2 END, '' " +
                "FROM `interviews`"
        )
        db.execSQL(
            "INSERT INTO `application_focus` (`applicationId`, `subjectId`) " +
                "SELECT `interviewId`, `subjectId` FROM `interview_focus`"
        )
        db.execSQL("DROP TABLE `interview_focus`")
        db.execSQL("DROP TABLE `interviews`")
    }
}

/**
 * v2 -> v3: reminders table plus the two built-in reminders (daily one-liner 8:30, DSA due 21:00).
 * The user's old notification times are copied from NotifyPrefs into them once at app start
 * (Reminders.migrateRemindersIfNeeded), because SharedPreferences aren't reachable from here.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Must match the generated schemas/3.json exactly.
        db.execSQL(BuiltInReminders.CREATE_TABLE)
        BuiltInReminders.insertSql(db)
    }
}

/** v3 -> v4: DSA problems get a confidence column; existing rows take the default (3). */
object ProblemConfidenceMigration {
    const val ADD_COLUMN = "ALTER TABLE `problems` ADD COLUMN `confidence` INTEGER NOT NULL DEFAULT 3"
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(ProblemConfidenceMigration.ADD_COLUMN)
    }
}

/** v4 -> v5: study_days table for the study streak. Starts empty. */
object StudyDaysMigration {
    const val CREATE_TABLE =
        "CREATE TABLE IF NOT EXISTS `study_days` (`day` INTEGER NOT NULL, `reviews` INTEGER NOT NULL, PRIMARY KEY(`day`))"
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(StudyDaysMigration.CREATE_TABLE)
    }
}

object BuiltInReminders {
    const val CREATE_TABLE =
        "CREATE TABLE IF NOT EXISTS `reminders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "`title` TEXT NOT NULL, `kind` INTEGER NOT NULL, `repeatType` INTEGER NOT NULL, " +
            "`timeMinutes` INTEGER NOT NULL, `weekdaysMask` INTEGER NOT NULL, `intervalDays` INTEGER NOT NULL, " +
            "`startDate` INTEGER NOT NULL, `linkType` INTEGER NOT NULL, `linkId` INTEGER NOT NULL, " +
            "`enabled` INTEGER NOT NULL, `isBuiltIn` INTEGER NOT NULL)"

    const val DAILY_TITLE = "Daily one-liner"
    const val DSA_TITLE = "DSA revision"
    const val DAILY_DEFAULT_MINUTES = 8 * 60 + 30
    const val DSA_DEFAULT_MINUTES = 21 * 60

    fun dailyOneLiner(startDate: Long) = Reminder(
        title = DAILY_TITLE, kind = ReminderKind.DAILY_ONE_LINER, repeatType = RepeatType.DAILY,
        timeMinutes = DAILY_DEFAULT_MINUTES, startDate = startDate, isBuiltIn = true,
    )

    fun dsaDue(startDate: Long) = Reminder(
        title = DSA_TITLE, kind = ReminderKind.DSA_DUE, repeatType = RepeatType.DAILY,
        timeMinutes = DSA_DEFAULT_MINUTES, startDate = startDate, isBuiltIn = true,
    )

    /** Inserts both built-ins with raw SQL (used by the migration and the fresh-install seed). */
    fun insertSql(db: SupportSQLiteDatabase) {
        val today = ReminderSchedule.startOfDay(System.currentTimeMillis())
        listOf(dailyOneLiner(today), dsaDue(today)).forEach { r ->
            db.execSQL(
                "INSERT INTO `reminders` (`title`, `kind`, `repeatType`, `timeMinutes`, `weekdaysMask`, " +
                    "`intervalDays`, `startDate`, `linkType`, `linkId`, `enabled`, `isBuiltIn`) " +
                    "VALUES (?, ?, ?, ?, 0, 1, ?, 0, 0, 1, 1)",
                arrayOf<Any>(r.title, r.kind, r.repeatType, r.timeMinutes, r.startDate),
            )
        }
    }
}

/** The v1 interview row, kept only to read v1 JSON backups. */
@Serializable
data class LegacyInterview(
    val id: Long = 0,
    val company: String,
    val role: String = "",
    val dateTime: Long,
    val round: String = "Technical",
    val status: Int = 0,
    val jdLink: String = "",
    val notes: String = "",
)

@Serializable
data class LegacyInterviewFocus(val interviewId: Long, val subjectId: Long)

/** Same mapping as MIGRATION_1_2, used when importing a v1 backup. Ids are kept. */
object LegacyInterviewMapping {
    fun applicationStatus(old: Int): Int = when (old) {
        2 -> ApplicationStatus.OFFER
        3 -> ApplicationStatus.REJECTED
        else -> ApplicationStatus.IN_PROGRESS
    }

    fun roundStatus(old: Int): Int = when (old) {
        0 -> RoundStatus.SCHEDULED
        3 -> RoundStatus.NOT_CLEARED
        else -> RoundStatus.CLEARED
    }

    fun toApplication(i: LegacyInterview, createdAt: Long) = Application(
        id = i.id,
        company = i.company,
        role = i.role,
        status = applicationStatus(i.status),
        jdLink = i.jdLink,
        notes = i.notes,
        createdAt = createdAt,
    )

    fun toRound(i: LegacyInterview) = Round(
        id = i.id,
        applicationId = i.id,
        position = 0,
        name = i.round,
        dateTime = i.dateTime,
        status = roundStatus(i.status),
    )

    fun toFocus(f: LegacyInterviewFocus) = ApplicationFocus(f.interviewId, f.subjectId)
}
