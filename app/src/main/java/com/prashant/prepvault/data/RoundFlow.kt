package com.prashant.prepvault.data

/**
 * Pure rules for an application's rounds. No database or Android here.
 *
 * - Current round = first round (by position) that is not CLEARED or SKIPPED.
 * - A round set to CLEARED with no current round left -> application OFFER.
 * - A round set to NOT_CLEARED -> application REJECTED, and every later round that has no
 *   result yet becomes SKIPPED (dates kept).
 * - These rules run on every round status change. Setting the application status by hand
 *   never touches rounds.
 * - Setting a date on a NOT_SCHEDULED round makes it SCHEDULED; clearing the date of a
 *   SCHEDULED round makes it NOT_SCHEDULED.
 */
object RoundFlow {

    data class State(val application: Application, val rounds: List<Round>)

    fun ordered(rounds: List<Round>): List<Round> = rounds.sortedBy { it.position }

    fun currentRound(rounds: List<Round>): Round? =
        ordered(rounds).firstOrNull { !RoundStatus.isPassed(it.status) }

    fun applyStatus(state: State, roundId: Long, newStatus: Int): State {
        val target = state.rounds.firstOrNull { it.id == roundId } ?: return state
        var rounds = ordered(state.rounds).map { if (it.id == roundId) it.copy(status = newStatus) else it }
        var app = state.application
        when (newStatus) {
            RoundStatus.NOT_CLEARED -> {
                app = app.copy(status = ApplicationStatus.REJECTED)
                rounds = rounds.map {
                    val noResult = it.status == RoundStatus.NOT_SCHEDULED || it.status == RoundStatus.SCHEDULED
                    if (it.position > target.position && noResult) it.copy(status = RoundStatus.SKIPPED) else it
                }
            }
            RoundStatus.CLEARED -> if (currentRound(rounds) == null) {
                app = app.copy(status = ApplicationStatus.OFFER)
            }
        }
        return State(app, rounds)
    }

    /** Sets or clears a round's date and keeps NOT_SCHEDULED / SCHEDULED consistent with it. */
    fun withDate(round: Round, dateTime: Long?): Round {
        val status = when {
            dateTime != null && round.status == RoundStatus.NOT_SCHEDULED -> RoundStatus.SCHEDULED
            dateTime == null && round.status == RoundStatus.SCHEDULED -> RoundStatus.NOT_SCHEDULED
            else -> round.status
        }
        return round.copy(dateTime = dateTime, status = status)
    }

    /** Positions rewritten as 0..n-1 in current order. */
    fun renumber(rounds: List<Round>): List<Round> =
        ordered(rounds).mapIndexed { i, r -> if (r.position == i) r else r.copy(position = i) }

    /** Move one round up (delta = -1) or down (+1). */
    fun move(rounds: List<Round>, roundId: Long, delta: Int): List<Round> {
        val list = ordered(rounds).toMutableList()
        val from = list.indexOfFirst { it.id == roundId }
        val to = from + delta
        if (from < 0 || to !in list.indices) return renumber(list)
        val r = list.removeAt(from)
        list.add(to, r)
        return list.mapIndexed { i, x -> x.copy(position = i) }
    }

    /** Should this round have alerts? Only scheduled rounds of in-progress applications. */
    fun wantsAlerts(application: Application, round: Round): Boolean =
        application.status == ApplicationStatus.IN_PROGRESS &&
            round.status == RoundStatus.SCHEDULED && round.dateTime != null
}
