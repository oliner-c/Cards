package com.example.data.srs

import com.example.data.model.CardEntity
import com.example.data.model.CardState
import com.example.data.model.Rating
import com.example.data.model.SchedulerType
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong

data class SchedulingResult(
    val updatedCard: CardEntity,
    val scheduledDays: Double,
    val elapsedDays: Double,
    val intervalMillis: Long,
    val newState: CardState
)

data class SchedulingOptions(
    val desiredRetention: Double = 0.90,
    val learningStepsMinutes: List<Int> = listOf(1, 10),
    val maxIntervalDays: Double = 36500.0
)

interface SchedulerEngine {
    val type: SchedulerType
    fun previewAll(
        card: CardEntity,
        nowMillis: Long,
        options: SchedulingOptions
    ): Map<Rating, SchedulingResult>

    fun schedule(
        card: CardEntity,
        rating: Rating,
        nowMillis: Long,
        options: SchedulingOptions
    ): SchedulingResult
}

object SchedulerFactory {
    fun get(type: SchedulerType): SchedulerEngine = when (type) {
        SchedulerType.FSRS_V5 -> FsrsV5Scheduler
        SchedulerType.SM2 -> Sm2Scheduler
    }

    fun parseLearningSteps(raw: String): List<Int> {
        val parsed = raw.split(" ", ",", ";")
            .mapNotNull { it.trim().removeSuffix("m").toIntOrNull() }
            .filter { it in 1..1440 }
        return if (parsed.isEmpty()) listOf(1, 10) else parsed
    }

    fun formatIntervalShort(intervalMillis: Long, lang: String): String {
        val minutes = intervalMillis / 60_000.0
        val hours = minutes / 60.0
        val days = hours / 24.0
        return when {
            minutes < 1.0 -> when (lang) {
                "JA" -> "<1分"
                "EN" -> "<1m"
                else -> "<1м"
            }
            minutes < 60.0 -> {
                val m = minutes.roundToLong().coerceAtLeast(1)
                when (lang) {
                    "JA" -> "${m}分"
                    "EN" -> "${m}m"
                    else -> "${m}м"
                }
            }
            hours < 24.0 -> {
                val h = hours.roundToLong().coerceAtLeast(1)
                when (lang) {
                    "JA" -> "${h}時間"
                    "EN" -> "${h}h"
                    else -> "${h}ч"
                }
            }
            days < 30.0 -> {
                val d = days.roundToLong().coerceAtLeast(1)
                when (lang) {
                    "JA" -> "${d}日"
                    "EN" -> "${d}d"
                    else -> "${d}д"
                }
            }
            days < 365.0 -> {
                val months = days / 30.44
                val formatted = if (months < 10.0) String.format("%.1f", months) else "${months.roundToLong()}"
                when (lang) {
                    "JA" -> "${formatted}ヶ月"
                    "EN" -> "${formatted}mo"
                    else -> "${formatted}мес"
                }
            }
            else -> {
                val years = days / 365.25
                val formatted = String.format("%.1f", years)
                when (lang) {
                    "JA" -> "${formatted}年"
                    "EN" -> "${formatted}y"
                    else -> "${formatted}г"
                }
            }
        }
    }
}

/**
 * FSRS v5 (Free Spaced Repetition Scheduler) implementation using the standard
 * 19-parameter DSR (Difficulty, Stability, Retrievability) memory model.
 */
object FsrsV5Scheduler : SchedulerEngine {
    override val type: SchedulerType = SchedulerType.FSRS_V5

    private const val DAY_MS = 86_400_000.0
    private const val MIN_MS = 60_000.0
    private const val FACTOR = 19.0 / 81.0
    private const val DECAY = -0.5

