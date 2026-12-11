package com.example.games.shelem.model

/**
 * Names used for Shelem bot seats.
 *
 * The table is Persian, so bots are named after Persian characters and people in
 * every UI language rather than "Bot 1..5". Slots cycle deterministically so the
 * same seat keeps the same name across re-deals and reconnects.
 */
object ShelemBotNames {
    val all: List<String> = listOf(
        "آرش",
        "نیلوفر",
        "کاوه",
        "شیرین",
        "رستم",
        "سهراب",
        "پارسا",
        "درسا",
        "آوا",
        "بابک",
        "مهسا",
        "کیان",
    )

    fun forSlot(slot: Int): String {
        val size = all.size
        return all[((slot % size) + size) % size]
    }
}
