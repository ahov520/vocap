package com.vocap.android.data

import android.content.Context
import com.vocap.android.util.Dates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * 业务仓库：词书懒加载、学习会话、FSRS 进度与统计。
 */
class Repository(context: Context) {
    private val appContext = context.applicationContext
    val db = Db(appContext)
    val prefs = Prefs(appContext)
    val catalog: List<BookMeta> = loadCatalog()

    private fun loadCatalog(): List<BookMeta> {
        val text = appContext.assets.open("catalog.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(text)
        val out = ArrayList<BookMeta>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(
                BookMeta(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    short = o.optString("short"),
                    eng = o.optString("eng"),
                    category = o.optString("category"),
                    desc = o.optString("desc"),
                    color = o.optString("color"),
                    count = o.optInt("count"),
                )
            )
        }
        return out
    }

    fun bookMeta(id: String): BookMeta = catalog.firstOrNull { it.id == id } ?: catalog.first()

    /** 首次选中某本词书时，从 assets 懒加载词条进 SQLite。 */
    suspend fun ensureBookLoaded(bookId: String) = withContext(Dispatchers.IO) {
        if (db.countWords(bookId) > 0) return@withContext
        val text = appContext.assets.open("dicts/$bookId.json").bufferedReader().use { it.readText() }
        val root = JSONObject(text)
        val arr = root.getJSONArray("words")
        val words = ArrayList<Word>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val trans = ArrayList<String>()
            val ta = o.optJSONArray("t")
            if (ta != null) for (j in 0 until ta.length()) trans.add(ta.optString(j))
            val exs = ArrayList<Example>()
            val ea = o.optJSONArray("e")
            if (ea != null) for (j in 0 until ea.length()) {
                val eo = ea.optJSONObject(j) ?: continue
                val en = eo.optString("en")
                if (en.isNotBlank()) exs.add(Example(en, eo.optString("zh")))
            }
            words.add(
                Word(
                    bookId = bookId,
                    text = o.optString("w"),
                    us = o.optString("us"),
                    uk = o.optString("uk"),
                    trans = trans,
                    enDef = o.optString("d"),
                    examples = exs,
                )
            )
        }
        db.insertBookWords(bookId, words)
    }

    // ------------------------------------------------------------------ home

    fun computeStreak(): Int {
        val dates = db.checkedInDates()
        var day = Dates.today()
        if (!dates.contains(day)) day = Dates.prevDay(day)
        var n = 0
        while (dates.contains(day)) {
            n++
            day = Dates.prevDay(day)
        }
        return n
    }

    fun buildHome(): HomeSummary {
        val book = bookMeta(prefs.currentBook)
        val today = Dates.today()
        val stat = db.dailyStat(today)
        val bp = db.bookProgress(book.id, Dates.endOfToday())
        val total = if (bp.total > 0) bp.total else book.count
        val newLeft = (total - bp.learned).coerceAtLeast(0)
        val quotaLeft = (prefs.dailyTarget - stat.learned).coerceAtLeast(0)
        val wordOfDay = db.newWords(book.id, 1).firstOrNull() ?: db.firstWords(book.id, 1).firstOrNull()

        var listening = db.wordsStudiedOn(book.id, today)
        if (listening.size < 8) {
            val ids = listening.map { it.id }.toSet()
            val extra = db.firstWords(book.id, 24).filter { it.id !in ids }
            listening = (listening + extra).take(20)
        }

        return HomeSummary(
            book = book,
            learnLeft = minOf(quotaLeft, newLeft),
            newLeft = newLeft,
            dueCount = bp.due,
            todayLearned = stat.learned,
            todayReviewed = stat.reviewed,
            checkedIn = stat.checkedIn,
            streak = computeStreak(),
            wordOfDay = wordOfDay,
            listening = listening,
        )
    }

    fun buildStats(): StatsSummary {
        val today = Dates.today()
        val t = db.dailyStat(today)
        val total = db.totalStats()
        return total.copy(
            todayLearned = t.learned,
            todayReviewed = t.reviewed,
            todayDurationSec = t.durationSec,
            streak = computeStreak(),
        )
    }

    fun buildCalendar(): List<CalendarDay> {
        val dates = Dates.lastDates(28)
        val map = db.statsSince(dates.first())
        val today = Dates.today()
        return dates.map { d ->
            val st = map[d]
            CalendarDay(
                date = d,
                dayOfMonth = Dates.dayOfMonth(d),
                weekLabel = Dates.weekLetter(d),
                active = st != null && (st.learned + st.reviewed > 0 || st.checkedIn),
                checkedIn = st?.checkedIn == true,
                isToday = d == today,
            )
        }
    }

    fun bookProgressMap(): Map<String, BookProgress> {
        val end = Dates.endOfToday()
        return catalog.associate { meta ->
            val bp = db.bookProgress(meta.id, end)
            meta.id to if (bp.total > 0) bp else bp.copy(total = meta.count)
        }
    }

    fun checkIn() {
        db.setCheckedIn(Dates.today())
    }

    fun addDuration(seconds: Int) {
        if (seconds > 0) db.addDuration(Dates.today(), seconds.coerceAtMost(3600))
    }

    // ------------------------------------------------------------- sessions

    fun buildLearnSession(): StudySession? {
        val bookId = prefs.currentBook
        val today = Dates.today()
        val stat = db.dailyStat(today)
        val quotaLeft = (prefs.dailyTarget - stat.learned).coerceAtLeast(0)
        if (quotaLeft <= 0) return null
        val words = db.newWords(bookId, minOf(10, quotaLeft))
        if (words.isEmpty()) return null
        return StudySession("learn", words.map { StudyItem(it) }.toMutableList())
    }

    fun buildReviewSession(): StudySession? {
        val words = db.dueWords(prefs.currentBook, Dates.endOfToday(), 20)
        if (words.isEmpty()) return null
        return StudySession(
            "review",
            words.map { StudyItem(it, db.getProgress(it.id)) }.toMutableList()
        )
    }

    /** 生成 4 选 1 的释义选项（含正确项，已打乱）。 */
    fun buildOptions(word: Word, items: List<StudyItem>): List<String> {
        val correct = word.mainTrans
        val out = ArrayList<String>()
        out.add(correct)
        val pool = items.map { it.word }.shuffled() + items.map { it.word }
        for (w in pool) {
            if (out.size >= 4) break
            if (w.id == word.id) continue
            val t = w.mainTrans
            if (t.isNotBlank() && t != correct && !out.contains(t)) out.add(t)
        }
        if (out.size < 4) {
            for (t in db.randomTrans(word.bookId, correct, 6)) {
                if (out.size >= 4) break
                if (t != correct && !out.contains(t)) out.add(t)
            }
        }
        return out.shuffled()
    }

    /** 与 buildOptions 相同的选法，但带上每个选项来源的单词（混淆项辨析用）。 */
    fun buildOptionItems(word: Word, items: List<StudyItem>): List<OptionItem> {
        val correct = word.mainTrans
        val out = ArrayList<OptionItem>()
        out.add(OptionItem(correct, word.text))
        val pool = items.map { it.word }.shuffled() + items.map { it.word }
        for (w in pool) {
            if (out.size >= 4) break
            if (w.id == word.id) continue
            val t = w.mainTrans
            if (t.isNotBlank() && t != correct && out.none { it.text == t }) out.add(OptionItem(t, w.text))
        }
        if (out.size < 4) {
            for (t in db.randomTrans(word.bookId, correct, 6)) {
                if (out.size >= 4) break
                if (t != correct && out.none { it.text == t }) out.add(OptionItem(t, ""))
            }
        }
        return out.shuffled()
    }

    /** 学习完一个新词：全对 -> Good，有过错误 -> Hard。 */
    fun finishLearnWord(wordId: Long, hadError: Boolean) {
        val now = System.currentTimeMillis()
        val prev = db.getProgress(wordId)
        val card = prev?.let {
            Fsrs.Card(it.state, it.stability, it.difficulty, it.reps, it.lapses, it.dueAt, it.lastReviewAt)
        }
        val rating = if (hadError) Fsrs.HARD else Fsrs.GOOD
        val out = Fsrs.schedule(card, rating, now = now)
        val c = out.card
        db.saveProgress(
            WordProgress(
                wordId = wordId,
                state = c.state,
                stability = c.stability,
                difficulty = c.difficulty,
                reps = c.reps,
                lapses = c.lapses,
                dueAt = c.dueAt,
                lastReviewAt = c.lastReviewAt,
                firstLearnAt = prev?.firstLearnAt?.takeIf { it > 0 } ?: now,
            )
        )
        db.addLearned(Dates.today())
    }

    /** 复习评分。countStat=false 用于本轮内 AGAIN 重新插队的词，避免重复计数。 */
    fun gradeReview(wordId: Long, rating: Int, countStat: Boolean) {
        val now = System.currentTimeMillis()
        val prev = db.getProgress(wordId) ?: return
        val card = Fsrs.Card(prev.state, prev.stability, prev.difficulty, prev.reps, prev.lapses, prev.dueAt, prev.lastReviewAt)
        val out = Fsrs.schedule(card, rating, now = now)
        val c = out.card
        db.saveProgress(
            WordProgress(
                wordId = wordId,
                state = c.state,
                stability = c.stability,
                difficulty = c.difficulty,
                reps = c.reps,
                lapses = c.lapses,
                dueAt = c.dueAt,
                lastReviewAt = c.lastReviewAt,
                firstLearnAt = prev.firstLearnAt.takeIf { it > 0 } ?: now,
            )
        )
        if (countStat) db.addReviewed(Dates.today())
    }
}
