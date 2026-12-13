package com.example.games.shelem.model

/**
 * Bilingual names used for Shelem bot seats.
 *
 * Bots use Persian-culture names rendered in Latin script when the UI is in
 * English and in Persian script when the UI is in Persian. Slots cycle
 * deterministically so the same seat keeps the same name across re-deals and
 * reconnects.
 */
object ShelemBotNames {
    data class Entry(
        val en: String,
        val fa: String,
    )

    val entries: List<Entry> = listOf(
        Entry(en = "Arash", fa = "آرش"),
        Entry(en = "Niloofar", fa = "نیلوفر"),
        Entry(en = "Kaveh", fa = "کاوه"),
        Entry(en = "Shirin", fa = "شیرین"),
        Entry(en = "Rostam", fa = "رستم"),
        Entry(en = "Sohrab", fa = "سهراب"),
        Entry(en = "Parsa", fa = "پارسا"),
        Entry(en = "Dorsa", fa = "درسا"),
        Entry(en = "Ava", fa = "آوا"),
        Entry(en = "Babak", fa = "بابک"),
        Entry(en = "Mahsa", fa = "مهسا"),
        Entry(en = "Kian", fa = "کیان"),
    )

    val all: List<String> = entries.map { it.en }

    val allPersian: List<String> = entries.map { it.fa }

    fun forSlot(slot: Int, isPersian: Boolean = false): String {
        val size = entries.size
        val entry = entries[((slot % size) + size) % size]
        return if (isPersian) entry.fa else entry.en
    }

    /**
     * Localizes a known bot name to match the active UI language while leaving
     * custom human player names untouched.
     */
    fun displayName(rawName: String, isPersian: Boolean): String {
        val trimmed = rawName.trim()
        val match = entries.firstOrNull {
            it.en.equals(trimmed, ignoreCase = true) || it.fa == trimmed
        } ?: return rawName
        return if (isPersian) match.fa else match.en
    }
}
