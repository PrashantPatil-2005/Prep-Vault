package com.prashant.prepvault.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/** Single entry point for ViewModels. Thin wrapper over the DAOs plus spaced-revision logic. */
class Repository(private val db: AppDatabase) {
    private val subjects = db.subjectDao()
    private val topics = db.topicDao()
    private val problems = db.problemDao()
    private val apps = db.applicationDao()
    private val reminders = db.reminderDao()
    private val study = db.studyDao()

    fun observeStudyDays(): Flow<List<StudyDay>> = study.observeAll()

    /** Every answered card counts toward today's streak entry. */
    private suspend fun recordReview() = study.addReview(LocalDate.now().toEpochDay())

    // ---- Subjects ----
    fun observeSubjects(): Flow<List<Subject>> = subjects.observeAll()
    fun observeSubjectsWithCounts(): Flow<List<SubjectWithCounts>> =
        subjects.observeWithCounts(Spaced.dueCutoff())
    suspend fun getSubject(id: Long): Subject? = subjects.get(id)
    suspend fun allSubjects(): List<Subject> = subjects.all().sortedBy { it.id }
    suspend fun addSubject(name: String, isTemplated: Boolean = false): Long =
        subjects.insert(Subject(name = name.trim(), isTemplated = isTemplated))
    suspend fun deleteSubject(subject: Subject) = subjects.delete(subject)

    suspend fun renameSubject(id: Long, name: String) {
        subjects.get(id)?.let { subjects.update(it.copy(name = name)) }
    }

    // ---- Topics ----
    fun observeTopics(subjectId: Long): Flow<List<Topic>> = topics.observeBySubject(subjectId)
    fun observeTopic(id: Long): Flow<Topic?> = topics.observe(id)
    fun observeAllTopics(): Flow<List<Topic>> = topics.observeEverything()
    fun observeDueTopics(): Flow<List<Topic>> = topics.observeDue(Spaced.dueCutoff())
    suspend fun getTopic(id: Long): Topic? = topics.get(id)

    /**
     * New topics start at stage 0, due tomorrow. The add form pre-fills [TEMPLATE_NOTES]
     * for templated subjects, so whatever the user leaves there is saved as-is.
     */
    suspend fun addTopic(topic: Topic): Long =
        topics.insert(topic.copy(id = 0, stage = 0, nextReview = Spaced.newItemNextReview()))

    /** Bulk add in one transaction; templated subjects get the template notes, like the form. */
    suspend fun quickAddTopics(subjectId: Long, entries: List<QuickAdd.Entry>) {
        val notes = if (subjects.get(subjectId)?.isTemplated == true) TEMPLATE_NOTES else ""
        val due = Spaced.newItemNextReview()
        topics.upsertAll(
            entries.map {
                Topic(subjectId = subjectId, title = it.title, oneLiner = it.oneLiner, shortNotes = notes, nextReview = due)
            },
        )
    }

    suspend fun updateTopic(topic: Topic) = topics.update(topic)
    suspend fun deleteTopic(topic: Topic) = topics.delete(topic)

    suspend fun reviewTopic(topic: Topic, gotIt: Boolean) {
        val r = if (gotIt) Spaced.gotIt(topic.stage, topic.confidence) else Spaced.shaky(topic.confidence)
        topics.update(
            topic.copy(
                stage = r.stage,
                nextReview = r.nextReview,
                confidence = r.confidence,
                lastReviewed = r.lastReviewed,
            )
        )
        recordReview()
    }

    suspend fun randomOneLinerTopic(): Topic? =
        topics.oneLinerCandidates(Spaced.dueCutoff()).randomOrNull()

    suspend fun randomTopic(): Topic? = topics.random()
    suspend fun oneLinerCandidates(): List<Topic> = topics.oneLinerCandidates(Spaced.dueCutoff())
    suspend fun allTopics(): List<Topic> = topics.all()

    // ---- Problems ----
    fun observeProblems(): Flow<List<Problem>> = problems.observeAll()
    fun observeDueProblems(): Flow<List<Problem>> =
        problems.observeDue(Spaced.dueCutoff()).map { ProblemRules.queue(it) }
    suspend fun dueProblemCount(): Int = problems.dueCount(Spaced.dueCutoff())
    suspend fun getProblem(id: Long): Problem? = problems.get(id)

    suspend fun addProblem(problem: Problem): Long =
        problems.insert(problem.copy(id = 0, stage = 0, nextReview = Spaced.newItemNextReview()))

    suspend fun updateProblem(problem: Problem) = problems.update(ProblemRules.scheduleIfSolved(problem))

    // ---- Content packs ----

    /** What importing [parsed] would add right now. */
    suspend fun planContent(parsed: ContentPack.Parsed): ContentPack.Plan =
        ContentPack.plan(parsed, subjects.all(), topics.all(), problems.all())

