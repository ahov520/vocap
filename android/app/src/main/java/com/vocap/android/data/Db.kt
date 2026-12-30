package com.vocap.android.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray

/**
 * 轻量本地库：SQLiteOpenHelper + 原生 SQL，覆盖词条、FSRS 进度和每日统计。
 * 不依赖 Room/KSP，安装包更小、构建更简单。
 */
class Db(context: Context) : SQLiteOpenHelper(context.applicationContext, "vocap.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS words(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                book_id TEXT NOT NULL,
                word TEXT NOT NULL,
                us TEXT NOT NULL DEFAULT '',
                uk TEXT NOT NULL DEFAULT '',
                trans TEXT NOT NULL DEFAULT '[]',
                en_def TEXT NOT NULL DEFAULT '',
                examples TEXT NOT NULL DEFAULT '[]',
                ord INTEGER NOT NULL DEFAULT 0
            )"""
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_words_book ON words(book_id, ord)")
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS progress(
                word_id INTEGER PRIMARY KEY,
                state INTEGER NOT NULL DEFAULT 0,
                stability REAL NOT NULL DEFAULT 0,
                difficulty REAL NOT NULL DEFAULT 0,
                reps INTEGER NOT NULL DEFAULT 0,
                lapses INTEGER NOT NULL DEFAULT 0,
                due_at INTEGER NOT NULL DEFAULT 0,
                last_review_at INTEGER NOT NULL DEFAULT 0,
                first_learn_at INTEGER NOT NULL DEFAULT 0
            )"""
        )
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS daily_stats(
                date TEXT PRIMARY KEY,
                learned INTEGER NOT NULL DEFAULT 0,
                reviewed INTEGER NOT NULL DEFAULT 0,
                duration_sec INTEGER NOT NULL DEFAULT 0,
                checked_in INTEGER NOT NULL DEFAULT 0
            )"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // v1：暂无升级逻辑
    }

    // ---------------------------------------------------------------- words

    fun countWords(bookId: String): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM words WHERE book_id=?", arrayOf(bookId)).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun insertBookWords(bookId: String, words: List<Word>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("progress", "word_id IN (SELECT id FROM words WHERE book_id=?)", arrayOf(bookId))
            db.delete("words", "book_id=?", arrayOf(bookId))
            val stmt = db.compileStatement(
                "INSERT INTO words(book_id, word, us, uk, trans, en_def, examples, ord) VALUES(?,?,?,?,?,?,?,?)"
            )
            words.forEachIndexed { index, w ->
                stmt.clearBindings()
                stmt.bindString(1, bookId)
                stmt.bindString(2, w.text)
                stmt.bindString(3, w.us)
                stmt.bindString(4, w.uk)
                stmt.bindString(5, JSONArray().apply { w.trans.forEach { put(it) } }.toString())
                stmt.bindString(6, w.enDef)
                stmt.bindString(
                    7,
                    JSONArray().apply {
                        w.examples.forEach { ex ->
                            put(org.json.JSONObject().apply {
                                put("en", ex.en)
                                if (ex.zh.isNotBlank()) put("zh", ex.zh)
                            })
                        }
                    }.toString()
                )
                stmt.bindLong(8, index.toLong())
                stmt.executeInsert()
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private val wordCols = "w.id, w.book_id, w.word, w.us, w.uk, w.trans, w.en_def, w.examples"

    private fun readWord(c: Cursor): Word {
        return Word(
            id = c.getLong(0),
            bookId = c.getString(1),
            text = c.getString(2),
            us = c.getString(3),
            uk = c.getString(4),
            trans = parseTrans(c.getString(5)),
            enDef = c.getString(6),
            examples = parseExamples(c.getString(7)),
        )
    }

    private fun parseTrans(json: String): List<String> {
        val out = ArrayList<String>()
        try {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) out.add(arr.optString(i))
        } catch (_: Exception) {
        }
        return out
    }

    private fun parseExamples(json: String): List<Example> {
        val out = ArrayList<Example>()
        try {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val en = o.optString("en")
                if (en.isNotBlank()) out.add(Example(en, o.optString("zh")))
            }
        } catch (_: Exception) {
        }
        return out
    }

    /** 还没学过的新词（按词书顺序）。 */
    fun newWords(bookId: String, limit: Int): List<Word> {
        val sql = "SELECT $wordCols FROM words w LEFT JOIN progress p ON p.word_id = w.id " +
            "WHERE w.book_id = ? AND p.word_id IS NULL ORDER BY w.ord LIMIT ?"
        val out = ArrayList<Word>()
        readableDatabase.rawQuery(sql, arrayOf(bookId, limit.toString())).use { c ->
            while (c.moveToNext()) out.add(readWord(c))
        }
        return out
    }

    /** 今天到期的复习词。 */
    fun dueWords(bookId: String, endOfToday: Long, limit: Int): List<Word> {
        val sql = "SELECT $wordCols FROM words w JOIN progress p ON p.word_id = w.id " +
            "WHERE w.book_id = ? AND (p.state IN (1,3) OR (p.state = 2 AND p.due_at > 0 AND p.due_at <= ?)) " +
            "ORDER BY p.due_at ASC LIMIT ?"
        val out = ArrayList<Word>()
        readableDatabase.rawQuery(sql, arrayOf(bookId, endOfToday.toString(), limit.toString())).use { c ->
            while (c.moveToNext()) out.add(readWord(c))
        }
        return out
    }

    fun firstWords(bookId: String, limit: Int): List<Word> {
        val sql = "SELECT $wordCols FROM words w WHERE w.book_id = ? ORDER BY w.ord LIMIT ?"
        val out = ArrayList<Word>()
        readableDatabase.rawQuery(sql, arrayOf(bookId, limit.toString())).use { c ->
            while (c.moveToNext()) out.add(readWord(c))
        }
        return out
    }

    fun wordById(id: Long): Word? {
        val sql = "SELECT $wordCols FROM words w WHERE w.id = ?"
        readableDatabase.rawQuery(sql, arrayOf(id.toString())).use { c ->
            if (c.moveToNext()) return readWord(c)
        }
        return null
    }

    /** 今日学过/复习过的词（随身听队列用）。 */
    fun wordsStudiedOn(bookId: String, date: String): List<Word> {
        val sql = "SELECT $wordCols FROM words w JOIN progress p ON p.word_id = w.id " +
            "WHERE w.book_id = ? AND (" +
            "date(p.first_learn_at/1000,'unixepoch','localtime') = ? OR " +
            "date(p.last_review_at/1000,'unixepoch','localtime') = ?) " +
            "ORDER BY MAX(p.first_learn_at, p.last_review_at) DESC LIMIT 30"
        val out = ArrayList<Word>()
        readableDatabase.rawQuery(sql, arrayOf(bookId, date, date)).use { c ->
            while (c.moveToNext()) out.add(readWord(c))
        }
        return out
    }

    /**
     * 从当前词书随机取若干条释义，用于生成 4 选 1 的干扰项。
     * @return 至多 count 条与 exclude 不同的释义
     */
    fun randomTrans(bookId: String, exclude: String, count: Int): List<String> {
        val out = ArrayList<String>()
        val sql = "SELECT trans FROM words WHERE book_id = ? ORDER BY RANDOM() LIMIT 80"
        readableDatabase.rawQuery(sql, arrayOf(bookId)).use { c ->
            while (c.moveToNext() && out.size < count) {
                val t = parseTrans(c.getString(0)).take(2).joinToString(" ")
                if (t.isNotBlank() && t != exclude && !out.contains(t)) out.add(t)
            }
        }
        return out
    }

    // ------------------------------------------------------------- progress

    fun getProgress(wordId: Long): WordProgress? {
        readableDatabase.rawQuery(
            "SELECT word_id,state,stability,difficulty,reps,lapses,due_at,last_review_at,first_learn_at " +
                "FROM progress WHERE word_id=?", arrayOf(wordId.toString())
        ).use { c ->
            if (c.moveToNext()) {
                return WordProgress(
                    wordId = c.getLong(0),
                    state = c.getInt(1),
                    stability = c.getDouble(2),
                    difficulty = c.getDouble(3),
                    reps = c.getInt(4),
                    lapses = c.getInt(5),
                    dueAt = c.getLong(6),
                    lastReviewAt = c.getLong(7),
                    firstLearnAt = c.getLong(8),
                )
            }
        }
        return null
    }

    fun saveProgress(p: WordProgress) {
        val cv = ContentValues().apply {
            put("word_id", p.wordId)
            put("state", p.state)
            put("stability", p.stability)
            put("difficulty", p.difficulty)
            put("reps", p.reps)
            put("lapses", p.lapses)
            put("due_at", p.dueAt)
            put("last_review_at", p.lastReviewAt)
            put("first_learn_at", p.firstLearnAt)
        }
        writableDatabase.insertWithOnConflict("progress", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    /** 某本书的进度汇总。 */
    fun bookProgress(bookId: String, endOfToday: Long): BookProgress {
        val sql = """SELECT COUNT(*),
            COALESCE(SUM(CASE WHEN p.word_id IS NOT NULL THEN 1 ELSE 0 END), 0),
            COALESCE(SUM(CASE WHEN (p.state IN (1,3)) OR (p.state = 2 AND p.due_at > 0 AND p.due_at <= ?) THEN 1 ELSE 0 END), 0),
            COALESCE(SUM(CASE WHEN p.state = 2 AND p.stability >= 60 THEN 1 ELSE 0 END), 0)
            FROM words w LEFT JOIN progress p ON p.word_id = w.id WHERE w.book_id = ?"""
        readableDatabase.rawQuery(sql, arrayOf(endOfToday.toString(), bookId)).use { c ->
            if (c.moveToNext()) {
                return BookProgress(c.getInt(1), c.getInt(0), c.getInt(2), c.getInt(3))
            }
        }
        return BookProgress(0, 0, 0, 0)
    }

    // ----------------------------------------------------------- daily stats

    fun dailyStat(date: String): DailyStat {
        readableDatabase.rawQuery(
            "SELECT learned, reviewed, duration_sec, checked_in FROM daily_stats WHERE date=?",
            arrayOf(date)
        ).use { c ->
            if (c.moveToNext()) {
                return DailyStat(date, c.getInt(0), c.getInt(1), c.getInt(2), c.getInt(3) == 1)
            }
        }
        return DailyStat(date, 0, 0, 0, false)
    }

    /** 某天之后的全部统计（含该天）。 */
    fun statsSince(date: String): Map<String, DailyStat> {
        val out = HashMap<String, DailyStat>()
        readableDatabase.rawQuery(
            "SELECT date, learned, reviewed, duration_sec, checked_in FROM daily_stats WHERE date >= ?",
            arrayOf(date)
        ).use { c ->
            while (c.moveToNext()) {
                out[c.getString(0)] = DailyStat(
                    c.getString(0), c.getInt(1), c.getInt(2), c.getInt(3), c.getInt(4) == 1
                )
            }
        }
        return out
    }

    fun totalStats(): StatsSummary {
        readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(learned),0), COALESCE(SUM(reviewed),0), " +
                "COALESCE(SUM(duration_sec),0), COALESCE(SUM(checked_in),0) FROM daily_stats",
            null
        ).use { c ->
            if (c.moveToNext()) {
                return StatsSummary(
                    totalLearned = c.getInt(0),
                    totalReviewed = c.getInt(1),
                    totalDurationSec = c.getInt(2),
                    checkInDays = c.getInt(3),
                )
            }
        }
        return StatsSummary()
    }

    private fun ensureStatRow(date: String) {
        writableDatabase.execSQL("INSERT OR IGNORE INTO daily_stats(date) VALUES(?)", arrayOf(date))
    }

    fun addLearned(date: String, delta: Int = 1) {
        ensureStatRow(date)
        writableDatabase.execSQL("UPDATE daily_stats SET learned = learned + ? WHERE date = ?", arrayOf<Any>(delta, date))
    }

    fun addReviewed(date: String, delta: Int = 1) {
        ensureStatRow(date)
        writableDatabase.execSQL("UPDATE daily_stats SET reviewed = reviewed + ? WHERE date = ?", arrayOf<Any>(delta, date))
    }

    fun addDuration(date: String, seconds: Int) {
        if (seconds <= 0) return
        ensureStatRow(date)
        writableDatabase.execSQL("UPDATE daily_stats SET duration_sec = duration_sec + ? WHERE date = ?", arrayOf<Any>(seconds, date))
    }

    fun setCheckedIn(date: String) {
        ensureStatRow(date)
        writableDatabase.execSQL("UPDATE daily_stats SET checked_in = 1 WHERE date = ?", arrayOf(date))
    }

    fun checkedInDates(): Set<String> {
        val out = HashSet<String>()
        readableDatabase.rawQuery("SELECT date FROM daily_stats WHERE checked_in = 1", null).use { c ->
            while (c.moveToNext()) out.add(c.getString(0))
        }
        return out
    }
}
