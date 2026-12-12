package com.example.games.deadofwinter.data

import com.example.games.deadofwinter.model.DowCrossroadsDef
import com.example.games.deadofwinter.model.DowCrisisDef
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowImprovementDef
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowLocationDef
import com.example.games.deadofwinter.model.DowObjectiveDef
import com.example.games.deadofwinter.model.DowSecretObjectiveDef
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowSurvivorDef

/** Aggregated, immutable content registry used by the engine, bots, UI, tutorial and archive. */
object DowContent {

    val survivors: List<DowSurvivorDef> = DowSurvivors.all
    val survivorByIdMap: Map<String, DowSurvivorDef> = survivors.associateBy { it.id }
    val items: List<DowItemDef> = DowItems.catalog
    val itemByIdMap: Map<String, DowItemDef> = DowItems.byId
    val locations: List<DowLocationDef> = DowBoard.allLocations
    val locationByIdMap: Map<String, DowLocationDef> = locations.associateBy { it.id }
    val mainObjectives: List<DowObjectiveDef> = DowObjectives.mainObjectives
    val mainObjectiveByIdMap: Map<String, DowObjectiveDef> = mainObjectives.associateBy { it.id }
    val secretObjectives: List<DowSecretObjectiveDef> = DowObjectives.secretObjectives + DowObjectives.exiledObjectives
    val secretObjectiveByIdMap: Map<String, DowSecretObjectiveDef> = secretObjectives.associateBy { it.id }
    val crises: List<DowCrisisDef> = DowCrises.all
    val crisisByIdMap: Map<String, DowCrisisDef> = crises.associateBy { it.id }
    val crossroads: List<DowCrossroadsDef> = DowCrossroads.all
    val crossroadsByIdMap: Map<String, DowCrossroadsDef> = crossroads.associateBy { it.id }
    val improvements: List<DowImprovementDef> = DowModules.improvements
    val experiments = DowModules.experiments

    fun survivorById(id: String?): DowSurvivorDef? = id?.let { survivorByIdMap[it] }
    fun itemById(id: String?): DowItemDef? = id?.let { itemByIdMap[it] }
    fun mainObjectiveById(id: String?): DowObjectiveDef =
        id?.let { mainObjectiveByIdMap[it] } ?: mainObjectives.first()
    fun secretObjectiveById(id: String?): DowSecretObjectiveDef? = id?.let { secretObjectiveByIdMap[it] }
    fun crisisById(id: String?): DowCrisisDef? = id?.let { crisisByIdMap[it] }
    fun crossroadsById(id: String?): DowCrossroadsDef? = id?.let { crossroadsByIdMap[it] }
    fun locationById(id: String?): DowLocationDef? = id?.let { locationByIdMap[it] }

    fun survivorsFor(settings: DowGameSettings): List<DowSurvivorDef> = survivors.filter { survivor ->
        when (survivor.set) {
            DowSet.BASE -> settings.hasSet(DowSet.BASE) || settings.hasSet(DowSet.LONG_NIGHT) || settings.hasSet(DowSet.WARRING_COLONIES)
            DowSet.LONG_NIGHT -> settings.hasSet(DowSet.LONG_NIGHT)
            DowSet.WARRING_COLONIES -> settings.hasSet(DowSet.WARRING_COLONIES)
            DowSet.PROMO -> settings.hasSet(DowSet.PROMO)
        }
    }

    fun scenariosFor(settings: DowGameSettings): List<DowObjectiveDef> = DowObjectives.scenariosFor(settings)

    fun scenariosBySet(set: DowSet): List<DowObjectiveDef> = mainObjectives.filter { it.set == set }

    fun crossroadsBySet(set: DowSet): List<DowCrossroadsDef> = crossroads.filter { it.set == set }

    fun survivorFullName(survivor: DowSurvivorDef, persian: Boolean): String =
        if (persian) "${survivor.name}، ${survivor.roleFa}" else "${survivor.name}, ${survivor.role}"