    // Default globally optimized FSRS-5 weights (open-spaced-repetition)
    private val w = doubleArrayOf(
        0.40255, 1.18385, 3.173, 15.69105,
        7.1949, 0.5345, 1.4604, 0.0046,
        1.54575, 0.1192, 1.01925, 1.9395,
        0.11, 0.29605, 2.2698, 0.2315,
        2.9898, 0.51655, 0.6621
    )

    fun retrievability(elapsedDays: Double, stability: Double): Double {
        if (stability <= 0.0) return 0.0
        val t = max(0.0, elapsedDays)
        return (1.0 + FACTOR * t / stability).pow(DECAY)
    }

    private fun nextIntervalDays(stability: Double, desiredRetention: Double, maxIntervalDays: Double): Double {
        val r = desiredRetention.coerceIn(0.70, 0.98)
        val raw = (stability / FACTOR) * (r.pow(1.0 / DECAY) - 1.0)
        return raw.coerceIn(1.0, maxIntervalDays)
    }

    private fun initStability(rating: Rating): Double =
        max(0.1, w[rating.value - 1])

    private fun initDifficulty(rating: Rating): Double {
        val d = w[4] - exp(w[5] * (rating.value - 1)) + 1.0
        return d.coerceIn(1.0, 10.0)
    }

    private fun nextDifficulty(currentD: Double, rating: Rating): Double {
        val deltaD = -w[6] * (rating.value - 3)
        val damped = currentD + deltaD * (10.0 - currentD) / 9.0
        val target = initDifficulty(Rating.EASY)
        return (w[7] * target + (1.0 - w[7]) * damped).coerceIn(1.0, 10.0)
    }

    private fun shortTermStability(s: Double, rating: Rating): Double {
        return max(0.05, s * exp(w[17] * (rating.value - 3 + w[18])))
    }

    private fun recallStability(d: Double, s: Double, r: Double, rating: Rating): Double {
        val hardPenalty = if (rating == Rating.HARD) w[15] else 1.0
        val easyBonus = if (rating == Rating.EASY) w[16] else 1.0
        val growth = 1.0 +
            exp(w[8]) *
            (11.0 - d) *
            max(0.05, s).pow(-w[9]) *
            (exp(w[10] * (1.0 - r)) - 1.0) *
            hardPenalty *
            easyBonus
        return max(0.1, s * growth)
    }

    private fun forgetStability(d: Double, s: Double, r: Double): Double {
        val sf = w[11] *
            d.pow(-w[12]) *
            ((s + 1.0).pow(w[13]) - 1.0) *
            exp(w[14] * (1.0 - r))
        return min(max(0.1, sf), max(0.1, s))
    }

    override fun previewAll(
        card: CardEntity,
        nowMillis: Long,
        options: SchedulingOptions
    ): Map<Rating, SchedulingResult> = Rating.entries.associateWith { rating ->
        schedule(card, rating, nowMillis, options)
    }

