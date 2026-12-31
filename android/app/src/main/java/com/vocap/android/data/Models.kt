package com.vocap.android.data

/** 一条双语例句。zh 可能为空（仅英文例句）。 */
data class Example(val en: String, val zh: String = "")

/** 词条（来自开源词书 + ECDICT 英文释义 + Tatoeba 例句）。 */
data class Word(
    val id: Long = 0,
    val bookId: String,
    val text: String,
    val us: String,
    val uk: String,
    val trans: List<String>,
    val enDef: String,
    val examples: List<Example>,
) {
    /** 最常见的一条中文释义（用于 4 选 1 选项）。 */
    val mainTrans: String
        get() = trans.take(2).joinToString(" ")
}

/** 词书元信息（assets/catalog.json）。 */
data class BookMeta(
    val id: String,
    val name: String,
    val short: String,
    val eng: String,
    val category: String,
    val desc: String,
    val color: String,
    val count: Int,
)

/** 学习进度（FSRS 状态）。 */
data class WordProgress(
    val wordId: Long,
    val state: Int,
    val stability: Double,
    val difficulty: Double,
    val reps: Int,
    val lapses: Int,
    val dueAt: Long,
    val lastReviewAt: Long,
    val firstLearnAt: Long,
)

/** 某一天的统计。 */
data class DailyStat(
    val date: String,
    val learned: Int,
    val reviewed: Int,
    val durationSec: Int,
    val checkedIn: Boolean,
)

data class BookProgress(
    val learned: Int,
    val total: Int,
    val due: Int,
    val mastered: Int,
)

data class StatsSummary(
    val todayLearned: Int = 0,
    val todayReviewed: Int = 0,
    val totalLearned: Int = 0,
    val totalReviewed: Int = 0,
    val todayDurationSec: Int = 0,
    val totalDurationSec: Int = 0,
    val streak: Int = 0,
    val checkInDays: Int = 0,
)

data class CalendarDay(
    val date: String,
    val dayOfMonth: Int,
    val weekLabel: String,
    val active: Boolean,
    val checkedIn: Boolean,
    val isToday: Boolean,
)

data class HomeSummary(
    val book: BookMeta,
    /** 今日还可以学的新词数（受每日目标限制）。 */
    val learnLeft: Int,
    /** 当前词书里还没学过的新词总数。 */
    val newLeft: Int,
    /** 到期复习数。 */
    val dueCount: Int,
    val todayLearned: Int,
    val todayReviewed: Int,
    val checkedIn: Boolean,
    val streak: Int,
    /** 首页大标题词（今日一词：下一个待学词，若无则当前词书第一个词）。 */
    val wordOfDay: Word?,
    /** 随身听队列（今日已学 + 词书补充）。 */
    val listening: List<Word>,
)

/** 学习/复习会话里的一个词条。 */
data class StudyItem(
    val word: Word,
    val progress: WordProgress? = null,
    val requeued: Boolean = false,
)

data class StudySession(
    val mode: String,
    val items: MutableList<StudyItem>,
)

/** 选择题选项：中文释义 + 来源单词（用于「混淆项辨析」显示混淆词）。 */
data class OptionItem(val text: String, val word: String = "")
