package com.vocap.android.data

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * FSRS-5（Free Spaced Repetition Scheduler）核心算法，从 vocap 桌面版
 * `src/shared/fsrs.ts` 原样移植到 Kotlin。
 * 权重为官方公开的 FSRS-5 默认 19 参数（open-spaced-repetition, MIT）。
 */
object Fsrs {
    const val AGAIN = 1
    const val HARD = 2
    const val GOOD = 3
    const val EASY = 4

    const val DEFAULT_RETENTION = 0.9

    private val W = doubleArrayOf(
        0.40255, 1.18385, 3.173, 15.69105,
        7.1949, 0.5345, 1.4604, 0.0046,
        1.54575, 0.1192, 1.01925,
        1.9395, 0.11, 0.29605, 2.2698,
        0.2315, 2.9898,
        0.51655, 0.6621
    )

    private const val DECAY = -0.5
    private const val FACTOR = 19.0 / 81.0
    private const val MS_PER_DAY = 86_400_000.0
    private const val MAX_INTERVAL = 36500.0

    /** 状态：0 新词 / 1 学习中 / 2 复习中 / 3 重学中 */
    data class Card(
        val state: Int = 0,
        val stability: Double = 0.0,
        val difficulty: Double = 0.0,
        val reps: Int = 0,
        val lapses: Int = 0,
        val dueAt: Long = 0L,
        val lastReviewAt: Long = 0L,
    )

    data class Outcome(
        val card: Card,
        val intervalDays: Int,
        val requeueGap: Int,
        val graduated: Boolean,
    )

    private data class Raw(
        val state: Int,
        val stability: Double,
        val difficulty: Double,
        val lapses: Int,
        val rawDays: Int,
        val graduated: Boolean,
        val requeueGap: Int,
    )

    fun retrievability(elapsedDays: Double, stability: Double): Double {
        if (stability <= 0) return 0.0
        if (elapsedDays <= 0) return 1.0
        return Math.pow(1.0 + (FACTOR * elapsedDays) / stability, DECAY)
    }

    private fun clamp(v: Double, min: Double, max: Double): Double = Math.min(max, Math.max(min, v))

    private fun round2(v: Double): Double = Math.round(v * 100) / 100.0

    private fun intervalForStability(stability: Double, retention: Double): Int {
        val r = clamp(retention, 0.75, 0.97)
        val raw = (stability / FACTOR) * (Math.pow(r, 1.0 / DECAY) - 1.0)
        return clamp(Math.round(raw).toDouble(), 1.0, MAX_INTERVAL).toInt()
    }

    private fun initStability(rating: Int): Double = Math.max(0.1, W[rating - 1])

    private fun initDifficulty(rating: Int): Double =
        clamp(W[4] - Math.exp(W[5] * (rating - 1)) + 1.0, 1.0, 10.0)

    private fun nextDifficulty(d: Double, rating: Int): Double {
        val deltaD = -W[6] * (rating - 3)
        val damped = d + (deltaD * (10 - d)) / 9.0
        val d0Easy = initDifficulty(4)
        return clamp(W[7] * d0Easy + (1 - W[7]) * damped, 1.0, 10.0)
    }

    private fun shortTermStability(s: Double, rating: Int): Double =
        Math.max(0.1, s * Math.exp(W[17] * (rating - 3 + W[18])))

    private fun recallStability(d: Double, s: Double, r: Double, rating: Int): Double {
        val hardPenalty = if (rating == 2) W[15] else 1.0
        val easyBonus = if (rating == 4) W[16] else 1.0
        val factor = Math.exp(W[8]) * (11 - d) * Math.pow(s, -W[9]) *
            (Math.exp((1 - r) * W[10]) - 1) * hardPenalty * easyBonus + 1
        return Math.max(0.1, s * factor)
    }

    private fun forgetStability(d: Double, s: Double, r: Double): Double {
        val next = W[11] * Math.pow(d, -W[12]) * (Math.pow(s + 1, W[13]) - 1) *
            Math.exp((1 - r) * W[14])
        return clamp(next, 0.1, s)
    }

