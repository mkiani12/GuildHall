package com.example.core.profile

/**
 * Global player naming utilities shared across all GuildHall games.
 * Ensures duplicate player names in any lobby (Pass-and-Play, Nearby, Online)
 * receive clear sequential numbering (e.g., "Ali 1", "Ali 2") while unique names stay untouched.
 */
object PlayerNameUtils {

    fun <T> deduplicateNames(
        items: List<T>,
        nameSelector: (T) -> String,
        fallbackPrefix: String = "Player",
        updater: (T, String) -> T,
    ): List<T> {
        val cleaned = items.mapIndexed { idx, item ->
            nameSelector(item).trim().ifBlank { "$fallbackPrefix ${idx + 1}" }
        }
        val counts = cleaned.groupingBy { it.lowercase() }.eachCount()
        val seen = mutableMapOf<String, Int>()
        return items.mapIndexed { idx, item ->
            val base = cleaned[idx]
            val key = base.lowercase()
            val finalName = if ((counts[key] ?: 0) > 1) {
                val seq = (seen[key] ?: 0) + 1
                seen[key] = seq
                "$base $seq"
            } else {
                base
            }
            updater(item, finalName)
        }
    }
}
