package com.example.games.hokm.ui

import com.example.games.hokm.model.HokmHandOutcome
import com.example.games.hokm.model.HokmPhase
import com.example.games.hokm.model.HokmTrumpMode

/**
 * Bilingual EN / FA string bundle for Hokm (حُکم).
 */
class HokmStringBundle(val isPersian: Boolean) {
    val title: String get() = if (isPersian) "حُکم" else "Hokm"
    val subtitle: String get() = if (isPersian) "بازی کارتی چهارنفره ایرانی · کُت و بام" else "Classic 4-Player Persian Trump · Kot & Baam"
    val scoreboard: String get() = if (isPersian) "جدول امتیازات" else "Scoreboard"
    val lastTrick: String get() = if (isPersian) "دست قبلی" else "Last Trick"
    val pastRounds: String get() = if (isPersian) "تاریخچه دورها" else "Past Rounds"
    val teamA: String get() = if (isPersian) "تیم ۱ (شما و یار)" else "Team A (South & North)"
    val teamB: String get() = if (isPersian) "تیم ۲ (حریفان)" else "Team B (East & West)"
    val teamAShort: String get() = if (isPersian) "تیم ۱" else "Team A"
    val teamBShort: String get() = if (isPersian) "تیم ۲" else "Team B"
    val hakem: String get() = if (isPersian) "حاکم" else "Hakem"
    val partner: String get() = if (isPersian) "یار" else "Partner"
    val bot: String get() = if (isPersian) "ربات" else "Bot"

    fun digits(value: Int): String {
        if (!isPersian) return value.toString()
        return value.toString().map { ch ->
            when (ch) {
                '0' -> '۰'; '1' -> '۱'; '2' -> '۲'; '3' -> '۳'; '4' -> '۴'
                '5' -> '۵'; '6' -> '۶'; '7' -> '۷'; '8' -> '۸'; '9' -> '۹'
                else -> ch
            }
        }.joinToString("")
    }

    fun phaseLabel(phase: HokmPhase): String = when (phase) {
        HokmPhase.HAKEM_SELECTION -> if (isPersian) "قرعه حاکم (تک)" else "Ace Draw · Hakem"
        HokmPhase.TRUMP_SELECTION -> if (isPersian) "اعلام خال حکم" else "Declare Hokm"
        HokmPhase.PLAYING -> if (isPersian) "جریان دست" else "Trick Play"
        HokmPhase.BAAM_DECISION -> if (isPersian) "تصمیم کُت یا بام (۷–۰)" else "Kot vs Baam (7–0)"
        HokmPhase.HAND_SUMMARY -> if (isPersian) "خلاصه دست" else "Hand Summary"
        HokmPhase.MATCH_OVER -> if (isPersian) "پایان بازی" else "Match Complete"
    }

    fun trumpLabel(mode: HokmTrumpMode?): String {
        if (mode == null) return if (isPersian) "در انتظار حکم" else "No Hokm Yet"
        return if (isPersian) "${mode.symbol} ${mode.titleFa}" else "${mode.symbol} ${mode.titleEn}"
    }

    fun outcomeTitle(outcome: HokmHandOutcome): String = when (outcome) {
        HokmHandOutcome.NORMAL -> if (isPersian) "برد عادی (+۱)" else "Hand Won (+1)"
        HokmHandOutcome.KOT -> if (isPersian) "کُت! (+۲ امتیاز)" else "KOT! (+2 pts)"
        HokmHandOutcome.HAKEM_KOTI -> if (isPersian) "حاکم کُتی! (+۳ امتیاز)" else "HAKEM KOTI! (+3 pts)"
        HokmHandOutcome.BAAM -> if (isPersian) "بام ۱۳–۰! پیروزی قطعی!" else "BAAM 13–0! Instant Win!"
        HokmHandOutcome.PAR_BAAM -> if (isPersian) "پَربام ۱۳–۰! پیروزی افسانه‌ای!" else "PAR-BAAM 13–0! Legendary Win!"
        HokmHandOutcome.FAILED_BAAM -> if (isPersian) "بام شکست (+۱ امتیاز)" else "Baam Broken (+1 pt)"
    }

    fun teamName(teamId: Int): String = if (teamId == 0) teamAShort else teamBShort
}
