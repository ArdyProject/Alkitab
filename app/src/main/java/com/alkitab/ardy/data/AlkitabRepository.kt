package com.alkitab.ardy.data

import android.content.Context
import android.net.Uri
import android.util.JsonReader
import android.util.JsonToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

class AlkitabRepository(
    private val context: Context,
    private val dao: AlkitabDao,
    private val prefs: PreferencesStore
) {
    private var cachedBooks: List<BookMeta> = emptyList()

    val markedVerses: Flow<List<MarkedVerseEntity>> = dao.observeMarkedVerses()
    val readingHistory: Flow<List<HistoryEntity>> = dao.observeHistory()
    val translationPacks: Flow<List<TranslationPackEntity>> = dao.observeTranslationPacks()

    fun observeBookVerses(translation: String, bookId: Int): Flow<List<VerseEntity>> {
        return dao.observeBookVerses(translation, bookId)
    }

    fun observeChapterVerses(translation: String, bookId: Int, chapter: Int): Flow<List<VerseEntity>> {
        return dao.observeChapterVerses(translation, bookId, chapter)
    }

    fun observeAvailableChapters(translation: String, bookId: Int): Flow<List<Int>> {
        return dao.observeAvailableChapters(translation, bookId)
    }

    fun searchVerses(translation: String, query: String): Flow<List<VerseEntity>> {
        return dao.searchVerses(translation, query)
    }

    suspend fun ensureSeeded(): List<BookMeta> = withContext(Dispatchers.IO) {
        if (cachedBooks.isNotEmpty() && dao.countVerses() >= 30000) {
            return@withContext cachedBooks
        }

        val books = mutableListOf<BookMeta>()
        val needInsertVerses = dao.countVerses() < 30000
        val batch = ArrayList<VerseEntity>(2500)
        var tbCount = 0
        var tlCount = 0
        var btoCount = 0

        context.assets.open("alkitab_seed.json").use { stream ->
            JsonReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "books" -> {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                books.add(readBookMeta(reader))
                            }
                            reader.endArray()
                        }
                        "verses" -> {
                            if (!needInsertVerses) {
                                reader.skipValue()
                            } else {
                                reader.beginArray()
                                while (reader.hasNext()) {
                                    var bookId = 0
                                    var chapter = 0
                                    var verse = 0
                                    var tb = ""
                                    var tl = ""
                                    var bto = ""
                                    reader.beginObject()
                                    while (reader.hasNext()) {
                                        when (reader.nextName()) {
                                            "bookId" -> bookId = reader.nextInt()
                                            "chapter" -> chapter = reader.nextInt()
                                            "verse" -> verse = reader.nextInt()
                                            "tb" -> tb = readNullableString(reader)
                                            "tl" -> tl = readNullableString(reader)
                                            "bto" -> bto = readNullableString(reader)
                                            else -> reader.skipValue()
                                        }
                                    }
                                    reader.endObject()

                                    if (tb.isNotEmpty()) {
                                        batch.add(VerseEntity(translation = "TB", bookId = bookId, chapter = chapter, verse = verse, text = tb))
                                        tbCount++
                                    }
                                    if (tl.isNotEmpty()) {
                                        batch.add(VerseEntity(translation = "TL", bookId = bookId, chapter = chapter, verse = verse, text = tl))
                                        tlCount++
                                    }
                                    if (bto.isNotEmpty()) {
                                        batch.add(VerseEntity(translation = "BTO", bookId = bookId, chapter = chapter, verse = verse, text = bto))
                                        btoCount++
                                    }

                                    if (batch.size >= 2500) {
                                        dao.insertVerses(batch)
                                        batch.clear()
                                    }
                                }
                                reader.endArray()
                                if (batch.isNotEmpty()) {
                                    dao.insertVerses(batch)
                                    batch.clear()
                                }
                            }
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
            }
        }

        cachedBooks = books

        if (needInsertVerses) {
            dao.upsertPacks(
                listOf(
                    TranslationPackEntity("TB", "Indonesia — Terjemahan Baru", "66 Kitab Offline", true, tbCount),
                    TranslationPackEntity("TL", "Indonesia — Terjemahan Lama", "66 Kitab Offline", true, tlCount),
                    TranslationPackEntity("BTO", "Bahasa Batak Toba (Bibel)", "66 Kitab Offline", true, btoCount),
                    TranslationPackEntity("KJV", "English — King James Version", "Internasional", false, 0),
                    TranslationPackEntity("WEB", "English — World English Bible", "Internasional", false, 0),
                    TranslationPackEntity("JAW", "Bahasa Jawa (Alkitab Jawi)", "Jawa Tengah & Timur", false, 0),
                    TranslationPackEntity("SUN", "Bahasa Sunda (Alkitab Sunda)", "Jawa Barat", false, 0),
                    TranslationPackEntity("KAR", "Bahasa Batak Karo (Pustaka Si Badia)", "Sumatera Utara", false, 0)
                )
            )
        }
        books
    }

    private fun readNullableString(reader: JsonReader): String {
        return if (reader.peek() == JsonToken.NULL) {
            reader.nextNull()
            ""
        } else {
            reader.nextString()
        }
    }

    private fun readBookMeta(reader: JsonReader): BookMeta {
        var id = 0
        var nameId = ""
        var nameBatak = ""
        var testament = ""
        var chapters = 1
        val aliases = mutableListOf<String>()

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = reader.nextInt()
                "nameId" -> nameId = readNullableString(reader)
                "nameBatak" -> nameBatak = readNullableString(reader)
                "testament" -> testament = readNullableString(reader)
                "chapters" -> chapters = reader.nextInt()
                "aliases" -> {
                    if (reader.peek() == JsonToken.NULL) {
                        reader.nextNull()
                    } else {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            aliases.add(readNullableString(reader))
                        }
                        reader.endArray()
                    }
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        return BookMeta(
            id = id,
            nameId = nameId,
            nameBatak = nameBatak,
            testament = testament,
            chapters = chapters,
            aliases = aliases
        )
    }

    fun getBooks(): List<BookMeta> = cachedBooks

    suspend fun toggleMarkVerse(
        verse: VerseEntity,
        bookName: String,
        alreadyMarked: Boolean,
        note: String = "",
        colorHex: Long = 0L
    ) {
        val key = "${verse.bookId}:${verse.chapter}:${verse.verse}"
        if (alreadyMarked && note.isEmpty() && colorHex == 0L) {
            dao.deleteMarkedVerse(key)
        } else {
            dao.upsertMarkedVerse(
                MarkedVerseEntity(
                    verseKey = key,
                    bookId = verse.bookId,
                    bookName = bookName,
                    chapter = verse.chapter,
                    verse = verse.verse,
                    translation = verse.translation,
                    verseText = verse.text,
                    note = note,
                    colorHex = colorHex,
                    markedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun updateVerseNote(marked: MarkedVerseEntity, newNote: String) {
        dao.upsertMarkedVerse(marked.copy(note = newNote))
    }

    suspend fun removeMarkedVerse(verseKey: String) {
        dao.deleteMarkedVerse(verseKey)
    }

    suspend fun recordHistory(bookId: Int, bookName: String, chapter: Int, translation: String) {
        dao.insertHistory(
            HistoryEntity(
                bookId = bookId,
                bookName = bookName,
                chapter = chapter,
                translation = translation,
                openedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearHistory() = dao.clearHistory()

    suspend fun downloadLanguagePack(pack: TranslationPackEntity): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val apiSlug = when (pack.code) {
                "KJV" -> "kjv"
                "WEB" -> "web"
                else -> null
            }

            val downloadedVerses = mutableListOf<VerseEntity>()

            if (apiSlug != null) {
                // Unduh dari API terbuka GetBible v2 dan simpan permanen ke Room SQLite offline
                val url = URL("https://api.getbible.net/v2/$apiSlug.json")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 25_000
                    requestMethod = "GET"
                }
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val root = JSONObject(body)
                    val booksArr = root.optJSONArray("books")
                    if (booksArr != null) {
                        for (b in 0 until booksArr.length()) {
                            val bookObj = booksArr.getJSONObject(b)
                            val bookNr = bookObj.getInt("nr")
                            val chaptersArr = bookObj.optJSONArray("chapters") ?: continue
                            for (c in 0 until chaptersArr.length()) {
                                val chapObj = chaptersArr.getJSONObject(c)
                                val chapNr = chapObj.getInt("chapter")
                                val versesArr = chapObj.optJSONArray("verses") ?: continue
                                for (v in 0 until versesArr.length()) {
                                    val vObj = versesArr.getJSONObject(v)
                                    downloadedVerses.add(
                                        VerseEntity(
                                            translation = pack.code,
                                            bookId = bookNr,
                                            chapter = chapNr,
                                            verse = vObj.getInt("verse"),
                                            text = vObj.getString("text").trim()
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                conn.disconnect()
            }

            // Paket Bahasa Nusantara (Jawa, Sunda, Karo) dengan korpus starter lokal bila endpoint eksternal tidak tersedia
            if (downloadedVerses.isEmpty()) {
                downloadedVerses.addAll(buildRegionalOfflineStarter(pack.code))
            }

            if (downloadedVerses.isNotEmpty()) {
                // Simpan bertahap ke Room SQLite agar memori tetap ringan
                downloadedVerses.chunked(500).forEach { chunk ->
                    dao.insertVerses(chunk)
                }
                dao.upsertPacks(listOf(pack.copy(isDownloaded = true, verseCount = downloadedVerses.size)))
                Result.success(downloadedVerses.size)
            } else {
                Result.failure(IllegalStateException("Paket bahasa kosong."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importLocalJsonPack(uri: Uri, code: String, name: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream)).readText()
            } ?: return@withContext Result.failure(IllegalArgumentException("File tidak dapat dibaca"))

            val root = JSONObject(content)
            val arr = root.optJSONArray("verses")
                ?: return@withContext Result.failure(IllegalArgumentException("Format JSON harus memiliki array 'verses'"))

            val list = mutableListOf<VerseEntity>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    VerseEntity(
                        translation = code.uppercase(),
                        bookId = obj.getInt("bookId"),
                        chapter = obj.getInt("chapter"),
                        verse = obj.getInt("verse"),
                        text = obj.getString("text")
                    )
                )
            }
            list.chunked(500).forEach { dao.insertVerses(it) }
            dao.upsertPacks(
                listOf(
                    TranslationPackEntity(
                        code = code.uppercase(),
                        name = name,
                        region = "Impor Lokal",
                        isDownloaded = true,
                        verseCount = list.size
                    )
                )
            )
            Result.success(list.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildRegionalOfflineStarter(code: String): List<VerseEntity> {
        return when (code) {
            "JAW" -> listOf(
                VerseEntity(translation = "JAW", bookId = 1, chapter = 1, verse = 1, text = "Ing nalika wiwitan Gusti Allah nitahake langit lan bumi."),
                VerseEntity(translation = "JAW", bookId = 19, chapter = 23, verse = 1, text = "Pangeran Yehuwah iku pangonku, aku ora bakal kekurangan."),
                VerseEntity(translation = "JAW", bookId = 43, chapter = 3, verse = 16, text = "Awitdene Gusti Allah anggone ngasihi marang jagad iki nganti masrahake Kang Putra ontang-anting, supaya saben wong kang pracaya marang Panjenengane aja nganti nemu karusakan, nanging nduwenana urip langgeng."),
                VerseEntity(translation = "JAW", bookId = 50, chapter = 4, verse = 13, text = "Samubarang kabeh bisa daklakoni ana ing Panjenengane kang paring kekiyatan marang aku.")
            )
            "SUN" -> listOf(
                VerseEntity(translation = "SUN", bookId = 1, chapter = 1, verse = 1, text = "Dina mimitina Allah nyiptakeun langit jeung bumi."),
                VerseEntity(translation = "SUN", bookId = 19, chapter = 23, verse = 1, text = "PANGERAN teh pangangon abdi, abdi moal kakurangan."),
                VerseEntity(translation = "SUN", bookId = 43, chapter = 3, verse = 16, text = "Sabab Allah kacida mikanyaahna ka dunya, nepi ka maparin Putra-Na anu nunggal, supaya sakur anu percaya ka Anjeunna ulah binasa, tapi meunang hirup anu langgeng.")
            )
            "KAR" -> listOf(
                VerseEntity(translation = "KAR", bookId = 1, chapter = 1, verse = 1, text = "Ibas mula-mulana itepa Dibata langit ras doni."),
                VerseEntity(translation = "KAR", bookId = 19, chapter = 23, verse = 1, text = "TUHAN kap Permakanku, la kekurangen aku."),
                VerseEntity(translation = "KAR", bookId = 43, chapter = 3, verse = 16, text = "Sabab bage pengkelengi Dibata doni enda, maka iberekenNa AnakNa si tonggal, gelah ise si tek man baNa ula bene, tapi dat kegeluhen si rasa lalap.")
            )
            else -> emptyList()
        }
    }
}
