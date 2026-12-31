package com.vocap.android.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vocap.android.data.BookMeta
import com.vocap.android.data.BookProgress
import com.vocap.android.data.CalendarDay
import com.vocap.android.data.HomeSummary
import com.vocap.android.data.OptionItem
import com.vocap.android.data.Repository
import com.vocap.android.data.StatsSummary
import com.vocap.android.data.StudyItem
import com.vocap.android.data.StudySession
import com.vocap.android.data.Word
import com.vocap.android.util.TtsController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppUiState(
    val loading: Boolean = true,
    val catalog: List<BookMeta> = emptyList(),
    val currentBookId: String = "cet4",
    val bookProgress: Map<String, BookProgress> = emptyMap(),
    val home: HomeSummary? = null,
    val stats: StatsSummary = StatsSummary(),
    val calendar: List<CalendarDay> = emptyList(),
    val dailyTarget: Int = 20,
    val accent: String = "us",
    val autoSpeak: Boolean = true,
    val spellEnabled: Boolean = true,
    val showConfusion: Boolean = true,
    val listenChoice: Boolean = false,
    val scene: String = "bluebell",
)

private data class DataBundle(
    val home: HomeSummary,
    val stats: StatsSummary,
    val calendar: List<CalendarDay>,
    val bookProgress: Map<String, BookProgress>,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repository(app)
    val tts = TtsController(app)

    private val _ui = MutableStateFlow(AppUiState())
    val ui: StateFlow<AppUiState> = _ui.asStateFlow()

    init {
        tts.init()
        refreshAll()
    }

    fun refreshAll() {
        viewModelScope.launch {
            val data = withContext(Dispatchers.IO) {
                val bookId = repo.prefs.currentBook
                repo.ensureBookLoaded(bookId)
                DataBundle(
                    home = repo.buildHome(),
                    stats = repo.buildStats(),
                    calendar = repo.buildCalendar(),
                    bookProgress = repo.bookProgressMap(),
                )
            }
            _ui.value = _ui.value.copy(
                loading = false,
                catalog = repo.catalog,
                currentBookId = repo.prefs.currentBook,
                home = data.home,
                stats = data.stats,
                calendar = data.calendar,
                bookProgress = data.bookProgress,
                dailyTarget = repo.prefs.dailyTarget,
                accent = repo.prefs.accent,
                autoSpeak = repo.prefs.autoSpeak,
                spellEnabled = repo.prefs.spellEnabled,
                showConfusion = repo.prefs.showConfusion,
                listenChoice = repo.prefs.listenChoice,
                scene = repo.prefs.scene,
            )
        }
    }

    fun switchBook(id: String) {
        if (id == _ui.value.currentBookId) return
        viewModelScope.launch {
            _ui.value = _ui.value.copy(loading = true)
            withContext(Dispatchers.IO) {
                repo.prefs.currentBook = id
                repo.ensureBookLoaded(id)
            }
            refreshAll()
        }
    }

    fun checkIn() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.checkIn() }
            refreshAll()
        }
    }

    fun setDailyTarget(n: Int) {
        repo.prefs.dailyTarget = n
        _ui.value = _ui.value.copy(dailyTarget = n)
        refreshAll()
    }

    fun setAccent(accent: String) {
        repo.prefs.accent = accent
        _ui.value = _ui.value.copy(accent = accent)
    }

    fun setAutoSpeak(enabled: Boolean) {
        repo.prefs.autoSpeak = enabled
        _ui.value = _ui.value.copy(autoSpeak = enabled)
    }

    fun setSpellEnabled(enabled: Boolean) {
        repo.prefs.spellEnabled = enabled
        _ui.value = _ui.value.copy(spellEnabled = enabled)
    }

    fun setShowConfusion(enabled: Boolean) {
        repo.prefs.showConfusion = enabled
        _ui.value = _ui.value.copy(showConfusion = enabled)
    }

    fun setListenChoice(enabled: Boolean) {
        repo.prefs.listenChoice = enabled
        _ui.value = _ui.value.copy(listenChoice = enabled)
    }

    fun setScene(scene: String) {
        repo.prefs.scene = scene
        _ui.value = _ui.value.copy(scene = scene)
    }

    fun addDuration(seconds: Int) {
        viewModelScope.launch(Dispatchers.IO) { repo.addDuration(seconds) }
    }

    /** 在 IO 线程构建学习/复习会话。 */
    suspend fun buildSession(mode: String): StudySession? = withContext(Dispatchers.IO) {
        if (mode == "review") repo.buildReviewSession() else repo.buildLearnSession()
    }

    suspend fun buildOptions(word: Word, items: List<StudyItem>): List<String> =
        withContext(Dispatchers.IO) { repo.buildOptions(word, items) }

    suspend fun buildOptionItems(word: Word, items: List<StudyItem>): List<OptionItem> =
        withContext(Dispatchers.IO) { repo.buildOptionItems(word, items) }

    suspend fun finishLearnWord(wordId: Long, hadError: Boolean) = withContext(Dispatchers.IO) {
        repo.finishLearnWord(wordId, hadError)
    }

    suspend fun gradeReview(wordId: Long, rating: Int, countStat: Boolean) = withContext(Dispatchers.IO) {
        repo.gradeReview(wordId, rating, countStat)
    }

    fun speakWord(word: Word) {
        val accent = _ui.value.accent
        val phonetic = if (accent == "uk") word.uk.ifBlank { word.us } else word.us.ifBlank { word.uk }
        val text = if (phonetic.isBlank()) word.text else word.text
        tts.speak(text, false, 1.0f, accent == "uk")
    }

    fun speak(text: String, chinese: Boolean = false, rate: Float = 1.0f) {
        tts.speak(text, chinese, rate, false)
    }

    override fun onCleared() {
        tts.shutdown()
        super.onCleared()
    }
}
