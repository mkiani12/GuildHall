package com.example.games.shelem

import com.example.games.shelem.model.ShelemBotNames
import com.example.games.shelem.ui.ShelemStringBundle
import org.junit.Assert.assertEquals
import org.junit.Test

class ShelemBotNamesTest {

    @Test
    fun forSlotReturnsLatinInEnglishAndPersianScriptInPersian() {
        assertEquals("Arash", ShelemBotNames.forSlot(0, isPersian = false))
        assertEquals("آرش", ShelemBotNames.forSlot(0, isPersian = true))
        assertEquals("Niloofar", ShelemBotNames.forSlot(1, isPersian = false))
        assertEquals("نیلوفر", ShelemBotNames.forSlot(1, isPersian = true))
        // Wraps deterministically for negative or large slots.
        assertEquals(ShelemBotNames.forSlot(0, isPersian = false), ShelemBotNames.forSlot(12, isPersian = false))
        assertEquals(ShelemBotNames.forSlot(11, isPersian = true), ShelemBotNames.forSlot(-1, isPersian = true))
    }

    @Test
    fun displayNameTranslatesKnownBotsAndPreservesCustomHumanNames() {
        val en = ShelemStringBundle(isPersian = false)
        val fa = ShelemStringBundle(isPersian = true)

        assertEquals("Kaveh", en.seatName("کاوه"))
        assertEquals("کاوه", fa.seatName("Kaveh"))
        assertEquals("Shirin", en.seatName("Shirin"))
        assertEquals("شیرین", fa.seatName("شیرین"))

        // Custom human player names remain untouched in both languages.
        assertEquals("Sara", en.seatName("Sara"))
        assertEquals("Sara", fa.seatName("Sara"))
        assertEquals("رضا", en.seatName("رضا"))
        assertEquals("رضا", fa.seatName("رضا"))
    }
}