    private fun startOfDay(ts: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(ts).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()

    private fun dayStartAfter(now: Long, days: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(now).atZone(zone).toLocalDate().plusDays(days)
            .atStartOfDay(zone).toInstant().toEpochMilli()

    private fun calendarDaysBetween(from: Long, to: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        if (from <= 0 || to <= from) return 0
        val a = Instant.ofEpochMilli(from).atZone(zone).toLocalDate()
        val b = Instant.ofEpochMilli(to).atZone(zone).toLocalDate()
        return ChronoUnit.DAYS.between(a, b).coerceAtLeast(0)
    }

    private fun computeRaw(prev: Card, rating: Int, retention: Double, now: Long): Raw {
        val isNew = prev.state == 0 || prev.stability <= 0.0
        if (isNew) {
            val s = initStability(rating)
            val d = initDifficulty(rating)
            return when (rating) {
                AGAIN -> Raw(1, s, d, prev.lapses, 0, false, 3)
                HARD -> Raw(1, s, d, prev.lapses, 0, false, 6)
                else -> Raw(2, s, d, prev.lapses, intervalForStability(s, retention), true, 0)
            }
        }

        val calDays = calendarDaysBetween(prev.lastReviewAt, now)
        val actualDays = if (prev.lastReviewAt > 0)
            Math.max(0.0, (now - prev.lastReviewAt).toDouble() / MS_PER_DAY) else 0.0
        val sameDay = calDays < 1
        val elapsedDays = if (sameDay) actualDays else Math.max(calDays.toDouble(), actualDays)
        val dPrev = if (prev.difficulty > 0) prev.difficulty else 5.0
        val dNext = nextDifficulty(dPrev, rating)

        // 学习/重学状态
        if (prev.state == 1 || prev.state == 3) {
            val sNext = if (sameDay) shortTermStability(prev.stability, rating)
            else if (rating == AGAIN) forgetStability(dPrev, prev.stability, retrievability(elapsedDays, prev.stability))
            else recallStability(dPrev, prev.stability, retrievability(elapsedDays, prev.stability), rating)
            return when (rating) {
                AGAIN -> Raw(prev.state, sNext, dNext, prev.lapses, 0, false, 3)
                HARD -> Raw(prev.state, sNext, dNext, prev.lapses, 0, false, 6)
                else -> Raw(2, sNext, dNext, prev.lapses, intervalForStability(sNext, retention), true, 0)
            }
        }

        // 复习状态
        val r = retrievability(elapsedDays, prev.stability)
        if (rating == AGAIN) {
            val sForget = if (sameDay) Math.min(prev.stability, shortTermStability(prev.stability, 1))
            else forgetStability(dPrev, prev.stability, r)
            return Raw(3, sForget, dNext, prev.lapses + 1, 0, false, 3)
        }
        val sRecall = if (sameDay) shortTermStability(prev.stability, rating)
        else recallStability(dPrev, prev.stability, r, rating)
        return Raw(2, sRecall, dNext, prev.lapses, intervalForStability(sRecall, retention), true, 0)
    }

    /** 同时计算四档评分的结果（与 vocap 一致，保证按钮间隔单调）。 */
    fun scheduleAll(
        prev: Card?,
        retention: Double = DEFAULT_RETENTION,
        now: Long = System.currentTimeMillis(),
    ): Map<Int, Outcome> {
        val p = prev ?: Card()
        val t1 = computeRaw(p, AGAIN, retention, now)
        val t2 = computeRaw(p, HARD, retention, now)
        val t3 = computeRaw(p, GOOD, retention, now)
        val t4 = computeRaw(p, EASY, retention, now)

        val hardDays = if (t2.graduated) Math.max(1, t2.rawDays) else 0
        var goodDays = Math.max(1, t3.rawDays)
        var easyDays = Math.max(goodDays + 1, t4.rawDays)
        if (t2.graduated) {
            if (hardDays >= goodDays) goodDays = hardDays + 1
            if (easyDays <= goodDays) easyDays = goodDays + 1
        }

        fun build(t: Raw, days: Int): Outcome {
            val dueAt = if (t.graduated) {
                dayStartAfter(now, days.toLong())
            } else {
                now + (if (t.requeueGap <= 3) 2 else 10) * 60_000L
            }
            return Outcome(
                card = Card(
                    state = t.state,
                    stability = round2(t.stability),
                    difficulty = round2(t.difficulty),
                    reps = p.reps + 1,
                    lapses = t.lapses,
                    dueAt = dueAt,
                    lastReviewAt = now,
                ),
                intervalDays = days,
                requeueGap = t.requeueGap,
                graduated = t.graduated,
            )
        }

        return mapOf(
            AGAIN to build(t1, 0),
            HARD to build(t2, hardDays),
            GOOD to build(t3, goodDays),
            EASY to build(t4, easyDays),
        )
    }

    fun schedule(
        prev: Card?,
        rating: Int,
        retention: Double = DEFAULT_RETENTION,
        now: Long = System.currentTimeMillis(),
    ): Outcome = scheduleAll(prev, retention, now)[rating]!!

    /** 是否今天到期（与 vocap 的 isRecordDueForReview 一致）。 */
    fun isDueToday(state: Int, dueAt: Long, endOfToday: Long): Boolean {
        if (state == 0) return false
        if (state == 1 || state == 3) return true
        return dueAt > 0 && dueAt <= endOfToday
    }

    /** 已掌握：复习态且稳定性 >= 60 天。 */
    fun isMastered(state: Int, stability: Double): Boolean = state == 2 && stability >= 60.0
}