    override fun schedule(
        card: CardEntity,
        rating: Rating,
        nowMillis: Long,
        options: SchedulingOptions
    ): SchedulingResult {
        val currentState = CardState.fromCode(card.cardState)
        val steps = options.learningStepsMinutes.ifEmpty { listOf(1, 10) }
        val elapsedDays = if (card.lastReviewAtMillis > 0L) {
            max(0.0, (nowMillis - card.lastReviewAtMillis) / DAY_MS)
        } else {
            0.0
        }

        val s0 = if (card.stability > 0.0) card.stability else initStability(rating)
        val d0 = if (card.difficulty in 1.0..10.0) card.difficulty else initDifficulty(rating)

        var newS: Double
        var newD: Double
        var newState: CardState
        var newStep = card.learningStep
        var newLapses = card.lapses
        var intervalMillis: Long
        var scheduledDays: Double

        when (currentState) {
            CardState.NEW -> {
                newS = initStability(rating)
                newD = initDifficulty(rating)
                when (rating) {
                    Rating.AGAIN -> {
                        newState = CardState.LEARNING
                        newStep = 0
                        intervalMillis = (steps.first() * MIN_MS).roundToLong()
                        scheduledDays = intervalMillis / DAY_MS
                    }
                    Rating.HARD -> {
                        newState = CardState.LEARNING
                        newStep = 0
                        val hardMins = if (steps.size >= 2) (steps[0] + steps[1]) / 2.0 else steps[0] * 1.5
                        intervalMillis = (hardMins * MIN_MS).roundToLong()
                        scheduledDays = intervalMillis / DAY_MS
                    }
                    Rating.GOOD -> {
                        if (steps.size > 1) {
                            newState = CardState.LEARNING
                            newStep = 1
                            intervalMillis = (steps[1] * MIN_MS).roundToLong()
                            scheduledDays = intervalMillis / DAY_MS
                        } else {
                            newState = CardState.REVIEW
                            newStep = 0
                            scheduledDays = nextIntervalDays(newS, options.desiredRetention, options.maxIntervalDays).roundToLong().toDouble()
                            intervalMillis = (scheduledDays * DAY_MS).roundToLong()
                        }
                    }
                    Rating.EASY -> {
                        newState = CardState.REVIEW
                        newStep = 0
                        scheduledDays = max(2.0, nextIntervalDays(newS, options.desiredRetention, options.maxIntervalDays)).roundToLong().toDouble()
                        intervalMillis = (scheduledDays * DAY_MS).roundToLong()
                    }
                }
            }

            CardState.LEARNING, CardState.RELEARNING -> {
                newS = if (elapsedDays < 1.0) shortTermStability(s0, rating) else {
                    val r = retrievability(elapsedDays, s0)
                    if (rating == Rating.AGAIN) forgetStability(d0, s0, r) else recallStability(d0, s0, r, rating)
                }
                newD = nextDifficulty(d0, rating)
                when (rating) {
                    Rating.AGAIN -> {
                        newState = currentState
                        newStep = 0
                        intervalMillis = (steps.first() * MIN_MS).roundToLong()
                        scheduledDays = intervalMillis / DAY_MS
                    }
                    Rating.HARD -> {
                        newState = currentState
                        val currentStepMins = steps.getOrElse(newStep) { steps.last() }
                        intervalMillis = (currentStepMins * 1.5 * MIN_MS).roundToLong()
                        scheduledDays = intervalMillis / DAY_MS
                    }
                    Rating.GOOD -> {
                        val nextStep = newStep + 1
                        if (currentState == CardState.LEARNING && nextStep < steps.size) {
                            newState = CardState.LEARNING
                            newStep = nextStep
                            intervalMillis = (steps[nextStep] * MIN_MS).roundToLong()
                            scheduledDays = intervalMillis / DAY_MS
                        } else {
                            newState = CardState.REVIEW
                            newStep = 0
                            scheduledDays = max(1.0, nextIntervalDays(newS, options.desiredRetention, options.maxIntervalDays).roundToLong().toDouble())
                            intervalMillis = (scheduledDays * DAY_MS).roundToLong()
                        }
                    }
                    Rating.EASY -> {
                        newState = CardState.REVIEW
                        newStep = 0
                        val goodDays = nextIntervalDays(newS, options.desiredRetention, options.maxIntervalDays).roundToLong().toDouble()
                        scheduledDays = max(goodDays + 1.0, 2.0)
                        intervalMillis = (scheduledDays * DAY_MS).roundToLong()
                    }
                }
            }

            CardState.REVIEW -> {
                val r = retrievability(elapsedDays, s0)
                newD = nextDifficulty(d0, rating)
                if (rating == Rating.AGAIN) {
                    newS = forgetStability(newD, s0, r)
                    newLapses += 1
                    newState = CardState.RELEARNING
                    newStep = 0
                    intervalMillis = (steps.first() * MIN_MS).roundToLong()
                    scheduledDays = intervalMillis / DAY_MS
                } else {
                    newS = recallStability(newD, s0, r, rating)
                    newState = CardState.REVIEW
                    newStep = 0
                    val baseGood = nextIntervalDays(s0.let { recallStability(newD, it, r, Rating.GOOD) }, options.desiredRetention, options.maxIntervalDays)
                    val rawDays = nextIntervalDays(newS, options.desiredRetention, options.maxIntervalDays)
                    scheduledDays = when (rating) {
                        Rating.HARD -> max(1.0, min(rawDays, baseGood)).roundToLong().toDouble()
                        Rating.GOOD -> max(1.0, max(rawDays, card.intervalDays + 1.0)).roundToLong().toDouble()
                        Rating.EASY -> max(baseGood + 1.0, rawDays).roundToLong().toDouble()
                        else -> max(1.0, rawDays).roundToLong().toDouble()
                    }.coerceAtMost(options.maxIntervalDays)
                    intervalMillis = (scheduledDays * DAY_MS).roundToLong()
                }
            }
        }

        val updated = card.copy(
            cardState = newState.code,
            dueAtMillis = nowMillis + intervalMillis,
            intervalDays = scheduledDays,
            reps = card.reps + 1,
            lapses = newLapses,
            learningStep = newStep,
            stability = newS,
            difficulty = newD,
            lastReviewAtMillis = nowMillis,
            updatedAt = nowMillis
        )
        return SchedulingResult(updated, scheduledDays, elapsedDays, intervalMillis, newState)
    }
}

