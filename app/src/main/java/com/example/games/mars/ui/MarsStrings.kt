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
    fun soloModeTitle(preludeEnabled: Boolean): String = if (preludeEnabled) {
        if (isPersian) "تک‌نفره ۱۲ نسل" else "12-Gen Solo"
    } else soloLabel
    val multiplayerLabel: String get() = if (isPersian) "چندنفره ۲–۵ نفر" else "2–5 Players"
    val preludeToggleLabel: String get() = if (isPersian) "بسته پیش‌درآمد (Prelude)" else "Prelude Expansion"
    val preludeToggleSubtitle: String get() = if (isPersian) "۳۵ کارت پیش‌درآمد (۲ انتخابی رایگان)، ۵ شرکت جدید و ۷ پروژه" else "35 Preludes (pick 2 free at start), 5 Corps & 7 Projects (12-Gen Solo)"
    val expansionsToggleLabel: String get() = if (isPersian) "کارت‌های تبلیغاتی و الحاقی" else "Promo & Expansion Cards"
    val expansionsToggleSubtitle: String get() = if (isPersian) "۳۶ کارت Promo، ۱۴ کارت مستعمرات، ۷ شرکت جدید و ۵ پیش‌درآمد" else "50 Promo & Colonies projects, 7 Corps (Manutech/Arklight/Viron/Splice...) & 5 Preludes"
    val globalTracksTitle: String get() = if (isPersian) "پایشگرهای جهانی و پاداش‌ها" else "Global Terraforming Tracks"
    val corporateEraLabel: String get() = if (isPersian) "عصر شرکت‌ها (۲۰۸ کارت)" else "Corporate Era (208 Cards)"
    val standardRulesLabel: String get() = if (isPersian) "قوانین استاندارد (۱۳۷ کارت)" else "Standard (137 Cards)"
    val draftToggleLabel: String get() = if (isPersian) "درفت پژوهش (از نسل ۲)" else "Research Draft (Gen 2+)"
    val launchMissionBtn: String get() = if (isPersian) "آغاز ماموریت مریخ" else "Launch Martian Mission"

    // Command Dock Tabs
    val tabHand: String get() = if (isPersian) "دست" else "Hand"
    val tabTableau: String get() = if (isPersian) "بازی‌شده" else "Played"
    val tabProjects: String get() = if (isPersian) "پروژه‌ها" else "Projects"
    val tabMilestones: String get() = if (isPersian) "افتخارات" else "Awards"

    // Action Bar Controls
    val endTurnLabel: String get() = if (isPersian) "پایان نوبت" else "End Turn"
    val passGenLabel: String get() = if (isPersian) "عبور از نسل" else "Pass Gen"
    val undoAwardBtn: String get() = if (isPersian) "واگرد" else "Undo"
    fun undoAwardBannerTitle(count: Int): String = if (isPersian) {
        "$count افتخار در این نوبت ثبت شد — پیش از پایان نوبت قابل واگرد است"
    } else if (count == 1) {
        "Applied this turn — Undo before ending turn"
    } else {
        "$count applied this turn — Undo before ending turn"
    }
    val actionsExhaustedHint: String get() = if (isPersian) {
        "۲ اقدام انجام شد — واگرد بزنید یا نوبت را پایان دهید"
    } else {
        "2/2 actions used — Undo or tap End Turn"
    }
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
    fun soloDefeatTitle(maxGen: Int = 14): String = if (isPersian) {
        "پایان نسل $maxGen — ماموریت ناتمام"
    } else {
        "Gen $maxGen Reached — Mission Incomplete"
    }
    val playAgainBtn: String get() = if (isPersian) "ماموریت جدید" else "New Mission"
    val exitHubBtn: String get() = if (isPersian) "بازگشت به گیلدهال" else "Return to GuildHall"

    // Turn Phase Tracker (Generation, Research, Action, Production, Solar)
    val phaseTrackResearchShort: String get() = if (isPersian) "پژوهش" else "RESEARCH"
    val phaseTrackActionShort: String get() = if (isPersian) "اقدام" else "ACTION"
    val phaseTrackProductionShort: String get() = if (isPersian) "تولید" else "PROD"
    val phaseTrackSolarShort: String get() = if (isPersian) "خورشید" else "SOLAR"
    val phaseTrackTitle: String get() = if (isPersian) "ردیاب نسل و فازهای مریخ" else "Generation & Phase Tracker"
    val generationLabel: String get() = if (isPersian) "نسل" else "Generation"
    val firstPlayerLabel: String get() = if (isPersian) "بازیکن اول" else "First Player"
    val productionPreviewTitle: String get() = if (isPersian) "پیش‌نمایش درآمد تولید" else "Production Yield Preview"
    val solarCheckTitle: String get() = if (isPersian) "بررسی فاز خورشیدی" else "Solar Phase Terraforming Check"
    val productionPhaseSummary: String get() = if (isPersian) {
        "انرژی باقی‌مانده به گرما تبدیل می‌شود و تمام ۶ منبع بر اساس TR + تولید دریافت می‌شوند."
    } else {
        "Unspent Energy converts to Heat, then collect M€ (TR + Prod) and all 5 resource productions."
    }
    val solarPhaseSummary: String get() = if (isPersian) {
        "بررسی تکمیل دما، اکسیژن و اقیانوس‌ها؛ جابه‌جایی نشانگر بازیکن اول و آغاز نسل بعد."
    } else {
        "Check global Temp, O₂ & Oceans completion, pass First Player token, and advance Generation."
    }
    val productionRolloverBanner: String get() = if (isPersian) {
        "فاز تولید · انرژی → گرما و جمع‌آوری درآمد نسل"
    } else {
        "Production Phase · Energy → Heat & Income Collected"
    }
    val solarRolloverBanner: String get() = if (isPersian) {
        "فاز خورشیدی · بررسی شاخص‌ها و پیشروی نسل"
    } else {
        "Solar Phase · Checking Terraforming & Advancing Gen"
    }

    // Visual Project Card Deck & Parchment Flip Browser
    val deckTitle: String get() = if (isPersian) "دسته کارت‌های پروژه مریخ" else "Martian Project Deck"
    val deckStackLabel: String get() = if (isPersian) "دسته کارت" else "DECK"
    val deckTapToFlipHint: String get() = if (isPersian) {
        "برای ورق زدن لمس کنید یا بکشید · چرخش کاغذی ۳بعدی"
    } else {
        "Tap card or swipe left/right to flip parchment deck"
    }
    val deckDrawPileTab: String get() = if (isPersian) "دسته اصلی" else "Deck"
    val deckDiscardPileTab: String get() = if (isPersian) "دورریخته" else "Discard"
    val deckMyCardsTab: String get() = if (isPersian) "کارت‌های من" else "My Cards"
    val deckOrderNote: String get() = if (isPersian) {
        "ترتیب فهرست (#) — ترتیب بُر زدن پنهان است"
    } else {
        "Catalog order (#) · Shuffled draw order stays hidden"
    }
    val deckFlipCardBtn: String get() = if (isPersian) "پشت/رو" else "Flip"
    val deckPrevBtn: String get() = if (isPersian) "قبلی" else "Prev"
    val deckNextBtn: String get() = if (isPersian) "بعدی" else "Next"
    val deckFilterAll: String get() = if (isPersian) "همه" else "All"
    val deckEmptyDiscard: String get() = if (isPersian) {
        "هنوز هیچ کارتی در دسته دورریخته‌ها نیست."
    } else {
        "No cards in the discard pile yet."
    }
    val deckEmptyMyCards: String get() = if (isPersian) {
        "هنوز کارتی در دست یا بازی شما وجود ندارد."
    } else {
        "No cards in your hand or tableau yet."
    }

    // 3-Detent Command Console Controls (Chinatown-style Peek / Split / Full-Screen)
    val consoleExpandDrawerDesc: String get() = if (isPersian) "باز کردن پنل فرمان" else "Expand command deck"
    val consoleFullScreenLabel: String get() = if (isPersian) "تمام‌صفحه" else "Full screen"
    val consoleSplitViewLabel: String get() = if (isPersian) "نمای دوگانه" else "Split view"
    val consoleFocusMapLabel: String get() = if (isPersian) "تمرکز روی نقشه" else "Focus map"
    val consoleShowToolsLabel: String get() = if (isPersian) "نمایش پنل" else "Show deck"

    // Generation-Grouped Telemetry Logs
    val logAllGenerations: String get() = if (isPersian) "همه نسل‌ها" else "All Gens"
    val logFilterAll: String get() = if (isPersian) "همه" else "All"
    val logFilterCards: String get() = if (isPersian) "کارت‌ها" else "Cards"
    val logFilterOthers: String get() = if (isPersian) "دیگران" else "Others"
    val logNewestFirst: String get() = if (isPersian) "جدیدترین" else "Newest"
    val logOldestFirst: String get() = if (isPersian) "قدیمی‌ترین" else "Oldest"
    val logYouBadge: String get() = if (isPersian) "شما" else "YOU"
    val logRivalBadge: String get() = if (isPersian) "رقیب" else "RIVAL"
    val logPaidLabel: String get() = if (isPersian) "پرداخت:" else "Paid:"
    val logTapToInspectCard: String get() = if (isPersian) "لمس برای نمای کامل کارت" else "Tap to inspect full card"
    val logEmptyFilter: String get() = if (isPersian) "رویدادی با این فیلتر ثبت نشده است." else "No log events match this filter yet."
    val logCloseLabel: String get() = if (isPersian) "بستن" else "Close"
    val logInspectCardTitle: String get() = if (isPersian) "کارت پروژه ثبت‌شده" else "Logged Project Card"
    val logRevealedCardLabel: String get() = if (isPersian) "کارت رو شده:" else "Revealed:"
    val logCopiedCardLabel: String get() = if (isPersian) "کارت کپی‌شده:" else "Copied:"
    val logActionPrefix: String get() = if (isPersian) "اقدام:" else "Action:"
    val logPassivePrefix: String get() = if (isPersian) "تأثیر:" else "Effect:"
    fun logEventsCount(n: Int): String = if (isPersian) "$n رویداد" else if (n == 1) "1 event" else "$n events"
    fun logCardsCount(n: Int): String = if (isPersian) "$n کارت" else if (n == 1) "1 card" else "$n cards"

    // Draft Rival State & Resource Intel
    fun draftRivalsBtn(count: Int): String = if (isPersian) "رقبا ($count)" else "Rivals ($count)"
    val draftPassToBadge: String get() = if (isPersian) "پاس به ←" else "PASS TO →"
    val draftTapRivalHint: String get() = if (isPersian) "لمس برای جزئیات" else "Tap for full intel"
    val draftHandShort: String get() = if (isPersian) "دست" else "Hand"
    val draftTilesShort: String get() = if (isPersian) "کاشی" else "Tiles"
    val draftPlayedShort: String get() = if (isPersian) "بازی‌شده" else "Played"
    val draftTagsLabel: String get() = if (isPersian) "نشان‌ها" else "Tags"
    val draftNoTagsYet: String get() = if (isPersian) "هنوز نشانی نیست" else "No tags yet"
    val draftPickingStatus: String get() = if (isPersian) "در حال انتخاب" else "Picking"
    val draftReadyStatus: String get() = if (isPersian) "انتخاب شد" else "Locked"

    // Played Cards, Tags Breakdown & Draft/Research History
    val cardsAndTagsBtn: String get() = if (isPersian) "کارت‌ها و نشان‌ها" else "Cards & Tags"
    val historyLogBtn: String get() = if (isPersian) "تاریخچه" else "History"
    val allPlayersFilter: String get() = if (isPersian) "همه" else "All"
    val showAllTagsLabel: String get() = if (isPersian) "همه ۱۲" else "All 12"
    val activeTagsOnlyLabel: String get() = if (isPersian) "فعال" else "Active"
    val playedCardsSectionTitle: String get() = if (isPersian) "کارت‌های بازی‌شده و تاریخچه" else "Played Cards & History"
    val noPlayedCardsYet: String get() = if (isPersian) "هنوز کارتی بازی نشده است." else "No project cards played yet."
    val eventsCountShort: String get() = if (isPersian) "رویداد" else "Events"
    val eventFaceDownNote: String get() = if (isPersian) "رویداد" else "Event"
    val activeActionsSectionTitle: String get() = if (isPersian) "اقدام‌های آبی فعال" else "Active Blue Actions"
    val filterAllCards: String get() = if (isPersian) "همه" else "All"
    val filterActiveBlue: String get() = if (isPersian) "آبی" else "Blue"
    val filterAutomatedGreen: String get() = if (isPersian) "سبز" else "Green"
    val filterEventsRed: String get() = if (isPersian) "رویداد" else "Events"
    val filterPreludePink: String get() = if (isPersian) "پیش‌درآمد" else "Prelude"
    val corpTagSourceNote: String get() = if (isPersian) "شامل نشان شرکت" else "Included from Corporation"
    val draftShelfHandTab: String get() = if (isPersian) "دست و درفت" else "Hand & Draft"
    val draftShelfPlayedTab: String get() = if (isPersian) "بازی‌شده و نشان‌ها" else "Played & Tags"
    val myTagsLabel: String get() = if (isPersian) "نشان‌های من" else "My Tags"
    val tableTotalTagsLabel: String get() = if (isPersian) "مجموع میز" else "Table Tags"
    val clearTagFilterLabel: String get() = if (isPersian) "پاک کردن فیلتر" else "Clear filter"
    val rivalsDialogTitle: String get() = if (isPersian) "بازیکنان · کارت‌ها و نشان‌ها" else "Players · Cards & Tags"

    fun phaseLabel(phase: MarsPhase): String = when (phase) {
        MarsPhase.MARS_CORP_SELECT -> if (isPersian) "انتخاب شرکت" else "Corp Setup"
        MarsPhase.MARS_PRELUDE -> if (isPersian) "فاز پیش‌درآمد" else "Prelude Phase"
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
        MarsTag.WILD -> if (isPersian) "آزاد" else "Wild"
    }

    // Victory Points (VP) Breakdown & Score Sources (Live & Endgame)
    val vpSectionTitle: String get() = if (isPersian) "تفکیک امتیازهای پیروزی (VP)" else "Victory Points Breakdown"
    val vpLiveSectionTitle: String get() = if (isPersian) "امتیازهای فعلی (VP)" else "Current VP Breakdown"
    val vpCategoryTr: String get() = if (isPersian) "امتیاز زمینی‌سازی (TR)" else "Terraforming Rating (TR)"
    val vpCategoryMilestones: String get() = if (isPersian) "دستاوردها" else "Milestones"
    val vpCategoryAwards: String get() = if (isPersian) "جوایز" else "Awards"
    val vpCategoryGreeneries: String get() = if (isPersian) "فضای سبز" else "Greeneries"
    val vpCategoryCities: String get() = if (isPersian) "شهرها" else "Cities"
    val vpCategoryCards: String get() = if (isPersian) "کارت‌های پروژه" else "Project Cards"
    fun vpSourcesDetailsToggle(show: Boolean): String = if (show) {
        if (isPersian) "بستن جزئیات منابع امتیاز" else "Hide Score Sources"
    } else {
        if (isPersian) "نمایش جزئیات منابع امتیاز" else "Show Score Sources"
    }
    fun vpTieBreakerMc(mc: Int): String = if (isPersian) "امتیاز برابر: $mc M€" else "Tie-breaker: $mc M€"
    val vpLiveAwardEstNote: String get() = if (isPersian) "تخمین فعلی" else "Live projected"
    val vpNoPointsYet: String get() = if (isPersian) "ندارد" else "None"
    fun vpPlaceLabel(place: Int): String = if (place == 1) {
        if (isPersian) "اول" else "1st"
    } else {
        if (isPersian) "دوم" else "2nd"
    }
    fun vpTilesCount(n: Int): String = if (isPersian) "$n کاشی" else if (n == 1) "1 tile" else "$n tiles"
    fun vpCitiesAdjSummary(cities: Int, adjGreeneries: Int): String = if (isPersian) {
        "$cities شهر · $adjGreeneries همجوار"
    } else {
        "$cities cities · $adjGreeneries adj."
    }
    fun vpScoringCardsCount(n: Int): String = if (isPersian) "$n کارت" else if (n == 1) "1 VP card" else "$n VP cards"

    // Research Phase Map Peek Controls
    val viewMapBtn: String get() = if (isPersian) "مشاهده نقشه" else "View Map"
    val returnToResearchDraftBtn: String get() = if (isPersian) "بازگشت به کارت‌های درفت" else "Return to Draft Cards"
    fun returnToResearchBuyBtn(selectedCount: Int): String = if (isPersian) {
        "بازگشت به خرید کارت‌ها ($selectedCount)"
    } else {
        "Return to Research Buy ($selectedCount)"
    }
    val peekingMapHint: String get() = if (isPersian) {
        "مشاهده نقشه مریخ — برای بررسی روی هر خانه بزنید"
    } else {
        "Inspecting Mars Map — pinch/drag to explore, tap any hex"
    }

    // Prelude Phase Play Controls
    val preludePhaseBanner: String get() = if (isPersian) {
        "فاز پیش‌درآمد: کارت‌های پیش‌درآمد خود را بازی کنید"
    } else {
        "Prelude Phase — Play your chosen Prelude cards"
    }
    val playPreludeBtn: String get() = if (isPersian) "اجرای پیش‌درآمد" else "Play Prelude"
    val discardPreludeFor15McBtn: String get() = if (isPersian) "دور انداختن (+۱۵ M€)" else "Discard (+15 M€)"
    val backDesc: String get() = if (isPersian) "بازگشت" else "Back"
    val closeDesc: String get() = if (isPersian) "بستن" else "Close"
    val decreaseDesc: String get() = if (isPersian) "کاهش" else "Decrease"
    val increaseDesc: String get() = if (isPersian) "افزایش" else "Increase"
    val toggleHandTrayDesc: String get() = if (isPersian) "تغییر وضعیت پنل کارت‌ها" else "Toggle Hand Tray"
    val mapKeyDesc: String get() = if (isPersian) "راهنمای نقشه" else "Map Key"
    val zoomInDesc: String get() = if (isPersian) "بزرگ‌نمایی" else "Zoom in"
    val zoomOutDesc: String get() = if (isPersian) "کوچک‌نمایی" else "Zoom out"
    val recenterDesc: String get() = if (isPersian) "نمای مرکزی" else "Recenter"
    val maxTempDesc: String get() = if (isPersian) "حداکثر دما" else "Max Temp"
    val maxO2Desc: String get() = if (isPersian) "حداکثر اکسیژن" else "Max O2"
    val maxOceansDesc: String get() = if (isPersian) "حداکثر اقیانوس‌ها" else "Max Oceans"
}
