package com.alkitab.ardy.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alkitab.ardy.data.BookMeta
import com.alkitab.ardy.data.HistoryEntity
import com.alkitab.ardy.data.MarkedVerseEntity
import com.alkitab.ardy.data.VerseEntity
import com.alkitab.ardy.ui.AlkitabTab
import com.alkitab.ardy.ui.AlkitabViewModel
import com.alkitab.ardy.ui.CustomThemeState
import com.alkitab.ardy.ui.components.AlkitabLogo
import com.alkitab.ardy.ui.components.TutorialOverlay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private sealed class ReaderRow {
    data class ChapterBanner(val chapter: Int) : ReaderRow()
    data class VerseItem(val verse: VerseEntity) : ReaderRow()
}

private val QUICK_HIGHLIGHT_COLORS = listOf(
    0xFFF59E0BL, // Kuning Emas
    0xFF10B981L, // Hijau Daun
    0xFF0284C7L, // Biru Langit
    0xFFE11D48L  // Merah Muda
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlkitabMainScreen(viewModel: AlkitabViewModel) {
    val clipboard = LocalClipboardManager.current

    val activeTab by viewModel.activeTab.collectAsState()
    val translation by viewModel.translation.collectAsState()
    val bookId by viewModel.bookId.collectAsState()
    val chapter by viewModel.chapter.collectAsState()
    val books by viewModel.books.collectAsState()
    val bookVerses by viewModel.bookVerses.collectAsState()
    val availableChapters by viewModel.availableChapters.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val targetScrollVerse by viewModel.targetScrollVerse.collectAsState()
    val lastReadMarker by viewModel.lastReadMarker.collectAsState()
    val markedVerses by viewModel.markedVerses.collectAsState()
    val readingHistory by viewModel.readingHistory.collectAsState()
    val translationPacks by viewModel.translationPacks.collectAsState()
    val fontSizeSp by viewModel.fontSizeSp.collectAsState()
    val themeState by viewModel.themeState.collectAsState()
    val showTutorial by viewModel.showTutorial.collectAsState()
    val isSeedingDb by viewModel.isSeedingDb.collectAsState()

    val bgColor = Color(themeState.bgColorHex)
    val textColor = Color(themeState.textColorHex)
    val highlightColor = Color(themeState.highlightColorHex)
    val subtleSurface = if (isColorDark(bgColor)) Color(0xFF1D1A17) else Color(0xFFF1EAE0)
    val borderStroke = textColor.copy(alpha = 0.14f)
    val mutedText = textColor.copy(alpha = 0.65f)

    var showBookPicker by remember { mutableStateOf(false) }
    var selectedVerse by remember { mutableStateOf<VerseEntity?>(null) }
    var noteInput by remember { mutableStateOf("") }
    var isPinching by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val markedMap = remember(markedVerses) { markedVerses.associateBy { it.verseKey } }
    val downloadedPacks = remember(translationPacks) { translationPacks.filter { it.isDownloaded } }
    val parsedTarget = remember(searchQuery, books, translation) { viewModel.parseSearchQuery(searchQuery) }

    // Bangun daftar 1 kitab penuh berkelanjutan dari awal sampai kitab habis
    val readerRows = remember(bookVerses) {
        buildList<ReaderRow> {
            var currentChapter = -1
            bookVerses.forEach { v ->
                if (v.chapter != currentChapter) {
                    currentChapter = v.chapter
                    add(ReaderRow.ChapterBanner(v.chapter))
                }
                add(ReaderRow.VerseItem(v))
            }
        }
    }

    LaunchedEffect(readerRows, targetScrollVerse) {
        val target = targetScrollVerse ?: return@LaunchedEffect
        if (readerRows.isEmpty()) return@LaunchedEffect
        val exactIndex = readerRows.indexOfFirst { row ->
            row is ReaderRow.VerseItem && row.verse.chapter == target.first && row.verse.verse >= target.second
        }
        val chapterIndex = readerRows.indexOfFirst { row ->
            row is ReaderRow.ChapterBanner && row.chapter == target.first
        }
        val finalIndex = when {
            exactIndex >= 0 -> exactIndex
            chapterIndex >= 0 -> chapterIndex
            else -> 0
        }
        listState.scrollToItem(finalIndex)
        viewModel.consumeScrollTarget()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = bgColor,
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(bgColor)
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AlkitabLogo(size = 32.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                onClick = { showBookPicker = true },
                                color = subtleSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, borderStroke)
                            ) {
                                Text(
                                    text = "${viewModel.currentBookName(bookId, translation)} ▾",
                                    color = textColor,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }

                        if (activeTab == AlkitabTab.READER) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val codes = if (downloadedPacks.isNotEmpty()) {
                                    downloadedPacks.map { it.code }
                                } else {
                                    listOf("TB", "TL", "BTO")
                                }
                                codes.take(3).forEach { code ->
                                    val active = code == translation
                                    Surface(
                                        onClick = { viewModel.selectTranslation(code) },
                                        color = if (active) highlightColor else subtleSurface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (active) highlightColor else borderStroke)
                                    ) {
                                        Text(
                                            text = code,
                                            color = if (active) contrastOn(highlightColor) else textColor,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (activeTab == AlkitabTab.READER) {
                        // Search bar langsung ketik (mis. Yoh 5:5, Maz 23, atau kata kunci)
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.updateSearchQuery(it) },
                            placeholder = {
                                Text(
                                    text = "Ketik cari: Yoh 5:5, Maz 23, atau kata...",
                                    color = mutedText,
                                    fontSize = 13.sp
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { viewModel.executeSearchJump() }),
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    TextButton(onClick = { viewModel.updateSearchQuery("") }) {
                                        Text("Hapus", color = highlightColor, fontSize = 11.5.sp)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 8.dp)
                        )

                        // Banner 1-klik Lompat ke Terakhir Dibaca
                        Surface(
                            onClick = { viewModel.jumpToLastReadMarker() },
                            color = highlightColor.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Terakhir ditandai: ${lastReadMarker.bookName} ${lastReadMarker.chapter}:${lastReadMarker.verse}",
                                    color = highlightColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Lompat →",
                                    color = highlightColor,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = borderStroke, thickness = 1.dp)
                }
            },
            bottomBar = {
                Surface(
                    color = subtleSurface,
                    border = BorderStroke(1.dp, borderStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        BottomNavItem("Baca", activeTab == AlkitabTab.READER, textColor, highlightColor) {
                            viewModel.selectTab(AlkitabTab.READER)
                        }
                        BottomNavItem("Ditandai (${markedVerses.size})", activeTab == AlkitabTab.BOOKMARKS, textColor, highlightColor) {
                            viewModel.selectTab(AlkitabTab.BOOKMARKS)
                        }
                        BottomNavItem("Bahasa", activeTab == AlkitabTab.LANGUAGES, textColor, highlightColor) {
                            viewModel.selectTab(AlkitabTab.LANGUAGES)
                        }
                        BottomNavItem("Setelan", activeTab == AlkitabTab.SETTINGS, textColor, highlightColor) {
                            viewModel.selectTab(AlkitabTab.SETTINGS)
                        }
                    }
                }
            }
        ) { innerPadding ->
            when (activeTab) {
                AlkitabTab.READER -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    do {
                                        val event = awaitPointerEvent()
                                        val pressedCount = event.changes.count { it.pressed }
                                        if (pressedCount >= 2) {
                                            isPinching = true
                                            val zoom = event.calculateZoom()
                                            if (abs(zoom - 1f) > 0.01f) {
                                                viewModel.scaleFontSize(zoom)
                                            }
                                            event.changes.forEach { it.consume() }
                                        } else {
                                            isPinching = false
                                        }
                                    } while (event.changes.any { it.pressed })
                                    isPinching = false
                                }
                            }
                    ) {
                        // Hasil ketik pencarian langsung di atas layar baca
                        if (searchQuery.trim().isNotEmpty()) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(bgColor),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                parsedTarget?.let { target ->
                                    item {
                                        Surface(
                                            onClick = { viewModel.executeSearchJump() },
                                            color = highlightColor,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Text(
                                                    text = "Buka ${target.bookName} ${target.chapter}:${target.verse} → sampai habis",
                                                    color = contrastOn(highlightColor),
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "Menampilkan seluruh isi kitab berkelanjutan mulai dari ayat ini",
                                                    color = contrastOn(highlightColor).copy(alpha = 0.85f),
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                items(searchResults, key = { "sr-${it.id}" }) { match ->
                                    val bName = viewModel.currentBookName(match.bookId, match.translation)
                                    Surface(
                                        onClick = {
                                            viewModel.openPassage(match.bookId, match.chapter, match.translation, match.verse)
                                            viewModel.updateSearchQuery("")
                                        },
                                        color = subtleSurface,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, borderStroke),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "$bName ${match.chapter}:${match.verse}",
                                                color = highlightColor,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = match.text,
                                                color = textColor,
                                                fontSize = 13.5.sp,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (readerRows.isEmpty() && isSeedingDb) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(24.dp)
                                ) {
                                    CircularProgressIndicator(color = highlightColor)
                                    Text(
                                        text = "Menyiapkan 66 kitab offline (Kejadian–Wahyu)...",
                                        color = textColor,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "TB · TL · Batak Toba tersimpan permanen di perangkat.",
                                        color = mutedText,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        } else {
                            // Pembaca 1 Kitab Penuh Berkelanjutan sampai Habis
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(
                                    items = readerRows,
                                    key = { row ->
                                        when (row) {
                                            is ReaderRow.ChapterBanner -> "ch-${row.chapter}"
                                            is ReaderRow.VerseItem -> "v-${row.verse.id}"
                                        }
                                    }
                                ) { row ->
                                    when (row) {
                                        is ReaderRow.ChapterBanner -> {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 10.dp, bottom = 4.dp)
                                            ) {
                                                Text(
                                                    text = "${viewModel.currentBookName(bookId, translation)} Pasal ${row.chapter}",
                                                    color = highlightColor,
                                                    fontSize = (fontSizeSp + 3f).sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                HorizontalDivider(
                                                    color = highlightColor.copy(alpha = 0.28f),
                                                    thickness = 1.dp,
                                                    modifier = Modifier.padding(top = 4.dp)
                                                )
                                            }
                                        }

                                        is ReaderRow.VerseItem -> {
                                            val verse = row.verse
                                            val key = "${verse.bookId}:${verse.chapter}:${verse.verse}"
                                            val marked = markedMap[key]
                                            val isMarked = marked != null
                                            val effectiveColor = if (marked != null && marked.colorHex != 0L) {
                                                Color(marked.colorHex)
                                            } else {
                                                highlightColor
                                            }
                                            val isLastReadSpot =
                                                lastReadMarker.bookId == verse.bookId &&
                                                    lastReadMarker.chapter == verse.chapter &&
                                                    lastReadMarker.verse == verse.verse

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (isMarked) effectiveColor.copy(alpha = 0.16f)
                                                        else Color.Transparent
                                                    )
                                                    .clickable {
                                                        selectedVerse = verse
                                                        noteInput = marked?.note.orEmpty()
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = buildAnnotatedString {
                                                            withStyle(
                                                                SpanStyle(
                                                                    color = effectiveColor,
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = (fontSizeSp * 0.78f).sp
                                                                )
                                                            ) {
                                                                append("${verse.verse}  ")
                                                            }
                                                            withStyle(
                                                                SpanStyle(
                                                                    color = if (isMarked) effectiveColor else textColor,
                                                                    textDecoration = if (isMarked) TextDecoration.Underline else TextDecoration.None,
                                                                    fontWeight = if (isMarked) FontWeight.SemiBold else FontWeight.Normal
                                                                )
                                                            ) {
                                                                append(verse.text)
                                                            }
                                                        },
                                                        fontSize = fontSizeSp.sp,
                                                        lineHeight = (fontSizeSp * 1.52f).sp
                                                    )
                                                    if (isLastReadSpot) {
                                                        Text(
                                                            text = "● Posisi terakhir dibaca",
                                                            color = effectiveColor,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(top = 3.dp)
                                                        )
                                                    }
                                                    if (!marked?.note.isNullOrBlank()) {
                                                        Text(
                                                            text = "Catatan: ${marked?.note}",
                                                            color = mutedText,
                                                            fontSize = 12.sp,
                                                            modifier = Modifier.padding(top = 2.dp)
                                                        )
                                                    }
                                                }

                                                // Tombol 1-KLIK langsung tandai & warnai terakhir dibaca
                                                Box(
                                                    modifier = Modifier
                                                        .padding(start = 6.dp, top = 2.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(
                                                            if (isMarked) effectiveColor
                                                            else subtleSurface
                                                        )
                                                        .border(
                                                            width = 1.dp,
                                                            color = if (isMarked) effectiveColor else borderStroke,
                                                            shape = RoundedCornerShape(8.dp)
                                                        )
                                                        .clickable {
                                                            viewModel.quickMarkVerse(
                                                                verse = verse,
                                                                colorHex = themeState.highlightColorHex,
                                                                alreadyMarked = isMarked
                                                            )
                                                        }
                                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = if (isMarked) "✓" else "Tandai",
                                                        color = if (isMarked) contrastOn(effectiveColor) else mutedText,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                item {
                                    Text(
                                        text = "— Akhir kitab ${viewModel.currentBookName(bookId, translation)} —",
                                        color = mutedText,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(vertical = 20.dp)
                                    )
                                }
                            }
                        }

                        if (isPinching) {
                            Surface(
                                color = Color(0xFF171412).copy(alpha = 0.9f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, highlightColor),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 12.dp)
                            ) {
                                Text(
                                    text = "Ukuran Teks: ${fontSizeSp.roundToInt()} sp",
                                    color = Color(0xFFF4EFE6),
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                AlkitabTab.BOOKMARKS -> {
                    BookmarksAndHistoryTab(
                        markedVerses = markedVerses,
                        history = readingHistory,
                        subtleSurface = subtleSurface,
                        textColor = textColor,
                        mutedText = mutedText,
                        highlightColor = highlightColor,
                        borderStroke = borderStroke,
                        modifier = Modifier.padding(innerPadding),
                        onOpenVerse = { bId, ch, tr, vs -> viewModel.openPassage(bId, ch, tr, vs) },
                        onDeleteMarked = { key -> viewModel.removeMarkedVerse(key) },
                        onClearHistory = { viewModel.clearHistory() }
                    )
                }

                AlkitabTab.LANGUAGES -> {
                    LanguagesTab(
                        viewModel = viewModel,
                        subtleSurface = subtleSurface,
                        textColor = textColor,
                        mutedText = mutedText,
                        highlightColor = highlightColor,
                        borderStroke = borderStroke,
                        modifier = Modifier.padding(innerPadding)
                    )
                }

                AlkitabTab.SETTINGS -> {
                    SettingsAndThemeTab(
                        viewModel = viewModel,
                        fontSizeSp = fontSizeSp,
                        themeState = themeState,
                        subtleSurface = subtleSurface,
                        textColor = textColor,
                        mutedText = mutedText,
                        highlightColor = highlightColor,
                        borderStroke = borderStroke,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }

        if (showTutorial) {
            TutorialOverlay(onFinish = { viewModel.completeTutorial() })
        }
    }

    // Bottom Sheet aksi pilih warna stabilo cepat + catatan opsional
    selectedVerse?.let { verse ->
        val key = "${verse.bookId}:${verse.chapter}:${verse.verse}"
        val alreadyMarked = markedMap.containsKey(key)
        ModalBottomSheet(
            onDismissRequest = { selectedVerse = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = subtleSurface,
            contentColor = textColor
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${viewModel.currentBookName(verse.bookId, verse.translation)} ${verse.chapter}:${verse.verse}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = highlightColor
                )
                Text(
                    text = verse.text,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = textColor
                )

                Text("Pilih Warna Stabilo (1-Klik Langsung Tandai):", color = mutedText, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QUICK_HIGHLIGHT_COLORS.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(2.dp, textColor.copy(alpha = 0.25f), CircleShape)
                                .clickable {
                                    viewModel.toggleUnderlineVerse(
                                        verse = verse,
                                        alreadyMarked = false,
                                        note = noteInput.trim(),
                                        colorHex = hex
                                    )
                                    selectedVerse = null
                                }
                        )
                    }
                }

                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Catatan Ingatan (Opsional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.toggleUnderlineVerse(
                                verse = verse,
                                alreadyMarked = alreadyMarked && noteInput.isEmpty(),
                                note = noteInput.trim(),
                                colorHex = themeState.highlightColorHex
                            )
                            selectedVerse = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = highlightColor),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (alreadyMarked && noteInput.isEmpty()) "Hapus Tanda" else "Simpan & Tandai",
                            color = contrastOn(highlightColor),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(
                                AnnotatedString(
                                    "${viewModel.currentBookName(verse.bookId, verse.translation)} ${verse.chapter}:${verse.verse}\n${verse.text}"
                                )
                            )
                            selectedVerse = null
                        },
                        border = BorderStroke(1.dp, borderStroke)
                    ) {
                        Text("Salin", color = textColor)
                    }
                }
            }
        }
    }

    if (showBookPicker) {
        ModalBottomSheet(
            onDismissRequest = { showBookPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = subtleSurface,
            contentColor = textColor
        ) {
            BookAndChapterPicker(
                books = books,
                currentBookId = bookId,
                currentTranslation = translation,
                availableChapters = availableChapters,
                textColor = textColor,
                mutedText = mutedText,
                highlightColor = highlightColor,
                borderStroke = borderStroke,
                onSelect = { bId, ch ->
                    viewModel.openPassage(bId, ch, translation, 1)
                    showBookPicker = false
                }
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    textColor: Color,
    highlightColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) highlightColor.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) highlightColor else textColor.copy(alpha = 0.72f),
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun BookAndChapterPicker(
    books: List<BookMeta>,
    currentBookId: Int,
    currentTranslation: String,
    availableChapters: List<Int>,
    textColor: Color,
    mutedText: Color,
    highlightColor: Color,
    borderStroke: Color,
    onSelect: (Int, Int) -> Unit
) {
    var pickedBook by remember { mutableStateOf(books.find { it.id == currentBookId } ?: books.firstOrNull()) }
    var testamentFilter by remember { mutableStateOf("SEMUA") }
    val filteredBooks = remember(books, testamentFilter) {
        when (testamentFilter) {
            "PL" -> books.filter { it.testament == "PL" }
            "PB" -> books.filter { it.testament == "PB" }
            else -> books
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Pilih Kitab (66 Kitab)", color = textColor, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("SEMUA" to "Semua", "PL" to "PL", "PB" to "PB").forEach { (code, label) ->
                    val active = testamentFilter == code
                    Surface(
                        onClick = { testamentFilter = code },
                        color = if (active) highlightColor else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (active) highlightColor else borderStroke)
                    ) {
                        Text(
                            text = label,
                            color = if (active) contrastOn(highlightColor) else textColor,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filteredBooks.forEach { b ->
                val isSelected = b.id == pickedBook?.id
                Surface(
                    onClick = { pickedBook = b },
                    color = if (isSelected) highlightColor else Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (isSelected) highlightColor else borderStroke)
                ) {
                    Text(
                        text = if (currentTranslation == "BTO") b.nameBatak else b.nameId,
                        color = if (isSelected) contrastOn(highlightColor) else textColor,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        pickedBook?.let { b ->
            Text(
                text = "Lompat ke Pasal · ${b.nameId} (${b.chapters} pasal)",
                color = mutedText,
                fontSize = 12.5.sp
            )
            val chaptersToShow = if (b.id == currentBookId && availableChapters.isNotEmpty()) {
                availableChapters
            } else {
                (1..b.chapters).toList()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                chaptersToShow.forEach { ch ->
                    Surface(
                        onClick = { onSelect(b.id, ch) },
                        color = Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, highlightColor.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "Pasal $ch",
                            color = highlightColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarksAndHistoryTab(
    markedVerses: List<MarkedVerseEntity>,
    history: List<HistoryEntity>,
    subtleSurface: Color,
    textColor: Color,
    mutedText: Color,
    highlightColor: Color,
    borderStroke: Color,
    modifier: Modifier = Modifier,
    onOpenVerse: (Int, Int, String, Int) -> Unit,
    onDeleteMarked: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }
    val formatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID")) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Ayat Ditandai (${markedVerses.size})", "Riwayat Baca").forEachIndexed { idx, label ->
                val active = subTab == idx
                Surface(
                    onClick = { subTab = idx },
                    color = if (active) highlightColor else subtleSurface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (active) contrastOn(highlightColor) else textColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (subTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (markedVerses.isEmpty()) {
                    item {
                        Text(
                            text = "Belum ada ayat yang ditandai. Tekan tombol 'Tandai' di kanan ayat untuk menandai posisi terakhir dibaca.",
                            color = mutedText,
                            fontSize = 13.5.sp
                        )
                    }
                } else {
                    items(markedVerses, key = { it.verseKey }) { item ->
                        val itemColor = if (item.colorHex != 0L) Color(item.colorHex) else highlightColor
                        Surface(
                            onClick = { onOpenVerse(item.bookId, item.chapter, item.translation, item.verse) },
                            color = itemColor.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, itemColor.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${item.bookName} ${item.chapter}:${item.verse} · ${item.translation}",
                                        color = itemColor,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Hapus",
                                        color = Color(0xFFEF4444),
                                        fontSize = 12.sp,
                                        modifier = Modifier.clickable { onDeleteMarked(item.verseKey) }
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.verseText,
                                    color = textColor,
                                    fontSize = 13.5.sp,
                                    textDecoration = TextDecoration.Underline
                                )
                                if (item.note.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Catatan: ${item.note}",
                                        color = mutedText,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (history.isNotEmpty()) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = onClearHistory) {
                                Text("Bersihkan Riwayat", color = Color(0xFFEF4444), fontSize = 12.sp)
                            }
                        }
                    }
                }
                if (history.isEmpty()) {
                    item {
                        Text("Belum ada riwayat bacaan.", color = mutedText, fontSize = 13.5.sp)
                    }
                } else {
                    items(history, key = { it.id }) { h ->
                        Surface(
                            onClick = { onOpenVerse(h.bookId, h.chapter, h.translation, 1) },
                            color = subtleSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, borderStroke),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${h.bookName} Pasal ${h.chapter}",
                                        color = textColor,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Terjemahan ${h.translation}",
                                        color = highlightColor,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Text(
                                    text = formatter.format(Date(h.openedAt)),
                                    color = mutedText,
                                    fontSize = 11.5.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguagesTab(
    viewModel: AlkitabViewModel,
    subtleSurface: Color,
    textColor: Color,
    mutedText: Color,
    highlightColor: Color,
    borderStroke: Color,
    modifier: Modifier = Modifier
) {
    val packs by viewModel.translationPacks.collectAsState()
    val downloadingCode by viewModel.downloadingCode.collectAsState()
    val feedback by viewModel.downloadFeedback.collectAsState()

    val jsonPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importLocalJson(uri, "CUSTOM", "Terjemahan Impor")
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Bahasa & Terjemahan Offline", color = textColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "TB, TL, dan Batak Toba aktif 100% offline. Anda dapat mengunduh bahasa tambahan langsung di sini atau mengimpor JSON.",
                color = mutedText,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { jsonPicker.launch(arrayOf("application/json", "*/*")) },
                border = BorderStroke(1.dp, highlightColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Impor Paket Bahasa JSON Lokal", color = highlightColor)
            }
        }

        if (feedback != null) {
            item {
                Text(
                    text = feedback.orEmpty(),
                    color = highlightColor,
                    fontSize = 12.5.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        items(packs, key = { it.code }) { pack ->
            Surface(
                color = subtleSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, borderStroke),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pack.name, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${pack.code} · ${pack.region}" + if (pack.isDownloaded) " · Siap Offline" else "",
                            color = mutedText,
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    if (pack.isDownloaded) {
                        Button(
                            onClick = {
                                viewModel.selectTranslation(pack.code)
                                viewModel.selectTab(AlkitabTab.READER)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = highlightColor)
                        ) {
                            Text("Baca", color = contrastOn(highlightColor), fontSize = 12.sp)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { viewModel.downloadLanguage(pack) },
                            enabled = downloadingCode == null,
                            border = BorderStroke(1.dp, highlightColor)
                        ) {
                            Text(
                                text = if (downloadingCode == pack.code) "Mengunduh..." else "Unduh",
                                color = highlightColor,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsAndThemeTab(
    viewModel: AlkitabViewModel,
    fontSizeSp: Float,
    themeState: CustomThemeState,
    subtleSurface: Color,
    textColor: Color,
    mutedText: Color,
    highlightColor: Color,
    borderStroke: Color,
    modifier: Modifier = Modifier
) {
    val reminderEnabled by viewModel.reminderEnabled.collectAsState()
    val reminderHour by viewModel.reminderHour.collectAsState()
    val reminderMinute by viewModel.reminderMinute.collectAsState()
    val reminderMessage by viewModel.reminderMessage.collectAsState()

    val bgSwatches = listOf(0xFFFAF6EEL, 0xFFFFFFFFL, 0xFF171412L, 0xFF0C1524L, 0xFF141E17L)
    val textSwatches = listOf(0xFF1C1917L, 0xFFF4EFE6L, 0xFF4A3B2AL, 0xFFFDE68AL, 0xFFCBD5E1L)
    val markSwatches = listOf(0xFFD97706L, 0xFF10B981L, 0xFF0284C7L, 0xFFE11D48L, 0xFF8B5CF6L)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Tema Kustom & Ukuran Teks", color = textColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)

        Surface(color = subtleSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, borderStroke)) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Ukuran Huruf: ${fontSizeSp.roundToInt()} sp (atau cubit 2 jari di layar baca)", color = textColor, fontSize = 13.sp)
                Slider(
                    value = fontSizeSp,
                    onValueChange = { viewModel.setFontSizeDirect(it) },
                    valueRange = 12f..38f,
                    colors = SliderDefaults.colors(thumbColor = highlightColor, activeTrackColor = highlightColor)
                )
            }
        }

        Surface(color = subtleSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, borderStroke)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SwatchRow("Warna Background", bgSwatches, themeState.bgColorHex, textColor) {
                    viewModel.updateThemeColors(bgHex = it)
                }
                SwatchRow("Warna Teks Ayat", textSwatches, themeState.textColorHex, textColor) {
                    viewModel.updateThemeColors(textHex = it)
                }
                SwatchRow("Warna Teks & Garis Ditandai", markSwatches, themeState.highlightColorHex, textColor) {
                    viewModel.updateThemeColors(highlightHex = it)
                }
            }
        }

        Surface(color = subtleSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, borderStroke)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Pengingat Baca Alkitab", color = textColor, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("Notifikasi harian terjadwal", color = mutedText, fontSize = 12.sp)
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.updateReminder(enabled, reminderHour, reminderMinute, reminderMessage)
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = highlightColor)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Jam: %02d:%02d".format(reminderHour, reminderMinute),
                        color = highlightColor,
                        fontSize = 16.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = {
                            val nextH = (reminderHour + 1) % 24
                            viewModel.updateReminder(reminderEnabled, nextH, reminderMinute, reminderMessage)
                        }) { Text("+Jam", color = textColor, fontSize = 12.sp) }
                        OutlinedButton(onClick = {
                            val nextM = (reminderMinute + 15) % 60
                            viewModel.updateReminder(reminderEnabled, reminderHour, nextM, reminderMessage)
                        }) { Text("+15m", color = textColor, fontSize = 12.sp) }
                    }
                }

                OutlinedTextField(
                    value = reminderMessage,
                    onValueChange = { viewModel.updateReminder(reminderEnabled, reminderHour, reminderMinute, it) },
                    label = { Text("Pesan Pengingat") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = { viewModel.testReminderNow() },
                    border = BorderStroke(1.dp, highlightColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tes Notifikasi Pengingat Sekarang", color = highlightColor)
                }
            }
        }

        Button(
            onClick = { viewModel.replayTutorial() },
            colors = ButtonDefaults.buttonColors(containerColor = highlightColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Putar Ulang Tutorial Panduan UI", color = contrastOn(highlightColor), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SwatchRow(
    title: String,
    swatches: List<Long>,
    selectedHex: Long,
    labelColor: Color,
    onSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = labelColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            swatches.forEach { hex ->
                val isSelected = hex == selectedHex
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) Color(0xFFD97706) else labelColor.copy(alpha = 0.35f),
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}

private fun isColorDark(color: Color): Boolean {
    val luminance = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
    return luminance < 0.5f
}

private fun contrastOn(color: Color): Color {
    return if (isColorDark(color)) Color(0xFFF4EFE6) else Color(0xFF171412)
}