    val setupSteps: List<BilingualStep> = listOf(
        BilingualStep(
            "Choose a story and its difficulty.",
            "یک داستان و درجه سختی آن را انتخاب کنید.",
            "Every main objective is a scenario with its own morale, round clock, starting zombies and goal. Hardcore uses the harder side of the story.",
            "هر هدف اصلی یک سناریو با روحیه، شمارش دور، زامبی‌های اولیه و هدف مخصوص خود است. حالت سخت‌گیرانه از روی سخت داستان استفاده می‌کند.",
        ),
        BilingualStep(
            "Seat the survivors.",
            "بازمانده‌ها را بنشانید.",
            "Each player controls two survivors (three in two-player variants). The highest-influence leader takes the first-player token.",
            "هر بازیکن دو بازمانده (در نسخه‌های دو نفره سه بازمانده) کنترل می‌کند. رهبر با بالاترین نفوذ نشان نفر اول را می‌گیرد.",
        ),
        BilingualStep(
            "Deal the hidden objectives.",
            "اهداف پنهان را پخش کنید.",
            "In betrayal games one player may receive a betrayal objective. In co-op games nobody receives a secret objective.",
            "در بازی خیانت، ممکن است یک بازیکن هدف خیانت بگیرد. در بازی همکاری، هیچ‌کس هدف پنهان نمی‌گیرد.",
        ),
        BilingualStep(
            "Stock the decks.",
            "دسته‌ها را آماده کنید.",
            "Each location has its own search deck. The colony has food, waste, barricades and six entrances.",
            "هر مکان دسته جست‌وجوی خودش را دارد. کلنی غذا، زباله، سنگر و شش ورودی دارد.",
        ),
        BilingualStep(
            "Reveal the first crisis.",
            "اولین بحران را رو کنید.",
            "Players secretly add matching item cards to prevent it. At the end of the round, the colony phase resolves the consequences.",
            "بازیکنان پنهانی کارت‌های هم‌نماد اضافه می‌کنند تا از آن جلوگیری کنند. در پایان دور، مرحله کلنی عواقب را حل می‌کند.",
        ),
    )

