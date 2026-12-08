package com.alkitab.ardy.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "verses",
    indices = [
        Index(value = ["translation", "bookId", "chapter", "verse"], unique = true),
        Index(value = ["bookId", "chapter"])
    ]
)
data class VerseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val translation: String,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val text: String
)

@Entity(tableName = "marked_verses")
data class MarkedVerseEntity(
    @PrimaryKey
    val verseKey: String, // format: bookId:chapter:verse
    val bookId: Int,
    val bookName: String,
    val chapter: Int,
    val verse: Int,
    val translation: String,
    val verseText: String,
    val note: String = "",
    val colorHex: Long = 0L, // 0L = ikut warna tema; >0 = warna stabilo 1-klik
    val markedAt: Long
)

@Entity(tableName = "reading_history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val bookId: Int,
    val bookName: String,
    val chapter: Int,
    val translation: String,
    val openedAt: Long
)

@Entity(tableName = "translation_packs")
data class TranslationPackEntity(
    @PrimaryKey
    val code: String,
    val name: String,
    val region: String,
    val isDownloaded: Boolean,
    val verseCount: Int
)

data class BookMeta(
    val id: Int,
    val nameId: String,
    val nameBatak: String,
    val testament: String,
    val chapters: Int,
    val aliases: List<String> = emptyList()
)
