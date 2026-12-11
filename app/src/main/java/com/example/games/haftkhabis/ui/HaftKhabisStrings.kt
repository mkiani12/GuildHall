package com.example.games.haftkhabis.ui

import com.example.games.haftkhabis.model.HaftKhabisDifficulty
import com.example.games.haftkhabis.model.HaftKhabisMatchMode
import com.example.games.haftkhabis.model.HaftKhabisPhase
import com.example.games.haftkhabis.model.HaftKhabisSuit

/**
 * Bilingual English / Persian (FA) copy bundle for Haft Khabis (هفت خبیث).
 */
class HaftKhabisStringBundle(val isPersian: Boolean) {

    val title: String get() = if (isPersian) "هفت خبیث" else "Haft Khabis"
    val rulesTitle: String get() = if (isPersian) "قوانین رسمی هفت خبیث" else "Haft Khabis Rules Codex"
    val scoreboard: String get() = if (isPersian) "جدول امتیازات" else "Scoreboard"
    val standings: String get() = if (isPersian) "رده‌بندی" else "Standings"
    val pastRounds: String get() = if (isPersian) "دورهای گذشته" else "Past Rounds"
    val close: String get() = if (isPersian) "بستن" else "Close"
    val playCard: String get() = if (isPersian) "بازی کارت" else "Play Card"
    val drawCard: String get() = if (isPersian) "کشیدن کارت" else "Draw Card"
    val passTurn: String get() = if (isPersian) "رد کردن نوبت" else "Pass Turn"
    val endBonus: String get() = if (isPersian) "پایان جایزه ۸" else "End 8 Bonus"
    val nextRound: String get() = if (isPersian) "شروع دور بعدی" else "Deal Next Round"
    val waitingForHost: String get() = if (isPersian) "در انتظار میزبان برای دور بعد..." else "Waiting for host to deal next round..."
    val takKartButton: String get() = if (isPersian) "تک‌کارت!" else "Last Card!"
    val takKartArmed: String get() = if (isPersian) "تک‌کارت آماده ✓" else "Last Card Ready ✓"
    val catchButton: String get() = if (isPersian) "مچ‌گیری! (+۲)" else "Catch! (+2)"
    val clockwiseLabel: String get() = if (isPersian) "ساعت‌گرد ↻" else "Clockwise ↻"
    val counterClockwiseLabel: String get() = if (isPersian) "پادساعت‌گرد ↺" else "Reversed ↺"
    val stockLabel: String get() = if (isPersian) "دسته" else "Stock"
    val lowestPointsWins: String get() = if (isPersian) "کمترین جریمه برنده" else "Lowest Penalty Wins"

    fun digits(value: Int): String {
        val raw = value.toString()
        if (!isPersian) return raw
        val fa = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        return buildString(raw.length) {
            raw.forEach { ch ->
                if (ch in '0'..'9') append(fa[ch - '0']) else append(ch)
            }
        }
    }

    fun suitName(suit: HaftKhabisSuit): String = if (isPersian) suit.titleFa else suit.titleEn

    fun difficultyLabel(diff: HaftKhabisDifficulty): String = when (diff) {
        HaftKhabisDifficulty.EASY -> if (isPersian) "آسان" else "Easy"
        HaftKhabisDifficulty.MEDIUM -> if (isPersian) "متوسط" else "Medium"
        HaftKhabisDifficulty.HARD -> if (isPersian) "حرفه‌ای" else "Hard"
    }

    fun matchModeLabel(mode: HaftKhabisMatchMode): String = when (mode) {
        HaftKhabisMatchMode.SINGLE_ROUND -> if (isPersian) "تک‌دور سریع" else "Single Round"
        HaftKhabisMatchMode.POINTS_100 -> if (isPersian) "امتیازی (۱۰۰)" else "Points (100)"
        HaftKhabisMatchMode.POINTS_200 -> if (isPersian) "امتیازی (۲۰۰)" else "Points (200)"
    }

    fun phaseLabel(phase: HaftKhabisPhase): String = when (phase) {
        HaftKhabisPhase.PLAYING -> if (isPersian) "در حال بازی" else "Playing"
        HaftKhabisPhase.CHOOSE_SUIT -> if (isPersian) "انتخاب خال سرباز" else "Choose Jack Suit"
        HaftKhabisPhase.CHOOSE_TARGET -> if (isPersian) "انتخاب هدف کارت ۲" else "Pick Target for 2"
        HaftKhabisPhase.ROUND_SUMMARY -> if (isPersian) "پایان دور" else "Round Summary"
        HaftKhabisPhase.MATCH_OVER -> if (isPersian) "پایان مسابقه" else "Match Complete"
    }

    fun drawPenaltyLabel(count: Int): String = if (isPersian) {
        "کشیدن +${digits(count)} جریمه هفت خبیث"
    } else {
        "Draw +$count Evil 7 Penalty"
    }
}