    val rulesSections: List<DowRuleSection> = listOf(
        DowRuleSection(
            "The Colony and the Dead",
            "کلنی و مردگان",
            "The colony starts with morale (usually 6), food, six entrances and a waste pile. If morale reaches 0 the colony collapses. If the round tracker reaches 0 the game ends. The main objective is the colony's shared win condition; secret objectives decide which individual players win.",
            "کلنی با روحیه (معمولاً ۶)، غذا، شش ورودی و زباله‌دان شروع می‌شود. اگر روحیه به ۰ برسد کلنی فرو می‌پاشد. اگر شمارش دور به ۰ برسد بازی تمام می‌شود. هدف اصلی شرط برد مشترک کلنی است؛ اهداف پنهان تعیین می‌کنند کدام بازیکن‌ها برنده‌اند.",
        ),
        DowRuleSection(
            "Round Order",
            "ترتیب دور",
            "Each round: reveal a crisis, roll action dice for every player, take player turns, then resolve the colony phase (pay food, check waste, resolve crisis, add zombies, check objective, advance round, pass first player).",
            "هر دور: یک بحران رو کنید، برای هر بازیکن تاس عمل بریزید، نوبت بازیکنان را انجام دهید، سپس مرحله کلنی را حل کنید (پرداخت غذا، بررسی زباله، حل بحران، افزودن زامبی، بررسی هدف، جلو بردن دور، انتقال نفر اول).",
        ),
        DowRuleSection(
            "Action Dice",
            "تاس‌های عمل",
            "A player rolls 1 die plus 1 for each survivor they control. A die can be spent on attack, search, barricade, clean waste, attract or a survivor ability. Movement, playing cards, contributing to the crisis, spending food and voting are free.",
            "بازیکن ۱ تاس به‌علاوه ۱ تاس برای هر بازمانده‌اش می‌ریزد. هر تاس برای حمله، جست‌وجو، سنگر، پاک‌سازی زباله، جذب زامبی یا توانایی بازمانده خرج می‌شود. حرکت، بازی کارت، کمک به بحران، خرج غذا و رأی‌گیری رایگان‌اند.",
        ),
        DowRuleSection(
            "Searching",
            "جست‌وجو",
            "Spend a die equal to or higher than the survivor's search value. Draw the top card; you may make noise to draw more and keep one. Noise tokens attract zombies in the colony phase.",
            "تاسی برابر یا بالاتر از مقدار جست‌وجوی بازمانده خرج کنید. کارت رویی را بکشید؛ می‌توانید با ایجاد سر و صدا کارت بیشتری بکشید و یکی را نگه دارید. نشانه‌های سر و صدا در مرحله کلنی زامبی جذب می‌کنند.",
        ),
        DowRuleSection(
            "Exposure and Bites",
            "مواجهه و گاز گرفتن",
            "After moving or killing a zombie, roll the exposure die: blank (nothing), wound, frostbite (an extra wound each turn), or bite. A bite kills the survivor and spreads to the lowest-influence survivor at that location. Every survivor death costs 1 morale.",
            "بعد از حرکت یا کشتن زامبی، تاس مواجهه بریزید: خالی (هیچ)، زخم، سرمازدگی (هر دور یک زخم اضافه) یا گاز گرفتن. گاز گرفتن بازمانده را می‌کشد و به کم‌نفوذترین بازمانده همان مکان سرایت می‌کند. هر مرگ بازمانده ۱ روحیه هزینه دارد.",
        ),
        DowRuleSection(
            "Crisis and Colony Phase",
            "بحران و مرحله کلنی",
            "Each round a crisis is revealed. Matching item symbols add 1 point; wrong symbols subtract 1. The colony needs at least 1 point per non-exiled player. Exceeding it by 2 grants 1 morale; failing triggers the crisis penalty. Then pay food (1 per 2 survivors at the colony), check waste (1 morale per 10 cards), add zombies, and check the objective.",
            "هر دور یک بحران رو می‌شود. نمادهای هم‌خوان ۱ امتیاز می‌دهند؛ نمادهای نادرست ۱ امتیاز کم می‌کنند. کلنی برای هر بازیکن غیرتبعیدی به ۱ امتیاز نیاز دارد. ۲ امتیاز بیشتر ۱ روحیه می‌دهد؛ شکست جریمه بحران را فعال می‌کند. سپس غذا بپردازید (۱ برای هر ۲ بازمانده در کلنی)، زباله را بررسی کنید (۱ روحیه برای هر ۱۰ کارت)، زامبی اضافه کنید و هدف را بررسی کنید.",
        ),
        DowRuleSection(
            "Crossroads",
            "چهارراه‌ها",
            "At the start of a turn a crossroads card is drawn. When its trigger occurs, the active player chooses one of two story options. Choices can save the colony or doom it.",
            "در شروع نوبت یک کارت چهارراه کشیده می‌شود. وقتی محرکش رخ دهد، بازیکن فعال یکی از دو گزینه داستان را انتخاب می‌کند. انتخاب‌ها می‌توانند کلنی را نجات دهند یا نابود کنند.",
        ),
        DowRuleSection(
            "Betrayal, Exile and Voting",
            "خیانت، تبعید و رأی‌گیری",
            "In betrayal games one player may be a secret betrayer whose objective is to make the colony fail. On their own turn, the active player may call one vote to exile another player; a Crossroads card or the opt-in Morale Exile Trial is the only exception. Exiles lose their vote and crisis contributions, but the colony no longer loses morale when their survivors die. Two exiled non-betrayers collapse the colony.",
            "در بازی خیانت، ممکن است یک بازیکن خیانتکار پنهانی باشد که هدفش شکست کلنی است. فقط بازیکن فعال در نوبت خودش می‌تواند یک بار برای تبعید بازیکن دیگر رأی‌گیری کند؛ تنها استثنا کارت چهارراه یا قانون اختیاری «دادگاه تبعید روحیه» است. تبعیدی‌ها حق رأی و کمک به بحران را از دست می‌دهند، اما مرگ بازمانده‌هایشان روحیه کم نمی‌کند. تبعید دو غیرخیانتکار کلنی را فرو می‌پاشاند.",
        ),
        DowRuleSection(
            "Modules and Variants",
            "ماژول‌ها و حالت‌ها",
            "The Long Night adds despair, improvements, Raxxon and bandits. Warring Colonies adds new survivors, crises, crossroads and the Lone Wolf. Co-op removes secret objectives and uses the hardcore objective. Player Elimination removes a player whose last survivor dies instead of granting a replacement.",
            "شب طولانی ناامیدی، بهسازی‌ها، راکسون و راهزنان را اضافه می‌کند. مستعمره‌های متخاصم بازماندگان، بحران‌ها، چهارراه‌ها و گرگ تنها را اضافه می‌کند. حالت همکاری اهداف پنهان را حذف و از هدف سخت‌گیرانه استفاده می‌کند. حذف بازیکن، بازیکنی را که آخرین بازمانده‌اش می‌میرد از بازی خارج می‌کند.",
        ),
        DowRuleSection(
            "Trading and Requests",
            "معامله و درخواست کارت",
            "Survivors at the same location may hand equipped gear to each other for free, including across players. Once per turn, during your turn, you may formally request a card from another player who has a survivor at your survivor's location. That player chooses one card from their hand or equipped gear to give, or declines. The card goes to your hand; equipped gear is unequipped first.",
            "بازمانده‌های هم‌مکان می‌توانند تجهیزات خود را به‌صورت رایگان به یکدیگر تحویل دهند، حتی بین بازیکنان مختلف. هر بازیکن یک بار در نوبت خود می‌تواند رسماً از بازیکنی که بازمانده‌اش در همان مکان است کارت درخواست کند. آن بازیکن یک کارت از دست یا تجهیزاتش را می‌دهد یا درخواست را رد می‌کند. کارت به دست شما می‌رود و تجهیزات ابتدا از بازمانده جدا می‌شوند.",
        ),
        DowRuleSection(
            "Digital Edition Notes",
            "یادداشت نسخه دیجیتال",
            "All base game and The Long Night content is included, together with Warring Colonies survivors, crises, crossroads and objectives, the Random Items module and the Lone Wolf variant. Bite spreads auto-roll, crossroads table votes are resolved by the active player, and Raxxon containment is a two-die lock. The full 4–11 player two-colony Warring Colonies war is not part of this build. Card requests are a formal once-per-turn action.",
            "تمام محتوای بازی پایه و شب طولانی، همراه با بازماندگان، بحران‌ها، چهارراه‌ها و اهداف مستعمره‌های متخاصم، ماژول کالاهای تصادفی و حالت گرگ تنها گنجانده شده است. سرایت گاز گرفتن خودکار ریخته می‌شود، رأی میز چهارراه توسط بازیکن فعال حل می‌شود و مهار راکسون یک قفل دو تاسی است. نبرد کامل دو کلنی ۴ تا ۱۱ نفره مستعمره‌های متخاصم بخشی از این نسخه نیست. درخواست کارت یک اقدام رسمی و یک‌بار در هر نوبت است.",
        ),
    )

    fun storyArchiveScenarios(): List<DowObjectiveDef> = mainObjectives.sortedWith(
        compareBy<DowObjectiveDef> { it.set.ordinal }.thenBy { it.titleEn }
    )

    fun characterArchive(): List<DowSurvivorDef> = survivors.sortedWith(
        compareBy<DowSurvivorDef> { it.set.ordinal }.thenBy { it.name }
    )

    fun crossroadsArchive(): List<DowCrossroadsDef> = crossroads.sortedWith(
        compareBy<DowCrossroadsDef> { it.set.ordinal }.thenBy { it.titleEn }
    )

    fun rulesText(persian: Boolean): String =
        rulesSections.joinToString("\n\n") { if (persian) "${it.titleFa}\n${it.bodyFa}" else "${it.titleEn}\n${it.bodyEn}" }
}

data class BilingualStep(
    val titleEn: String,
    val titleFa: String,
    val bodyEn: String,
    val bodyFa: String,
)

data class DowRuleSection(
    val titleEn: String,
    val titleFa: String,
    val bodyEn: String,
    val bodyFa: String,
)
