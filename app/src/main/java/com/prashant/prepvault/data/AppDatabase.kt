package com.prashant.prepvault.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Subject::class, Topic::class, Problem::class,
        Application::class, Round::class, ApplicationFocus::class,
        Reminder::class, StudyDay::class,
    ],
    // v2: interviews -> applications with rounds (MIGRATION_1_2).
    // v3: reminders table with the two built-in reminders (MIGRATION_2_3).
    // v4: problems.confidence (MIGRATION_3_4).
    // v5: study_days (MIGRATION_4_5). All in Migrations.kt.
    version = 5,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun topicDao(): TopicDao
    abstract fun problemDao(): ProblemDao
    abstract fun applicationDao(): ApplicationDao
    abstract fun reminderDao(): ReminderDao
    abstract fun studyDao(): StudyDao

    companion object {
        private const val DB_NAME = "prepvault.db"

        /** Seeded on first launch, in this order. Second value = isTemplated. */
        val SEED_SUBJECTS = listOf(
            "DSA" to false,
            "OS" to false,
            "DBMS" to false,
            "CN" to false,
            "OOP" to false,
            "System Design" to false,
            "Projects" to true,
            "Research" to true,
            "AI/ML" to false,
            "DevOps" to false,
        )

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, DB_NAME)
                .addCallback(SeedCallback)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .build()
    }

    /** Runs once, when the database file is first created (fresh installs only). */
    private object SeedCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            SEED_SUBJECTS.forEach { (name, templated) ->
                db.execSQL(
                    "INSERT OR IGNORE INTO subjects (name, isTemplated) VALUES (?, ?)",
                    arrayOf<Any>(name, if (templated) 1 else 0),
                )
            }
            BuiltInReminders.insertSql(db)
        }
    }
}
