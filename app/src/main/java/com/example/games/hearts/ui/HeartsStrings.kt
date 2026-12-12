package com.example.games.hearts.ui

import com.example.games.hearts.model.HeartsDifficulty
import com.example.games.hearts.model.HeartsMatchState
import com.example.games.hearts.model.HeartsMoonResolution
import com.example.games.hearts.model.HeartsPassDirection
import com.example.games.hearts.model.HeartsPhase
import com.example.games.hearts.model.HeartsSuit
import com.example.games.hearts.model.HeartsVariant

/**
 * Bilingual English & Persian (فارسی) string bundle for Classic (2–5P) and Cancelling (4–10P) Hearts.
 */
class HeartsStringBundle(val isPersian: Boolean) {

    val title: String get() = if (isPersian) "دل (هارتس)" else "Hearts"
    val shortTitle: String get() = if (isPersian) "هارتس" else "Hearts"
    val scoreboard: String get() = if (isPersian) "جدول امتیازات" else "Scoreboard"
    val pastRounds: String get() = if (isPersian) "دورهای گذشته" else "Past Rounds"
    val standings: String get() = if (isPersian) "رده‌بندی" else "Standings"
    val close: String get() = if (isPersian) "بستن" else "Close"
    val rulesTitle: String get() = if (isPersian) "قوانین رسمی هارتس و هارتس حذفی" else "Official Hearts & Cancelling Rules"

    val heartsBroken: String get() = if (isPersian) "دل شکست!" else "Hearts Broken"
    val heartsIntact: String get() = if (isPersian) "دل بسته" else "Hearts Closed"
    val queenOfSpades: String get() = if (isPersian) "بی‌بی پیک (۱۳+)" else "Queen of Spades (+13)"
    val jackOfDiamonds: String get() = if (isPersian) "سرباز خشت (۱۰−)" else "Jack of Diamonds (-10)"
    val shootTheMoon: String get() = if (isPersian) "تسخیر ماه!" else "Shoot the Moon!"
    val tieBreaker: String get() = if (isPersian) "دست سرنوشت‌ساز تساوی!" else "Tie-Breaker Hand!"
    val trickCancelled: String get() = if (isPersian) "دست حذف شد · ذخیره در بانک!" else "All Cancelled · Held in Kitty!"
    val cancelledBadge: String get() = if (isPersian) "حذف" else "VOID"
    val withheldKittyTitle: String get() = if (isPersian) "بانک معوق" else "Withheld Kitty"
    val passedCardBadge: String get() = if (isPersian) "پاس" else "PASS"
    val leadBadge: String get() = if (isPersian) "شروع" else "LEAD"
    val winnerBadge: String get() = if (isPersian) "برنده" else "WIN"
    val lastTrickButtonLabel: String get() = if (isPersian) "دست قبلی" else "Last Trick"

    val passCardsButton: String get() = passCardsButtonFor(HeartsMatchState.PASS_CARD_COUNT)
    val passWaiting: String get() = if (isPersian) "منتظر پاس بقیه بازیکنان..." else "Waiting for other players to pass..."
    val clearSelection: String get() = if (isPersian) "پاک کردن" else "Clear"
    val playCard: String get() = if (isPersian) "بازی کن" else "Play Card"

    fun passCardsButtonFor(count: Int): String =
        if (isPersian) "ارسال ${digits(count)} کارت" else "Pass $count Cards"

    fun passRecipientLabel(direction: HeartsPassDirection, recipientName: String?): String {
        val target = recipientName?.takeIf { it.isNotBlank() }
        return if (isPersian) {
            if (target != null) "${direction.arrow} ${direction.titleFa} ← $target" else "${direction.arrow} ${direction.titleFa}"
        } else {
            if (target != null) "${direction.arrow} ${direction.titleEn} → $target" else "${direction.arrow} ${direction.titleEn}"
        }
    }

