package com.prashant.prepvault.data

import kotlinx.coroutines.flow.Flow

/** Single entry point for ViewModels. Thin wrapper over the DAOs plus spaced-revision logic. */
class Repository(db: AppDatabase) {
    private val subjects = db.subjectDao()
    private val topics = db.topicDao()
    private val problems = db.problemDao()
    private val interviews = db.interviewDao()

    // ---- Subjects ----
    fun observeSubjects(): Flow<List<Subject>> = subjects.observeAll()
    fun observeSubjectsWithCounts(): Flow<List<SubjectWithCounts>> =
        subjects.observeWithCounts(Spaced.dueCutoff())
    suspend fun getSubject(id: Long): Subject? = subjects.get(id)
    suspend fun allSubjects(): List<Subject> = subjects.all().sortedBy { it.id }
    suspend fun addSubject(name: String, isTemplated: Boolean = false): Long =
        subjects.insert(Subject(name = name.trim(), isTemplated = isTemplated))
    suspend fun deleteSubject(subject: Subject) = subjects.delete(subject)

    // ---- Topics ----
    fun observeTopics(subjectId: Long): Flow<List<Topic>> = topics.observeBySubject(subjectId)
    fun observeTopic(id: Long): Flow<Topic?> = topics.observe(id)
    fun observeDueTopics(): Flow<List<Topic>> = topics.observeDue(Spaced.dueCutoff())
    suspend fun getTopic(id: Long): Topic? = topics.get(id)

    /**
     * New topics start at stage 0, due tomorrow. The add form pre-fills [TEMPLATE_NOTES]
     * for templated subjects, so whatever the user leaves there is saved as-is.
     */
    suspend fun addTopic(topic: Topic): Long =
        topics.insert(topic.copy(id = 0, stage = 0, nextReview = Spaced.newItemNextReview()))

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
    }

    suspend fun randomOneLinerTopic(): Topic? =
        topics.oneLinerCandidates(Spaced.dueCutoff()).randomOrNull()

    suspend fun randomTopic(): Topic? = topics.random()
    suspend fun oneLinerCandidates(): List<Topic> = topics.oneLinerCandidates(Spaced.dueCutoff())
    suspend fun allTopics(): List<Topic> = topics.all()

    // ---- Problems ----
    fun observeProblems(): Flow<List<Problem>> = problems.observeAll()
    fun observeDueProblems(): Flow<List<Problem>> = problems.observeDue(Spaced.dueCutoff())
    suspend fun dueProblemCount(): Int = problems.dueCount(Spaced.dueCutoff())
    suspend fun getProblem(id: Long): Problem? = problems.get(id)

    suspend fun addProblem(problem: Problem): Long =
        problems.insert(problem.copy(id = 0, stage = 0, nextReview = Spaced.newItemNextReview()))

    suspend fun updateProblem(problem: Problem) = problems.update(problem)
    suspend fun deleteProblem(problem: Problem) = problems.delete(problem)

    /** Problems have no confidence field, so only stage and dates change. */
    suspend fun reviewProblem(problem: Problem, gotIt: Boolean) {
        val r = if (gotIt) {
            Spaced.gotIt(problem.stage, Spaced.DEFAULT_CONFIDENCE)
        } else {
            Spaced.shaky(Spaced.DEFAULT_CONFIDENCE)
        }
        problems.update(problem.copy(stage = r.stage, nextReview = r.nextReview, lastReviewed = r.lastReviewed))
    }

    // ---- Interviews ----
    fun observeInterviews(): Flow<List<Interview>> = interviews.observeAll()
    fun observeUpcomingInterviews(): Flow<List<Interview>> =
        interviews.observeUpcoming(System.currentTimeMillis())
    suspend fun getInterview(id: Long): Interview? = interviews.get(id)
    suspend fun closestInterview(): Interview? = interviews.closest(System.currentTimeMillis())
    fun observeInterview(id: Long): Flow<Interview?> = interviews.observe(id)
    fun observeFocusSubjects(interviewId: Long): Flow<List<Subject>> = interviews.observeFocusSubjects(interviewId)
    suspend fun focusSubjectIds(interviewId: Long): List<Long> = interviews.focusSubjectIds(interviewId)

    /** Insert or update an interview and replace its focus subjects. Returns the interview id. */
    suspend fun saveInterview(interview: Interview, focusSubjectIds: List<Long>): Long {
        val id = if (interview.id == 0L) {
            interviews.insert(interview)
        } else {
            interviews.update(interview)
            interview.id
        }
        interviews.setFocus(id, focusSubjectIds)
        return id
    }

    suspend fun deleteInterview(interview: Interview) = interviews.delete(interview)

    /** Revise-for-interview: ALL topics in focus subjects, plus all problems if DSA is a focus. */
    suspend fun revisionQueueForInterview(interviewId: Long): Pair<List<Topic>, List<Problem>> =
        revisionQueueForSubjects(interviews.focusSubjectIds(interviewId))

    /** One subject: all its topics in revision order, plus all problems when it is DSA. */
    suspend fun revisionQueueForSubject(subjectId: Long): Pair<List<Topic>, List<Problem>> =
        revisionQueueForSubjects(listOf(subjectId))

    /** Everything due today: due topics then due problems, each in revision order. */
    suspend fun revisionQueueDue(): Pair<List<Topic>, List<Problem>> {
        val cutoff = Spaced.dueCutoff()
        return topics.due(cutoff) to problems.due(cutoff)
    }

    private suspend fun revisionQueueForSubjects(subjectIds: List<Long>): Pair<List<Topic>, List<Problem>> {
        if (subjectIds.isEmpty()) return emptyList<Topic>() to emptyList()
        val cutoff = Spaced.dueCutoff()
        val topicList = topics.forSubjectsRevisionOrder(subjectIds, cutoff)
        val dsaId = subjects.getByName("DSA")?.id
        val problemList = if (dsaId != null && dsaId in subjectIds) problems.allRevisionOrder(cutoff) else emptyList()
        return topicList to problemList
    }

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