    /**
     * Adds what is missing, in one transaction; nothing existing is touched. Planned again here so
     * a double tap can't add twice. Topics come due a few per day; problems start on the to-solve list.
     */
    suspend fun importContent(parsed: ContentPack.Parsed): ContentPack.Plan = db.withTransaction {
        val plan = planContent(parsed)
        plan.newSubjects.forEach { subjects.insert(Subject(name = it)) }
        val ids = subjects.all().associate { it.name.lowercase() to it.id }
        topics.upsertAll(
            plan.topics.mapIndexed { i, t ->
                Topic(
                    subjectId = ids.getValue(t.subject.lowercase()),
                    title = t.title,
                    oneLiner = t.oneLiner,
                    shortNotes = t.notes,
                    nextReview = Spaced.startOfDay(ContentPack.dueInDays(i)),
                )
            },
        )
        // The DSA list shows newest first; insert backwards so the pack's first problem is on top.
        problems.upsertAll(
            plan.problems.asReversed().map {
                Problem(
                    title = it.title,
                    pattern = it.pattern,
                    difficulty = it.difficulty,
                    link = it.link,
                    insight = it.insight,
                )
            },
        )
        plan
    }
    suspend fun deleteProblem(problem: Problem) = problems.delete(problem)

    suspend fun reviewProblem(problem: Problem, gotIt: Boolean) {
        problems.update(ProblemRules.reviewed(problem, gotIt))
        recordReview()
    }

    // ---- Applications and rounds ----
    // Alerts are not scheduled here (no Context); callers run Reminders.syncApplication after changes.

    fun observeApplicationsWithRounds(): Flow<List<ApplicationWithRounds>> =
        combine(apps.observeAll(), apps.observeAllRounds()) { list, rounds ->
            val byApp = rounds.groupBy { it.applicationId }
            list.map { ApplicationWithRounds(it, RoundFlow.ordered(byApp[it.id].orEmpty())) }
        }

    fun observeApplication(id: Long): Flow<Application?> = apps.observe(id)
    fun observeRounds(applicationId: Long): Flow<List<Round>> = apps.observeRounds(applicationId)
    fun observeFocusSubjects(applicationId: Long): Flow<List<Subject>> = apps.observeFocusSubjects(applicationId)
    suspend fun focusSubjectIds(applicationId: Long): List<Long> = apps.focusSubjectIds(applicationId)
    suspend fun getApplication(id: Long): Application? = apps.get(id)
    suspend fun getRound(id: Long): Round? = apps.getRound(id)

    /** Scheduled rounds of in-progress applications, soonest first (past ones = result pending). */
    fun observeScheduledRounds(): Flow<List<RoundWithCompany>> = apps.observeScheduledRounds()
    suspend fun closestScheduledRound(): RoundWithCompany? = apps.closestScheduledRound(System.currentTimeMillis())

    suspend fun state(applicationId: Long): RoundFlow.State? =
        apps.get(applicationId)?.let { RoundFlow.State(it, apps.rounds(applicationId)) }

    suspend fun allStates(): List<RoundFlow.State> {
        val byApp = apps.allRounds().groupBy { it.applicationId }
        return apps.all().map { RoundFlow.State(it, RoundFlow.ordered(byApp[it.id].orEmpty())) }
    }

    /** New application with the default rounds (OA, Technical 1, Technical 2, HR). Returns its id. */
    suspend fun createApplication(application: Application, focusSubjectIds: List<Long>): Long =
        apps.create(
            application.copy(id = 0, createdAt = System.currentTimeMillis()),
            RoundNames.DEFAULTS,
            focusSubjectIds,
        )

    suspend fun updateApplication(application: Application, focusSubjectIds: List<Long>) {
        apps.update(application)
        apps.setFocus(application.id, focusSubjectIds)
    }

    /** Overall status set by hand: rounds are not touched. */
    suspend fun setApplicationStatus(applicationId: Long, status: Int) {
        apps.get(applicationId)?.let { apps.update(it.copy(status = status)) }
    }

    suspend fun deleteApplication(application: Application) = apps.delete(application)

    /** Writes an application and its full round list (flow changes, reorder, undo). */
    suspend fun saveState(state: RoundFlow.State) =
        apps.replaceRounds(state.application, RoundFlow.renumber(state.rounds))

    /**
     * Applies RoundFlow to a round status change. Returns (before, after) so the UI can offer
     * Undo by saving `before` again.
     */
    suspend fun setRoundStatus(roundId: Long, status: Int): Pair<RoundFlow.State, RoundFlow.State>? {
        val round = apps.getRound(roundId) ?: return null
        val before = state(round.applicationId) ?: return null
        val after = RoundFlow.applyStatus(before, roundId, status)
        saveState(after)
        return before to after
    }

    /** Saves edits to one round (name, date, notes, status). Status changes go through RoundFlow. */
    suspend fun updateRound(edited: Round) {
        val before = state(edited.applicationId) ?: return
        val old = before.rounds.firstOrNull { it.id == edited.id } ?: return
        val withEdit = before.copy(rounds = before.rounds.map { if (it.id == edited.id) edited.copy(status = old.status) else it })
        val after = if (edited.status != old.status) RoundFlow.applyStatus(withEdit, edited.id, edited.status) else withEdit
        saveState(after)
    }

