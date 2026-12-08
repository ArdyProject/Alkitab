package com.alkitab.ardy.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AlkitabDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerses(verses: List<VerseEntity>)

    @Query("SELECT COUNT(*) FROM verses")
    suspend fun countVerses(): Int

    @Query("SELECT DISTINCT chapter FROM verses WHERE translation = :translation AND bookId = :bookId ORDER BY chapter ASC")
    fun observeAvailableChapters(translation: String, bookId: Int): Flow<List<Int>>

    @Query(
        """
        SELECT * FROM verses
        WHERE translation = :translation
          AND bookId = :bookId
        ORDER BY chapter ASC, verse ASC
        """
    )
    fun observeBookVerses(translation: String, bookId: Int): Flow<List<VerseEntity>>

    @Query(
        """
        SELECT * FROM verses
        WHERE translation = :translation
          AND bookId = :bookId
          AND chapter = :chapter
        ORDER BY verse ASC
        """
    )
    fun observeChapterVerses(translation: String, bookId: Int, chapter: Int): Flow<List<VerseEntity>>

    @Query(
        """
        SELECT * FROM verses
        WHERE translation = :translation
          AND text LIKE '%' || :query || '%'
        ORDER BY bookId ASC, chapter ASC, verse ASC
        LIMIT 100
        """
    )
    fun searchVerses(translation: String, query: String): Flow<List<VerseEntity>>

    // Ayat yang digarisbawahi agar diingat
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMarkedVerse(marked: MarkedVerseEntity)

    @Query("DELETE FROM marked_verses WHERE verseKey = :verseKey")
    suspend fun deleteMarkedVerse(verseKey: String)

    @Query("SELECT * FROM marked_verses ORDER BY markedAt DESC")
    fun observeMarkedVerses(): Flow<List<MarkedVerseEntity>>

    // History bacaan
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: HistoryEntity)

    @Query("SELECT * FROM reading_history ORDER BY openedAt DESC LIMIT 120")
    fun observeHistory(): Flow<List<HistoryEntity>>

    @Query("DELETE FROM reading_history")
    suspend fun clearHistory()

    // Paket bahasa / terjemahan
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPacks(packs: List<TranslationPackEntity>)

    @Query("SELECT * FROM translation_packs ORDER BY isDownloaded DESC, code ASC")
    fun observeTranslationPacks(): Flow<List<TranslationPackEntity>>
}
