package com.example.games.mars.ui

import com.example.games.mars.model.MarsAward
import com.example.games.mars.model.MarsMilestone
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsStandardProject
import com.example.games.mars.model.MarsTag

/**
 * Complete bilingual English & Persian (RTL) copy bundle for Terraforming Mars.
 */
class MarsStringBundle(val isPersian: Boolean) {

    val title: String get() = if (isPersian) "زمینی‌سازی مریخ" else "Terraforming Mars"
    val subtitle: String get() = if (isPersian) "اطلس تارسیس · عصر شرکت‌ها" else "Tharsis Atlas · Corporate Era"
    val genShort: String get() = if (isPersian) "نسل" else "GEN"
    val soloLabel: String get() = if (isPersian) "تک‌نفره ۱۴ نسل" else "14-Gen Solo"
    val multiplayerLabel: String get() = if (isPersian) "چندنفره ۲–۵ نفر" else "2–5 Players"
    val corporateEraLabel: String get() = if (isPersian) "عصر شرکت‌ها (۲۰۸ کارت)" else "Corporate Era (208 Cards)"
    val standardRulesLabel: String get() = if (isPersian) "قوانین استاندارد (۱۳۷ کارت)" else "Standard (137 Cards)"
    val draftToggleLabel: String get() = if (isPersian) "درفت پژوهش (از نسل ۲)" else "Research Draft (Gen 2+)"
    val launchMissionBtn: String get() = if (isPersian) "آغاز ماموریت مریخ" else "Launch Martian Mission"

    // Command Dock Tabs
    val tabHand: String get() = if (isPersian) "دست" else "Hand"
    val tabTableau: String get() = if (isPersian) "اقدام‌ها" else "Actions"
    val tabProjects: String get() = if (isPersian) "پروژه‌ها" else "Projects"
    val tabMilestones: String get() = if (isPersian) "افتخارات" else "Awards"

    // Action Bar Controls
    val endTurnLabel: String get() = if (isPersian) "پایان نوبت" else "End Turn"
    val passGenLabel: String get() = if (isPersian) "عبور از نسل" else "Pass Gen"
    val finishGreeneryLabel: String get() = if (isPersian) "پایان فضای سبز" else "Done Greenery"
    val convertPlantsLabel: String get() = if (isPersian) "تبدیل به فضای سبز" else "Plants → Greenery"
    val convertHeatLabel: String get() = if (isPersian) "۸ گرما → ۲°C+" else "8 Heat → +2°C"
    val playCardBtn: String get() = if (isPersian) "اجرای پروژه" else "Play Project"
    val confirmPaymentBtn: String get() = if (isPersian) "تایید پرداخت" else "Confirm Payment"
    val cancelBtn: String get() = if (isPersian) "لغو" else "Cancel"
    val skipBtn: String get() = if (isPersian) "رد کردن" else "Skip"
    val confirmSelectionBtn: String get() = if (isPersian) "تایید انتخاب" else "Confirm Selection"
    val pickDraftCardBtn: String get() = if (isPersian) "انتخاب و ارسال بقیه" else "Draft Selected Card"
    val readyHandoverBtn: String get() = if (isPersian) "آماده‌ام — نمایش کنترل‌ها" else "Ready — Reveal Console"

    // Setup / Draft Headers
    val corpSelectTitle: String get() = if (isPersian) "انتخاب شرکت و کارت‌های اولیه" else "Corporation & Initial Research"
    val corpSelectSubtitle: String get() = if (isPersian) "۱ شرکت انتخاب کنید و کارت‌های دلخواه را با ۳ M€ بخرید" else "Choose 1 Corporation and keep any starting projects (3 M€ each)"
    val draftTitle: String get() = if (isPersian) "درفت پژوهش" else "Research Draft"
    val researchBuyTitle: String get() = if (isPersian) "خرید پروژه‌های پژوهش" else "Research Phase — Buy Projects"

    // Panels & Sheets
    val rulesTitle: String get() = if (isPersian) "راهنمای کامل زمینی‌سازی مریخ" else "Terraforming Mars Codex"
    val logTitle: String get() = if (isPersian) "گزارش تله‌متری ماموریت" else "Mission Telemetry Log"
    val rivalsTitle: String get() = if (isPersian) "شرکت‌های رقیب" else "Rival Megacorporations"
    val victoryTitle: String get() = if (isPersian) "زمینی‌سازی مریخ تکمیل شد!" else "Mars Terraforming Complete!"
    val soloDefeatTitle: String get() = if (isPersian) "پایان نسل ۱۴ — ماموریت ناتمام" else "Gen 14 Reached — Mission Incomplete"
    val playAgainBtn: String get() = if (isPersian) "ماموریت جدید" else "New Mission"
    val exitHubBtn: String get() = if (isPersian) "بازگشت به گیلدهال" else "Return to GuildHall"