    val moonAddRivalsTitle: String get() = moonAddRivalsTitleFor(HeartsMatchState.MOON_POINTS)
    val moonAddRivalsSub: String get() = moonAddRivalsSubFor(HeartsMatchState.MOON_POINTS)
    val moonSubSelfTitle: String get() = moonSubSelfTitleFor(HeartsMatchState.MOON_POINTS)
    val moonSubSelfSub: String get() = moonSubSelfSubFor(HeartsMatchState.MOON_POINTS)

    fun moonAddRivalsTitleFor(points: Int): String =
        if (isPersian) "${digits(points)}+ برای رقبا" else "+$points to All Rivals"

    fun moonAddRivalsSubFor(points: Int): String =
        if (isPersian) "خودت ۰ · همه رقبا ${digits(points)}+ امتیاز" else "You get 0 · Every rival gets +$points"

    fun moonSubSelfTitleFor(points: Int): String =
        if (isPersian) "${digits(points)}− از خودت" else "-$points to Yourself"

    fun moonSubSelfSubFor(points: Int): String =
        if (isPersian) "${digits(points)} امتیاز از مجموع خودت کم کن" else "Subtract $points from your total score"

    val drawStockLabel: String get() = if (isPersian) "دسته کشیدنی" else "Draw Stock"
    val lowestScoreWins: String get() = if (isPersian) "کمترین امتیاز برنده است" else "Lowest score wins"
    val dealNextHand: String get() = if (isPersian) "پخش دست بعدی" else "Deal Next Hand"
    val waitingForHost: String get() = if (isPersian) "منتظر میزبان برای پخش دست بعدی..." else "Waiting for host to deal next hand..."

    fun variantLabel(variant: HeartsVariant): String =
        if (isPersian) variant.labelFa else variant.labelEn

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

    fun passInstruction(
        direction: HeartsPassDirection,
        selectedCount: Int,
        requiredCount: Int = HeartsMatchState.PASS_CARD_COUNT,
    ): String = if (isPersian) {
        "${direction.arrow} ${direction.titleFa} · ${digits(selectedCount)} از ${digits(requiredCount)} کارت انتخاب شده"
    } else {
        "${direction.arrow} ${direction.titleEn} · Select $requiredCount cards ($selectedCount/$requiredCount)"
    }

    fun phaseLabel(
        phase: HeartsPhase,
        passCardCount: Int = HeartsMatchState.PASS_CARD_COUNT,
    ): String = when (phase) {
        HeartsPhase.PASSING -> if (isPersian) "پاس دادن ${digits(passCardCount)} کارت" else "Passing $passCardCount Cards"
        HeartsPhase.PLAYING -> if (isPersian) "بازی دست‌ها" else "Trick Play"
        HeartsPhase.MOON_DECISION -> if (isPersian) "انتخاب تسخیر ماه" else "Shoot the Moon!"
        HeartsPhase.HAND_SUMMARY -> if (isPersian) "پایان دست" else "Hand Summary"
        HeartsPhase.MATCH_OVER -> if (isPersian) "پایان بازی" else "Match Complete"
    }

    fun difficultyLabel(difficulty: HeartsDifficulty): String =
        if (isPersian) difficulty.labelFa else difficulty.labelEn

    fun suitName(suit: HeartsSuit): String =
        if (isPersian) suit.nameFa else suit.nameEn

    fun moonResolutionLabel(
        resolution: HeartsMoonResolution,
        points: Int = HeartsMatchState.MOON_POINTS,
    ): String = when (resolution) {
        HeartsMoonResolution.NONE -> ""
        HeartsMoonResolution.ADD_TO_RIVALS -> if (isPersian) "تسخیر ماه (+${digits(points)} رقبا)" else "Shot Moon (+$points Rivals)"
        HeartsMoonResolution.SUBTRACT_FROM_SELF -> if (isPersian) "تسخیر ماه (−${digits(points)} خودی)" else "Shot Moon (-$points Self)"
    }
}