    suspend fun scheduleRound(roundId: Long, dateTime: Long?) {
        val round = apps.getRound(roundId) ?: return
        val before = state(round.applicationId) ?: return
        saveState(before.copy(rounds = before.rounds.map { if (it.id == roundId) RoundFlow.withDate(it, dateTime) else it }))
    }

    /** Adds a round at the end. Returns its id. */
    suspend fun addRound(applicationId: Long, name: String, dateTime: Long?, notes: String): Long {
        val position = apps.rounds(applicationId).size
        val round = RoundFlow.withDate(Round(applicationId = applicationId, position = position, name = name.trim()), dateTime)
        return apps.insertRound(round.copy(notes = notes))
    }

    suspend fun deleteRound(roundId: Long) {
        val round = apps.getRound(roundId) ?: return
        val before = state(round.applicationId) ?: return
        saveState(before.copy(rounds = before.rounds.filter { it.id != roundId }))
    }

    suspend fun moveRound(roundId: Long, delta: Int) {
        val round = apps.getRound(roundId) ?: return
        val before = state(round.applicationId) ?: return
        saveState(before.copy(rounds = RoundFlow.move(before.rounds, roundId, delta)))
    }

    /** Revise-for-application: ALL topics in focus subjects, plus all problems if DSA is a focus. */
    suspend fun revisionQueueForApplication(applicationId: Long): Pair<List<Topic>, List<Problem>> =
        revisionQueueForSubjects(apps.focusSubjectIds(applicationId))

    /** One subject: all its topics in revision order, plus all problems when it is DSA. */
    suspend fun revisionQueueForSubject(subjectId: Long): Pair<List<Topic>, List<Problem>> =
        revisionQueueForSubjects(listOf(subjectId))

    /** Everything rated 1 or 2, due or not. */
    suspend fun revisionQueueWeak(): Pair<List<Topic>, List<Problem>> =
        WeakSpots.topics(topics.all()) to ProblemRules.queue(WeakSpots.problems(problems.all()))

    /** Everything due today: due topics then due problems, each in revision order. */
    suspend fun revisionQueueDue(): Pair<List<Topic>, List<Problem>> {
        val cutoff = Spaced.dueCutoff()
        return topics.due(cutoff) to ProblemRules.queue(problems.due(cutoff))
    }

    private suspend fun revisionQueueForSubjects(subjectIds: List<Long>): Pair<List<Topic>, List<Problem>> {
        if (subjectIds.isEmpty()) return emptyList<Topic>() to emptyList()
        val cutoff = Spaced.dueCutoff()
        val topicList = topics.forSubjectsRevisionOrder(subjectIds, cutoff)
        val dsaId = subjects.getByName("DSA")?.id
        val problemList = if (dsaId != null && dsaId in subjectIds) {
            ProblemRules.queue(problems.all().filterNot(ProblemRules::isBacklog))
        } else {
            emptyList()
        }
        return topicList to problemList
    }

    // ---- Reminders ----
    // Scheduling is not done here (no Context); callers run Reminders.syncReminder after changes.

    fun observeReminders(): Flow<List<Reminder>> = reminders.observeAll()
    suspend fun getReminder(id: Long): Reminder? = reminders.get(id)
    suspend fun allReminders(): List<Reminder> = reminders.all()
    suspend fun reminderByKind(kind: Int): Reminder? = reminders.byKind(kind)

    /** Insert (id == 0) or update. Returns the saved reminder with its id. */
    suspend fun saveReminder(reminder: Reminder): Reminder =
        if (reminder.id == 0L) reminder.copy(id = reminders.insert(reminder))
        else reminder.also { reminders.update(it) }

    /** Built-in reminders can't be deleted. Returns false if refused. */
    suspend fun deleteReminder(reminder: Reminder): Boolean {
        if (reminder.isBuiltIn) return false
        reminders.delete(reminder)
        return true
    }

    /** Re-creates any missing built-in reminder (after importing an old or edited backup). */
    suspend fun ensureBuiltInReminders() {
        val today = ReminderSchedule.startOfDay(System.currentTimeMillis())
        if (reminders.byKind(ReminderKind.DAILY_ONE_LINER) == null) reminders.insert(BuiltInReminders.dailyOneLiner(today))
        if (reminders.byKind(ReminderKind.DSA_DUE) == null) reminders.insert(BuiltInReminders.dsaDue(today))
    }

    /** Everything a custom reminder can link to, for the link picker. */
    suspend fun allApplications(): List<Application> = apps.all().sortedBy { it.company.lowercase() }

    companion object {
        val TEMPLATE_NOTES = listOf(
            "Pitch:",
            "Architecture:",
            "Stack:",
            "Hardest problem and fix:",
            "Why X over Y:",
            "Numbers / results:",
            "Likely questions:",
        ).joinToString("\n")
    }
}