    fun phaseLabel(phase: MarsPhase): String = when (phase) {
        MarsPhase.MARS_CORP_SELECT -> if (isPersian) "انتخاب شرکت" else "Corp Setup"
        MarsPhase.MARS_RESEARCH_DRAFT -> if (isPersian) "درفت کارت" else "Drafting"
        MarsPhase.MARS_RESEARCH_BUY -> if (isPersian) "خرید پژوهش" else "Research Buy"
        MarsPhase.MARS_ACTION -> if (isPersian) "فاز اقدام" else "Action Phase"
        MarsPhase.MARS_PRODUCTION -> if (isPersian) "تولید منابع" else "Production"
        MarsPhase.MARS_FINAL_GREENERY -> if (isPersian) "فضای سبز پایانی" else "Final Greeneries"
        MarsPhase.MARS_GAME_OVER -> if (isPersian) "پایان بازی" else "Complete"
    }

    fun milestoneTitle(m: MarsMilestone): String = when (m) {
        MarsMilestone.TERRAFORMER -> if (isPersian) "زمینی‌ساز (۳۵ TR)" else "Terraformer (35 TR)"
        MarsMilestone.MAYOR -> if (isPersian) "شهردار (۳ شهر)" else "Mayor (3 Cities)"
        MarsMilestone.GARDENER -> if (isPersian) "باغبان (۳ فضای سبز)" else "Gardener (3 Greeneries)"
        MarsMilestone.BUILDER -> if (isPersian) "سازنده (۸ ساختمان)" else "Builder (8 Building)"
        MarsMilestone.PLANNER -> if (isPersian) "برنامه‌ریز (۱۶ کارت)" else "Planner (16 in Hand)"
    }

    fun awardTitle(a: MarsAward): String = when (a) {
        MarsAward.LANDLORD -> if (isPersian) "مالک (بیشترین کاشی)" else "Landlord (Most Tiles)"
        MarsAward.BANKER -> if (isPersian) "بانکدار (تولید M€)" else "Banker (M€ Prod)"
        MarsAward.SCIENTIST -> if (isPersian) "دانشمند (نشان علم)" else "Scientist (Science)"
        MarsAward.THERMALIST -> if (isPersian) "حرارت‌گر (ذخیره گرما)" else "Thermalist (Heat)"
        MarsAward.MINER -> if (isPersian) "معدن‌کار (فولاد+تیتانیوم)" else "Miner (Steel+Ti)"
    }

    fun standardProjectTitle(p: MarsStandardProject): String = when (p) {
        MarsStandardProject.SELL_PATENTS -> if (isPersian) "فروش اختراع" else "Sell Patents"
        MarsStandardProject.POWER_PLANT -> if (isPersian) "نیروگاه (+۱ انرژی)" else "Power Plant (+1 En Prod)"
        MarsStandardProject.ASTEROID -> if (isPersian) "سیارک (+۲°C دما)" else "Asteroid (+2°C Temp)"
        MarsStandardProject.AQUIFER -> if (isPersian) "سفره آب (۱ اقیانوس)" else "Aquifer (Place Ocean)"
        MarsStandardProject.GREENERY -> if (isPersian) "فضای سبز (+۱٪ اکسیژن)" else "Greenery (+1% O₂)"
        MarsStandardProject.CITY -> if (isPersian) "شهر (+۱ تولید M€)" else "City (+1 M€ Prod)"
    }

    fun tagLabel(tag: MarsTag): String = when (tag) {
        MarsTag.BUILDING -> if (isPersian) "ساختمان" else "Building"
        MarsTag.SPACE -> if (isPersian) "فضا" else "Space"
        MarsTag.SCIENCE -> if (isPersian) "علم" else "Science"
        MarsTag.POWER -> if (isPersian) "نیرو" else "Power"
        MarsTag.EARTH -> if (isPersian) "زمین" else "Earth"
        MarsTag.JOVIAN -> if (isPersian) "مشتری" else "Jovian"
        MarsTag.PLANT -> if (isPersian) "گیاه" else "Plant"
        MarsTag.MICROBE -> if (isPersian) "میکروب" else "Microbe"
        MarsTag.ANIMAL -> if (isPersian) "حیوان" else "Animal"
        MarsTag.CITY -> if (isPersian) "شهر" else "City"
        MarsTag.EVENT -> if (isPersian) "رویداد" else "Event"
    }
}
