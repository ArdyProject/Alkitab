package com.alkitab.ardy.data

import android.content.Context

class PreferencesStore(context: Context) {

    private val prefs = context.getSharedPreferences("alkitab_ardy_prefs", Context.MODE_PRIVATE)

    // Auto-Resume aktivitas terakhir saat app dibuka kembali
    var lastTabRoute: String
        get() = prefs.getString("last_tab_route", "READER") ?: "READER"
        set(value) = prefs.edit().putString("last_tab_route", value).apply()

    var lastTranslation: String
        get() = prefs.getString("last_translation", "TB") ?: "TB"
        set(value) = prefs.edit().putString("last_translation", value).apply()

    var lastBookId: Int
        get() = prefs.getInt("last_book_id", 43) // Yohanes
        set(value) = prefs.edit().putInt("last_book_id", value).apply()

    var lastChapter: Int
        get() = prefs.getInt("last_chapter", 1)
        set(value) = prefs.edit().putInt("last_chapter", value).apply()

    var lastVerse: Int
        get() = prefs.getInt("last_verse", 1)
        set(value) = prefs.edit().putInt("last_verse", value).apply()

    // Penanda cepat 1-klik: Terakhir Dibaca agar tidak lupa
    var lastMarkedBookId: Int
        get() = prefs.getInt("last_marked_book_id", 43)
        set(value) = prefs.edit().putInt("last_marked_book_id", value).apply()

    var lastMarkedChapter: Int
        get() = prefs.getInt("last_marked_chapter", 5)
        set(value) = prefs.edit().putInt("last_marked_chapter", value).apply()

    var lastMarkedVerse: Int
        get() = prefs.getInt("last_marked_verse", 5)
        set(value) = prefs.edit().putInt("last_marked_verse", value).apply()

    var lastMarkedTranslation: String
        get() = prefs.getString("last_marked_translation", "TB") ?: "TB"
        set(value) = prefs.edit().putString("last_marked_translation", value).apply()

    // Ukuran Font (diatur via gesture 2 jari)
    var fontSizeSp: Float
        get() = prefs.getFloat("font_size_sp", 18f)
        set(value) = prefs.edit().putFloat("font_size_sp", value.coerceIn(12f, 38f)).apply()

    // Custom Tema: Background, Warna Teks, Warna Teks/Garis yang Ditandai
    var bgColorHex: Long
        get() = prefs.getLong("bg_color_hex", 0xFFFAF6EEL)
        set(value) = prefs.edit().putLong("bg_color_hex", value).apply()

    var textColorHex: Long
        get() = prefs.getLong("text_color_hex", 0xFF1C1917L)
        set(value) = prefs.edit().putLong("text_color_hex", value).apply()

    var highlightColorHex: Long
        get() = prefs.getLong("highlight_color_hex", 0xFFD97706L)
        set(value) = prefs.edit().putLong("highlight_color_hex", value).apply()

    // Tutorial interaktif pertama kali buka
    var tutorialCompleted: Boolean
        get() = prefs.getBoolean("tutorial_completed", false)
        set(value) = prefs.edit().putBoolean("tutorial_completed", value).apply()

    // Setelan Pengingat Baca Alkitab
    var reminderEnabled: Boolean
        get() = prefs.getBoolean("reminder_enabled", false)
        set(value) = prefs.edit().putBoolean("reminder_enabled", value).apply()

    var reminderHour: Int
        get() = prefs.getInt("reminder_hour", 6)
        set(value) = prefs.edit().putInt("reminder_hour", value).apply()

    var reminderMinute: Int
        get() = prefs.getInt("reminder_minute", 0)
        set(value) = prefs.edit().putInt("reminder_minute", value).apply()

    var reminderMessage: String
        get() = prefs.getString("reminder_message", "Saatnya saat teduh & membaca Firman Tuhan hari ini.")
            ?: "Saatnya saat teduh & membaca Firman Tuhan hari ini."
        set(value) = prefs.edit().putString("reminder_message", value).apply()
}
