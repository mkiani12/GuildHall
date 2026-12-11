package com.example.games.hearts.ui

import com.example.games.hearts.model.HeartsDifficulty
import com.example.games.hearts.model.HeartsMoonResolution
import com.example.games.hearts.model.HeartsPassDirection
import com.example.games.hearts.model.HeartsPhase
import com.example.games.hearts.model.HeartsSuit

/**
 * Bilingual English & Persian (فارسی) string bundle for Hearts (2–5P).
 */
class HeartsStringBundle(val isPersian: Boolean) {

    val title: String get() = if (isPersian) "دل (هارتس)" else "Hearts"
    val shortTitle: String get() = if (isPersian) "هارتس" else "Hearts"
    val scoreboard: String get() = if (isPersian) "جدول امتیازات" else "Scoreboard"
    val pastRounds: String get() = if (isPersian) "دورهای گذشته" else "Past Rounds"
    val standings: String get() = if (isPersian) "رده‌بندی" else "Standings"
    val close: String get() = if (isPersian) "بستن" else "Close"
    val rulesTitle: String get() = if (isPersian) "قوانین رسمی هارتس (دل)" else "Official Hearts Rules"

    val heartsBroken: String get() = if (isPersian) "دل شکست!" else "Hearts Broken"
    val heartsIntact: String get() = if (isPersian) "دل بسته" else "Hearts Closed"
    val queenOfSpades: String get() = if (isPersian) "بی‌بی پیک (۱۳+)" else "Queen of Spades (+13)"
    val jackOfDiamonds: String get() = if (isPersian) "سرباز خشت (۱۰−)" else "Jack of Diamonds (-10)"
    val shootTheMoon: String get() = if (isPersian) "تسخیر ماه!" else "Shoot the Moon!"
    val tieBreaker: String get() = if (isPersian) "دست سرنوشت‌ساز تساوی!" else "Tie-Breaker Hand!"

    val passCardsButton: String get() = if (isPersian) "ارسال ۳ کارت" else "Pass 3 Cards"
    val passWaiting: String get() = if (isPersian) "منتظر پاس بقیه بازیکنان..." else "Waiting for other players to pass..."
    val clearSelection: String get() = if (isPersian) "پاک کردن" else "Clear"
    val playCard: String get() = if (isPersian) "بازی کن" else "Play Card"

    val moonAddRivalsTitle: String get() = if (isPersian) "۲۶+ برای رقبا" else "+26 to All Rivals"
    val moonAddRivalsSub: String get() = if (isPersian) "خودت ۰ · همه رقبا ۲۶+ امتیاز" else "You get 0 · Every rival gets +26"
    val moonSubSelfTitle: String get() = if (isPersian) "۲۶− از خودت" else "-26 to Yourself"
    val moonSubSelfSub: String get() = if (isPersian) "۲۶ امتیاز از مجموع خودت کم کن" else "Subtract 26 from your total score"

    val drawStockLabel: String get() = if (isPersian) "دسته کشیدنی" else "Draw Stock"
    val lowestScoreWins: String get() = if (isPersian) "کمترین امتیاز برنده است" else "Lowest score wins"
    val dealNextHand: String get() = if (isPersian) "پخش دست بعدی" else "Deal Next Hand"
    val waitingForHost: String get() = if (isPersian) "منتظر میزبان برای پخش دست بعدی..." else "Waiting for host to deal next hand..."

    fun digits(value: Int): String {
        val raw = value.toString()
        if (!isPersian) return raw
        val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        return buildString(raw.length) {
            for (ch in raw) {
                when (ch) {
                    in '0'..'9' -> append(persianDigits[ch - '0'])
                    '-' -> append('−')
                    else -> append(ch)
                }
            }
        }
    }

    fun signedPoints(delta: Int): String = when {
        delta > 0 -> "+${digits(delta)}"
        delta < 0 -> digits(delta)
        else -> digits(0)
    }

    fun passLabel(direction: HeartsPassDirection): String =
        if (isPersian) direction.titleFa else direction.titleEn

    fun passInstruction(direction: HeartsPassDirection, selectedCount: Int): String = if (isPersian) {
        "${direction.arrow} ${direction.titleFa} · ${digits(selectedCount)} از ۳ کارت انتخاب شده"
    } else {
        "${direction.arrow} ${direction.titleEn} · Select 3 cards ($selectedCount/3)"
    }

    fun phaseLabel(phase: HeartsPhase): String = when (phase) {
        HeartsPhase.PASSING -> if (isPersian) "پاس دادن ۳ کارت" else "Passing 3 Cards"
        HeartsPhase.PLAYING -> if (isPersian) "بازی دست‌ها" else "Trick Play"
        HeartsPhase.MOON_DECISION -> if (isPersian) "انتخاب تسخیر ماه" else "Shoot the Moon!"
        HeartsPhase.HAND_SUMMARY -> if (isPersian) "پایان دست" else "Hand Summary"
        HeartsPhase.MATCH_OVER -> if (isPersian) "پایان بازی" else "Match Complete"
    }

    fun difficultyLabel(difficulty: HeartsDifficulty): String =
        if (isPersian) difficulty.labelFa else difficulty.labelEn

    fun suitName(suit: HeartsSuit): String =
        if (isPersian) suit.nameFa else suit.nameEn

    fun moonResolutionLabel(resolution: HeartsMoonResolution): String = when (resolution) {
        HeartsMoonResolution.NONE -> ""
        HeartsMoonResolution.ADD_TO_RIVALS -> if (isPersian) "تسخیر ماه (+۲۶ رقبا)" else "Shot Moon (+26 Rivals)"
        HeartsMoonResolution.SUBTRACT_FROM_SELF -> if (isPersian) "تسخیر ماه (−۲۶ خودی)" else "Shot Moon (-26 Self)"
    }
}
