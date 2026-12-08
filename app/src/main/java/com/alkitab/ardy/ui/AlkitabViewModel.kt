package com.alkitab.ardy.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alkitab.ardy.AlkitabApp
import com.alkitab.ardy.data.BookMeta
import com.alkitab.ardy.data.HistoryEntity
import com.alkitab.ardy.data.MarkedVerseEntity
import com.alkitab.ardy.data.TranslationPackEntity
import com.alkitab.ardy.data.VerseEntity
import com.alkitab.ardy.reminder.ReminderReceiver
import com.alkitab.ardy.reminder.ReminderScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AlkitabTab {
    READER,
    BOOKMARKS,
    LANGUAGES,
    SETTINGS
}

data class CustomThemeState(
    val bgColorHex: Long,
    val textColorHex: Long,
    val highlightColorHex: Long
)

data class ParsedSearchTarget(
    val bookId: Int,
    val bookName: String,
    val chapter: Int,
    val verse: Int
)

data class LastReadMarker(
    val bookId: Int,
    val bookName: String,
    val chapter: Int,
    val verse: Int,
    val translation: String
)

class AlkitabViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AlkitabApp
    private val prefs = app.prefs
    private val repository = app.repository

    private val _books = MutableStateFlow<List<BookMeta>>(emptyList())
    val books: StateFlow<List<BookMeta>> = _books.asStateFlow()

    // Langsung memulihkan tab terakhir yang dibuka pengguna
    private val _activeTab = MutableStateFlow(
        runCatching { AlkitabTab.valueOf(prefs.lastTabRoute) }.getOrDefault(AlkitabTab.READER)
    )
    val activeTab: StateFlow<AlkitabTab> = _activeTab.asStateFlow()

    private val _translation = MutableStateFlow(prefs.lastTranslation)
    val translation: StateFlow<String> = _translation.asStateFlow()

    private val _bookId = MutableStateFlow(prefs.lastBookId)
    val bookId: StateFlow<Int> = _bookId.asStateFlow()

    private val _chapter = MutableStateFlow(prefs.lastChapter)
    val chapter: StateFlow<Int> = _chapter.asStateFlow()

    private val _targetScrollVerse = MutableStateFlow<Pair<Int, Int>?>(
        prefs.lastChapter to prefs.lastVerse
    )
    val targetScrollVerse: StateFlow<Pair<Int, Int>?> = _targetScrollVerse.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _lastReadMarker = MutableStateFlow(
        LastReadMarker(
            bookId = prefs.lastMarkedBookId,
            bookName = "Kitab ${prefs.lastMarkedBookId}",
            chapter = prefs.lastMarkedChapter,
            verse = prefs.lastMarkedVerse,
            translation = prefs.lastMarkedTranslation
        )
    )
    val lastReadMarker: StateFlow<LastReadMarker> = _lastReadMarker.asStateFlow()

    private val _fontSizeSp = MutableStateFlow(prefs.fontSizeSp)
    val fontSizeSp: StateFlow<Float> = _fontSizeSp.asStateFlow()

    private val _themeState = MutableStateFlow(
        CustomThemeState(
            bgColorHex = prefs.bgColorHex,
            textColorHex = prefs.textColorHex,
            highlightColorHex = prefs.highlightColorHex
        )
    )
    val themeState: StateFlow<CustomThemeState> = _themeState.asStateFlow()

    private val _showTutorial = MutableStateFlow(!prefs.tutorialCompleted)
    val showTutorial: StateFlow<Boolean> = _showTutorial.asStateFlow()

    private val _reminderEnabled = MutableStateFlow(prefs.reminderEnabled)
    val reminderEnabled: StateFlow<Boolean> = _reminderEnabled.asStateFlow()

    private val _reminderHour = MutableStateFlow(prefs.reminderHour)
    val reminderHour: StateFlow<Int> = _reminderHour.asStateFlow()

    private val _reminderMinute = MutableStateFlow(prefs.reminderMinute)
    val reminderMinute: StateFlow<Int> = _reminderMinute.asStateFlow()

    private val _reminderMessage = MutableStateFlow(prefs.reminderMessage)
    val reminderMessage: StateFlow<String> = _reminderMessage.asStateFlow()

    private val _isSeedingDb = MutableStateFlow(true)
    val isSeedingDb: StateFlow<Boolean> = _isSeedingDb.asStateFlow()

    private val _downloadingCode = MutableStateFlow<String?>(null)
    val downloadingCode: StateFlow<String?> = _downloadingCode.asStateFlow()

    private val _downloadFeedback = MutableStateFlow<String?>(null)
    val downloadFeedback: StateFlow<String?> = _downloadFeedback.asStateFlow()

    init {
        viewModelScope.launch {
            _isSeedingDb.value = true
            try {
                val loaded = repository.ensureSeeded()
                _books.value = loaded
                _lastReadMarker.value = _lastReadMarker.value.copy(
                    bookName = currentBookName(prefs.lastMarkedBookId, prefs.lastMarkedTranslation)
                )
            } finally {
                _isSeedingDb.value = false
            }
        }
    }

    // Memuat SELURUH pasal & ayat dalam 1 kitab penuh agar bisa scroll sampai habis
    @OptIn(ExperimentalCoroutinesApi::class)
    val bookVerses: StateFlow<List<VerseEntity>> = combine(_translation, _bookId) { tr, b ->
        tr to b
    }.flatMapLatest { (tr, b) ->
        repository.observeBookVerses(tr, b)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val searchResults: StateFlow<List<VerseEntity>> = combine(_translation, _searchQuery) { tr, q ->
        tr to q.trim()
    }.flatMapLatest { (tr, q) ->
        if (q.length < 2 || parseSearchQuery(q) != null) {
            flowOf(emptyList())
        } else {
            repository.searchVerses(tr, q)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val availableChapters: StateFlow<List<Int>> = combine(_translation, _bookId) { tr, b ->
        tr to b
    }.flatMapLatest { (tr, b) ->
        repository.observeAvailableChapters(tr, b)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val markedVerses: StateFlow<List<MarkedVerseEntity>> = repository.markedVerses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val readingHistory: StateFlow<List<HistoryEntity>> = repository.readingHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val translationPacks: StateFlow<List<TranslationPackEntity>> = repository.translationPacks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectTab(tab: AlkitabTab) {
        _activeTab.value = tab
        prefs.lastTabRoute = tab.name
    }

    fun selectTranslation(code: String) {
        _translation.value = code
        prefs.lastTranslation = code
        _targetScrollVerse.value = _chapter.value to prefs.lastVerse
        recordCurrentToHistory()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun parseSearchQuery(raw: String): ParsedSearchTarget? {
        val cleaned = raw.trim().lowercase().replace(Regex("\\s+"), " ")
        if (cleaned.isEmpty()) return null

        val match = Regex("^(.+?)\\s+(\\d+)(?:[:.\\s]+(\\d+))?$").find(cleaned)
        val bookPart = (match?.groupValues?.getOrNull(1) ?: cleaned).trim()
        val ch = match?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 1
        val vs = match?.groupValues?.getOrNull(3)?.toIntOrNull() ?: 1

        val book = _books.value.find { b ->
            b.nameId.lowercase().startsWith(bookPart) ||
                b.nameBatak.lowercase().startsWith(bookPart) ||
                b.aliases.any { alias -> alias == bookPart || alias.startsWith(bookPart) }
        } ?: return null

        return ParsedSearchTarget(
            bookId = book.id,
            bookName = if (_translation.value == "BTO") book.nameBatak else book.nameId,
            chapter = ch.coerceIn(1, book.chapters),
            verse = vs.coerceAtLeast(1)
        )
    }

    fun executeSearchJump(): Boolean {
        val target = parseSearchQuery(_searchQuery.value) ?: return false
        openPassage(target.bookId, target.chapter, _translation.value, target.verse)
        _searchQuery.value = ""
        return true
    }

    fun openPassage(
        newBookId: Int,
        newChapter: Int,
        newTranslation: String = _translation.value,
        targetVerse: Int = 1
    ) {
        _bookId.value = newBookId
        _chapter.value = newChapter
        _translation.value = newTranslation
        _targetScrollVerse.value = newChapter to targetVerse
        prefs.lastBookId = newBookId
        prefs.lastChapter = newChapter
        prefs.lastVerse = targetVerse
        prefs.lastTranslation = newTranslation
        selectTab(AlkitabTab.READER)
        recordCurrentToHistory()
    }

    fun consumeScrollTarget() {
        _targetScrollVerse.value = null
    }

    fun jumpToLastReadMarker() {
        val m = _lastReadMarker.value
        openPassage(m.bookId, m.chapter, m.translation, m.verse)
    }

    private fun recordCurrentToHistory() {
        val bookName = currentBookName()
        viewModelScope.launch {
            repository.recordHistory(_bookId.value, bookName, _chapter.value, _translation.value)
        }
    }

    fun currentBookName(bId: Int = _bookId.value, tr: String = _translation.value): String {
        val meta = _books.value.find { it.id == bId } ?: return "Kitab $bId"
        return if (tr == "BTO") "${meta.nameBatak} (${meta.nameId})" else meta.nameId
    }

    fun scaleFontSize(zoomFactor: Float) {
        val updated = (_fontSizeSp.value * zoomFactor).coerceIn(12f, 38f)
        _fontSizeSp.value = updated
        prefs.fontSizeSp = updated
    }

    fun setFontSizeDirect(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(12f, 38f)
        _fontSizeSp.value = clamped
        prefs.fontSizeSp = clamped
    }

    fun updateThemeColors(bgHex: Long? = null, textHex: Long? = null, highlightHex: Long? = null) {
        val current = _themeState.value
        val next = CustomThemeState(
            bgColorHex = bgHex ?: current.bgColorHex,
            textColorHex = textHex ?: current.textColorHex,
            highlightColorHex = highlightHex ?: current.highlightColorHex
        )
        _themeState.value = next
        prefs.bgColorHex = next.bgColorHex
        prefs.textColorHex = next.textColorHex
        prefs.highlightColorHex = next.highlightColorHex
    }

    // 1-klik langsung menandai, mewarnai, & simpan sebagai posisi terakhir dibaca
    fun quickMarkVerse(verse: VerseEntity, colorHex: Long = _themeState.value.highlightColorHex, alreadyMarked: Boolean = false) {
        val bookName = currentBookName(verse.bookId, verse.translation)
        prefs.lastMarkedBookId = verse.bookId
        prefs.lastMarkedChapter = verse.chapter
        prefs.lastMarkedVerse = verse.verse
        prefs.lastMarkedTranslation = verse.translation
        _lastReadMarker.value = LastReadMarker(
            bookId = verse.bookId,
            bookName = bookName,
            chapter = verse.chapter,
            verse = verse.verse,
            translation = verse.translation
        )
        viewModelScope.launch {
            repository.toggleMarkVerse(
                verse = verse,
                bookName = bookName,
                alreadyMarked = alreadyMarked,
                note = "",
                colorHex = if (alreadyMarked) 0L else colorHex
            )
        }
    }

    fun toggleUnderlineVerse(
        verse: VerseEntity,
        alreadyMarked: Boolean,
        note: String = "",
        colorHex: Long = _themeState.value.highlightColorHex
    ) {
        val bookName = currentBookName(verse.bookId, verse.translation)
        if (!alreadyMarked || note.isNotEmpty()) {
            prefs.lastMarkedBookId = verse.bookId
            prefs.lastMarkedChapter = verse.chapter
            prefs.lastMarkedVerse = verse.verse
            prefs.lastMarkedTranslation = verse.translation
            _lastReadMarker.value = LastReadMarker(
                bookId = verse.bookId,
                bookName = bookName,
                chapter = verse.chapter,
                verse = verse.verse,
                translation = verse.translation
            )
        }
        viewModelScope.launch {
            repository.toggleMarkVerse(verse, bookName, alreadyMarked, note, colorHex)
        }
    }

    fun removeMarkedVerse(verseKey: String) {
        viewModelScope.launch {
            repository.removeMarkedVerse(verseKey)
        }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    fun completeTutorial() {
        _showTutorial.value = false
        prefs.tutorialCompleted = true
    }

    fun replayTutorial() {
        selectTab(AlkitabTab.READER)
        _showTutorial.value = true
    }

    fun updateReminder(enabled: Boolean, hour: Int, minute: Int, message: String) {
        _reminderEnabled.value = enabled
        _reminderHour.value = hour
        _reminderMinute.value = minute
        _reminderMessage.value = message

        prefs.reminderEnabled = enabled
        prefs.reminderHour = hour
        prefs.reminderMinute = minute
        prefs.reminderMessage = message

        if (enabled) {
            ReminderScheduler.scheduleDaily(app, hour, minute)
        } else {
            ReminderScheduler.cancel(app)
        }
    }

    fun testReminderNow() {
        ReminderReceiver.showReminderNotification(app, _reminderMessage.value)
    }

    fun downloadLanguage(pack: TranslationPackEntity) {
        if (_downloadingCode.value != null) return
        _downloadingCode.value = pack.code
        _downloadFeedback.value = null
        viewModelScope.launch {
            val result = repository.downloadLanguagePack(pack)
            _downloadingCode.value = null
            _downloadFeedback.value = result.fold(
                onSuccess = { count -> "${pack.name} berhasil diunduh ($count ayat siap offline)." },
                onFailure = { err -> "Gagal mengunduh ${pack.code}: ${err.message}" }
            )
        }
    }

    fun importLocalJson(uri: Uri, code: String, name: String) {
        viewModelScope.launch {
            val result = repository.importLocalJsonPack(uri, code, name)
            _downloadFeedback.value = result.fold(
                onSuccess = { count -> "Impor $name ($code) berhasil: $count ayat tersimpan offline." },
                onFailure = { err -> "Gagal impor file: ${err.message}" }
            )
        }
    }
}
