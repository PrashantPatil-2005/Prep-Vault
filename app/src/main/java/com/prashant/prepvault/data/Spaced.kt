package com.prashant.prepvault.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Spaced revision rules shared by topics and problems.
 *
 * Intervals by stage: 1, 3, 7, 21, 45 days.
 * New item: stage 0, nextReview = tomorrow.
 * Got it: stage + 1 (max 4), nextReview = today + interval(newStage), confidence + 1 (max 5).
 * Shaky: stage = 0, nextReview = tomorrow, confidence - 1 (min 1).
 *
 * All review dates are the start of a local day, in epoch millis.
 */
object Spaced {
    val INTERVAL_DAYS = intArrayOf(1, 3, 7, 21, 45)
    const val MAX_STAGE = 4
    const val MIN_CONFIDENCE = 1
    const val MAX_CONFIDENCE = 5
    const val DEFAULT_CONFIDENCE = 3

    data class Result(
        val stage: Int,
        val nextReview: Long,
        val confidence: Int,
        val lastReviewed: Long,
    )

    fun startOfDay(
        daysFromToday: Long,
        now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        .plusDays(daysFromToday)
        .atStartOfDay(zone).toInstant().toEpochMilli()

    fun today(now: Long = System.currentTimeMillis()): Long = startOfDay(0, now)
    fun tomorrow(now: Long = System.currentTimeMillis()): Long = startOfDay(1, now)

    /** Start of tomorrow: anything with nextReview before this counts as due. */
    fun dueCutoff(now: Long = System.currentTimeMillis()): Long = tomorrow(now)

    fun intervalFor(stage: Int): Int = INTERVAL_DAYS[stage.coerceIn(0, MAX_STAGE)]

    /** Initial schedule for a newly created item. */
    fun newItemNextReview(now: Long = System.currentTimeMillis()): Long = tomorrow(now)

    fun gotIt(stage: Int, confidence: Int, now: Long = System.currentTimeMillis()): Result {
        val newStage = (stage + 1).coerceAtMost(MAX_STAGE)
        return Result(
            stage = newStage,
            nextReview = startOfDay(intervalFor(newStage).toLong(), now),
            confidence = (confidence + 1).coerceAtMost(MAX_CONFIDENCE),
            lastReviewed = now,
        )
    }

    fun shaky(confidence: Int, now: Long = System.currentTimeMillis()): Result = Result(
        stage = 0,
        nextReview = tomorrow(now),
        confidence = (confidence - 1).coerceAtLeast(MIN_CONFIDENCE),
        lastReviewed = now,
    )

    fun isDue(nextReview: Long?, now: Long = System.currentTimeMillis()): Boolean =
        nextReview != null && nextReview < dueCutoff(now)

    fun localDate(millis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
}
