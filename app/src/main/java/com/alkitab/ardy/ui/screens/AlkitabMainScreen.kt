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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alkitab.ardy.data.BookMeta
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlkitabMainScreen(viewModel: AlkitabViewModel) {
    val clipboard = LocalClipboardManager.current

    val activeTab by viewModel.activeTab.collectAsState()
    val translation by viewModel.translation.collectAsState()
    val bookId by viewModel.bookId.collectAsState()
    val chapter by viewModel.chapter.collectAsState()
    val books by viewModel.books.collectAsState()
    val verses by viewModel.verses.collectAsState()
    val availableChapters by viewModel.availableChapters.collectAsState()
    val markedVerses by viewModel.markedVerses.collectAsState()
    val readingHistory by viewModel.readingHistory.collectAsState()
    val translationPacks by viewModel.translationPacks.collectAsState()
    val fontSizeSp by viewModel.fontSizeSp.collectAsState()
    val themeState by viewModel.themeState.collectAsState()
    val showTutorial by viewModel.showTutorial.collectAsState()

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

    val markedMap = remember(markedVerses) { markedVerses.associateBy { it.verseKey } }
    val downloadedPacks = remember(translationPacks) { translationPacks.filter { it.isDownloaded } }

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
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AlkitabLogo(size = 36.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Alkitab",
                                    color = textColor,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$translation · ${fontSizeSp.roundToInt()} sp",
                                    color = highlightColor,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        if (activeTab == AlkitabTab.READER) {
                            Surface(
                                onClick = { showBookPicker = true },
                                color = subtleSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, borderStroke)
                            ) {
                                Text(
                                    text = "${viewModel.currentBookName(bookId, translation)} $chapter ▾",
                                    color = textColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    if (activeTab == AlkitabTab.READER) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val codes = if (downloadedPacks.isNotEmpty()) {
                                downloadedPacks.map { it.code }
                            } else {
                                listOf("TB", "TL", "BTO")
                            }
                            codes.forEach { code ->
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
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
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
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        BottomNavItem("Baca", activeTab == AlkitabTab.READER, textColor, highlightColor) {
                            viewModel.selectTab(AlkitabTab.READER)
                        }
                        BottomNavItem("Ditandai (${markedVerses.size})", activeTab == AlkitabTab.MARKED, textColor, highlightColor) {
                            viewModel.selectTab(AlkitabTab.MARKED)
                        }
                        BottomNavItem("Riwayat", activeTab == AlkitabTab.HISTORY, textColor, highlightColor) {
                            viewModel.selectTab(AlkitabTab.HISTORY)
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
                            // Gestur 2 jari khusus pinch-to-zoom font tanpa menghalangi gulir 1 jari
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
                        if (verses.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Pasal belum tersedia di korpus starter untuk bahasa $translation.",
                                    color = textColor,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Pilih pasal tersedia atau impor paket bahasa lengkap di tab Bahasa.",
                                    color = mutedText,
                                    fontSize = 13.sp
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = { showBookPicker = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = highlightColor)
                                ) {
                                    Text("Pilih Kitab & Pasal Tersedia", color = contrastOn(highlightColor))
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item {
                                    Column(modifier = Modifier.padding(bottom = 6.dp)) {
                                        Text(
                                            text = "${viewModel.currentBookName(bookId, translation)} Pasal $chapter",
                                            color = textColor,
                                            fontSize = (fontSizeSp + 4f).sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Cubit 2 jari untuk ubah ukuran teks · Ketuk ayat untuk garis bawah",
                                            color = mutedText,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                }

                                items(verses, key = { it.id }) { verse ->
                                    val key = "${verse.bookId}:${verse.chapter}:${verse.verse}"
                                    val marked = markedMap[key]
                                    val isMarked = marked != null

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isMarked) highlightColor.copy(alpha = 0.14f)
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                selectedVerse = verse
                                                noteInput = marked?.note.orEmpty()
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = buildAnnotatedString {
                                                withStyle(
                                                    SpanStyle(
                                                        color = highlightColor,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = (fontSizeSp * 0.78f).sp
                                                    )
                                                ) {
                                                    append("${verse.verse}  ")
                                                }
                                                withStyle(
                                                    SpanStyle(
                                                        color = if (isMarked) highlightColor else textColor,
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

                                        if (!marked?.note.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Catatan: ${marked?.note}",
                                                color = highlightColor,
                                                fontSize = 12.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }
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

                AlkitabTab.MARKED -> {
                    MarkedVersesTab(
                        markedVerses = markedVerses,
                        bgColor = bgColor,
                        subtleSurface = subtleSurface,
                        textColor = textColor,
                        mutedText = mutedText,
                        highlightColor = highlightColor,
                        borderStroke = borderStroke,
                        modifier = Modifier.padding(innerPadding),
                        onOpenVerse = { m -> viewModel.openPassage(m.bookId, m.chapter, m.translation) },
                        onDeleteMarked = { key -> viewModel.removeMarkedVerse(key) }
                    )
                }

                AlkitabTab.HISTORY -> {
                    HistoryTab(
                        history = readingHistory,
                        subtleSurface = subtleSurface,
                        textColor = textColor,
                        mutedText = mutedText,
                        highlightColor = highlightColor,
                        borderStroke = borderStroke,
                        modifier = Modifier.padding(innerPadding),
                        onOpenItem = { h -> viewModel.openPassage(h.bookId, h.chapter, h.translation) },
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

        // Tutorial Interaktif saat pertama kali membuka app
        if (showTutorial) {
            TutorialOverlay(onFinish = { viewModel.completeTutorial() })
        }
    }

    // Bottom Sheet aksi garis bawah ayat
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
                                note = noteInput.trim()
                            )
                            selectedVerse = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = highlightColor),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (alreadyMarked && noteInput.isEmpty()) "Hapus Garis Bawah" else "Garis Bawahi & Simpan",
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

    // Bottom Sheet pemilih 66 Kitab & Pasal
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
                    viewModel.openPassage(bId, ch, translation)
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
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) highlightColor else textColor.copy(alpha = 0.72f),
            fontSize = 11.5.sp,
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Pilih Kitab (66 Kitab)", color = textColor, fontSize = 17.sp, fontWeight = FontWeight.Bold)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            books.forEach { b ->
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
                text = "Pilih Pasal · ${b.nameId} (${b.chapters} pasal)",
                color = mutedText,
                fontSize = 12.5.sp
            )
            val chaptersToShow = if (b.id == currentBookId && availableChapters.isNotEmpty()) {
                availableChapters
            } else {
                (1..minOf(b.chapters, 30)).toList()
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
private fun MarkedVersesTab(
    markedVerses: List<MarkedVerseEntity>,
    bgColor: Color,
    subtleSurface: Color,
    textColor: Color,
    mutedText: Color,
    highlightColor: Color,
    borderStroke: Color,
    modifier: Modifier = Modifier,
    onOpenVerse: (MarkedVerseEntity) -> Unit,
    onDeleteMarked: (String) -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Ayat Digarisbawahi (${markedVerses.size})",
                color = textColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (markedVerses.isEmpty()) {
            item {
                Text(
                    text = "Belum ada ayat yang ditandai. Ketuk ayat di layar Baca untuk menggarisbawahinya agar selalu diingat.",
                    color = mutedText,
                    fontSize = 13.5.sp
                )
            }
        } else {
            items(markedVerses, key = { it.verseKey }) { item ->
                Surface(
                    onClick = { onOpenVerse(item) },
                    color = subtleSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, borderStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${item.bookName} ${item.chapter}:${item.verse} · ${item.translation}",
                                color = highlightColor,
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
}

@Composable
private fun HistoryTab(
    history: List<com.alkitab.ardy.data.HistoryEntity>,
    subtleSurface: Color,
    textColor: Color,
    mutedText: Color,
    highlightColor: Color,
    borderStroke: Color,
    modifier: Modifier = Modifier,
    onOpenItem: (com.alkitab.ardy.data.HistoryEntity) -> Unit,
    onClearHistory: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID")) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Riwayat Bacaan", color = textColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                if (history.isNotEmpty()) {
                    TextButton(onClick = onClearHistory) {
                        Text("Bersihkan", color = Color(0xFFEF4444))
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
                    onClick = { onOpenItem(h) },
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

        // Ukuran teks manual + 2 jari info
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

        // Custom 3 warna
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

        // Setelan Pengingat Baca Alkitab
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

        // Putar Ulang Tutorial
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