/**
 * Classic Anki SM-2 spaced repetition algorithm with learning/relearning steps,
 * ease factor floor of 1.30, and interval graduation.
 */
object Sm2Scheduler : SchedulerEngine {
    override val type: SchedulerType = SchedulerType.SM2

    private const val DAY_MS = 86_400_000.0
    private const val MIN_MS = 60_000.0
    private const val MIN_EASE = 1.30
    private const val HARD_FACTOR = 1.20
    private const val EASY_BONUS = 1.30

    override fun previewAll(
        card: CardEntity,
        nowMillis: Long,
        options: SchedulingOptions
    ): Map<Rating, SchedulingResult> = Rating.entries.associateWith { rating ->
        schedule(card, rating, nowMillis, options)
    }

    override fun schedule(
        card: CardEntity,
        rating: Rating,
        nowMillis: Long,
        options: SchedulingOptions
    ): SchedulingResult {
        val currentState = CardState.fromCode(card.cardState)
        val steps = options.learningStepsMinutes.ifEmpty { listOf(1, 10) }
        val elapsedDays = if (card.lastReviewAtMillis > 0L) {
            max(0.0, (nowMillis - card.lastReviewAtMillis) / DAY_MS)
        } else {
            0.0
        }

        var ease = card.easeFactor.coerceAtLeast(MIN_EASE)
        var newState = currentState
        var newStep = card.learningStep
        var newLapses = card.lapses
        var scheduledDays: Double
        var intervalMillis: Long

        when (currentState) {
            CardState.NEW, CardState.LEARNING, CardState.RELEARNING -> {
                when (rating) {
                    Rating.AGAIN -> {
                        newState = if (currentState == CardState.RELEARNING) CardState.RELEARNING else CardState.LEARNING
                        newStep = 0
                        intervalMillis = (steps.first() * MIN_MS).roundToLong()
                        scheduledDays = intervalMillis / DAY_MS
                    }
                    Rating.HARD -> {
                        newState = if (currentState == CardState.RELEARNING) CardState.RELEARNING else CardState.LEARNING
                        val mins = if (newStep == 0 && steps.size >= 2) {
                            (steps[0] + steps[1]) / 2.0
                        } else {
                            steps.getOrElse(newStep) { steps.last() } * 1.5
                        }
                        intervalMillis = (mins * MIN_MS).roundToLong()
                        scheduledDays = intervalMillis / DAY_MS
                    }
                    Rating.GOOD -> {
                        val nextStep = if (currentState == CardState.NEW) 1 else newStep + 1
                        if (currentState != CardState.RELEARNING && nextStep < steps.size) {
                            newState = CardState.LEARNING
                            newStep = nextStep
                            intervalMillis = (steps[nextStep] * MIN_MS).roundToLong()
                            scheduledDays = intervalMillis / DAY_MS
                        } else {
                            newState = CardState.REVIEW
                            newStep = 0
                            scheduledDays = if (currentState == CardState.RELEARNING) {
                                max(1.0, (card.intervalDays * 0.5).roundToLong().toDouble())
                            } else {
                                1.0
                            }
                            intervalMillis = (scheduledDays * DAY_MS).roundToLong()
                        }
                    }
                    Rating.EASY -> {
                        newState = CardState.REVIEW
                        newStep = 0
                        scheduledDays = if (currentState == CardState.RELEARNING) {
                            max(2.0, card.intervalDays.roundToLong().toDouble())
                        } else {
                            4.0
                        }
                        intervalMillis = (scheduledDays * DAY_MS).roundToLong()
                    }
                }
            }

            CardState.REVIEW -> {
                val baseInterval = max(1.0, card.intervalDays)
                val lateDays = max(0.0, elapsedDays - baseInterval)
                when (rating) {
                    Rating.AGAIN -> {
                        ease = max(MIN_EASE, ease - 0.20)
                        newLapses += 1
                        newState = CardState.RELEARNING
                        newStep = 0
                        intervalMillis = (steps.first() * MIN_MS).roundToLong()
                        scheduledDays = max(1.0, (baseInterval * 0.20).roundToLong().toDouble())
                        // For immediate relearn display we keep intervalMillis in minutes; scheduledDays stores post-relearn base
                        return SchedulingResult(
                            updatedCard = card.copy(
                                cardState = newState.code,
                                dueAtMillis = nowMillis + intervalMillis,
                                intervalDays = scheduledDays,
                                reps = card.reps + 1,
                                lapses = newLapses,
                                easeFactor = ease,
                                learningStep = newStep,
                                lastReviewAtMillis = nowMillis,
                                updatedAt = nowMillis
                            ),
                            scheduledDays = intervalMillis / DAY_MS,
                            elapsedDays = elapsedDays,
                            intervalMillis = intervalMillis,
                            newState = newState
                        )
                    }
                    Rating.HARD -> {
                        ease = max(MIN_EASE, ease - 0.15)
                        scheduledDays = max(baseInterval + 1.0, (baseInterval * HARD_FACTOR).roundToLong().toDouble())
                            .coerceAtMost(options.maxIntervalDays)
                        intervalMillis = (scheduledDays * DAY_MS).roundToLong()
                    }
                    Rating.GOOD -> {
                        scheduledDays = max(baseInterval + 1.0, ((baseInterval + lateDays / 2.0) * ease).roundToLong().toDouble())
                            .coerceAtMost(options.maxIntervalDays)
                        intervalMillis = (scheduledDays * DAY_MS).roundToLong()
                    }
                    Rating.EASY -> {
                        ease += 0.15
                        scheduledDays = max(
                            baseInterval + 2.0,
                            ((baseInterval + lateDays) * ease * EASY_BONUS).roundToLong().toDouble()
                        ).coerceAtMost(options.maxIntervalDays)
                        intervalMillis = (scheduledDays * DAY_MS).roundToLong()
                    }
                }
            }
        }

        val updated = card.copy(
            cardState = newState.code,
            dueAtMillis = nowMillis + intervalMillis,
            intervalDays = scheduledDays,
            reps = card.reps + 1,
            lapses = newLapses,
            easeFactor = ease,
            learningStep = newStep,
            lastReviewAtMillis = nowMillis,
            updatedAt = nowMillis
        )
        return SchedulingResult(updated, scheduledDays, elapsedDays, intervalMillis, newState)
    }
}
