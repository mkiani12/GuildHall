package com.example.games.deadofwinter.engine

import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowCrossroadsDef
import com.example.games.deadofwinter.model.DowEffectDef
import com.example.games.deadofwinter.model.DowEffectType
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.model.DowSymbol
import com.example.games.deadofwinter.model.DowTriggerType

/**
 * Structured trigger criteria evaluated by [DowCrossroadsEngine] for every Crossroads card.
 * Mirrors the physical Dead of Winter Crossroads deck rules ("If a player does X while Y...").
 */
data class DowCrossroadsCriteria(
    val triggerType: DowTriggerType,
    val requiredLocationIds: Set<String> = emptySet(),
    val excludeColony: Boolean = false,
    val requiresColonyFoodZero: Boolean = false,
    val requiresHelplessAtColony: Boolean = false,
    val requiresNoiseAdded: Boolean = false,
    val requiresFoodItemPlayed: Boolean = false,
    val requiresWeaponEquipped: Boolean = false,
    val requiresNoFuelMove: Boolean = false,
    val requiresPilotInPlay: Boolean = false,
)

/**
 * Runtime event context passed from [DowEngine] whenever a player or phase action executes.
 */
data class DowCrossroadsTriggerContext(
    val triggerType: DowTriggerType,
    val actionType: String,
    val locationId: String? = null,
    val noiseAdded: Int = 0,
    val playedItemSymbols: List<DowSymbol> = emptyList(),
    val hasWeaponEquipped: Boolean = false,
    val usedFuel: Boolean = false,
)

/**
 * Individual criterion check displayed inside the interactive Crossroads Deck Drawer and
 * verified banner of the parchment Crossroads Event Modal.
 */
data class DowCriteriaCheck(
    val labelEn: String,
    val labelFa: String,
    val met: Boolean,
)

/**
 * Result of evaluating a Crossroads card against either an active action or the live tabletop state.
 */
data class DowCrossroadsCriteriaEval(
    val card: DowCrossroadsDef,
    val criteria: DowCrossroadsCriteria,
    val matched: Boolean,
    val checks: List<DowCriteriaCheck>,
)

/**
 * Dedicated Dead of Winter Crossroads system evaluator:
 * - Maps every Crossroads card ID to its exact tabletop trigger criteria.
 * - Evaluates action-time triggers so cards only interrupt when their genuine board conditions match.
 * - Produces live board-state watch checklists for the interactive parchment Crossroads Deck Drawer.
 */
object DowCrossroadsEngine {

    fun criteriaFor(card: DowCrossroadsDef): DowCrossroadsCriteria {
        return when (card.id) {
            // Specific Outer Location / Colony location triggers
            "book_of_the_dead" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.SEARCH,
                requiredLocationIds = setOf(DowBoard.LIBRARY),
            )
            "little_survivors" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.MOVE,
                requiredLocationIds = setOf(DowBoard.SCHOOL),
            )
            "back_to_school", "rascals" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.SEARCH,
                requiredLocationIds = setOf(DowBoard.SCHOOL),
            )
            "the_deputy", "prison_break" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.SEARCH,
                requiredLocationIds = setOf(DowBoard.POLICE),
            )
            "radio_signal" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.SEARCH,
                requiredLocationIds = setOf(DowBoard.POLICE, DowBoard.LIBRARY),
            )
            "the_arctic_king", "highway_to_hell" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.MOVE,
                requiredLocationIds = setOf(DowBoard.GAS),
            )
            "ice_fishing" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.SEARCH,
                requiredLocationIds = setOf(DowBoard.GAS),
            )
            "thin_ice" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.MOVE,
                requiredLocationIds = setOf(DowBoard.HOSPITAL),
            )
            "toys" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.SEARCH,
                requiredLocationIds = setOf(DowBoard.GROCERY),
            )
            "welcome_home", "outsiders" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.MOVE,
                requiredLocationIds = setOf(DowBoard.COLONY_ID),
            )

            // Non-colony outer location triggers
            "army_checkpoint", "mugging", "feral_dog_pack" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.MOVE,
                excludeColony = true,
            )
            "supply_drop" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.SEARCH,
                excludeColony = true,
            )

            // Colony resource & population condition triggers
            "abandoned_crib" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.CLEAN_WASTE,
                requiresHelplessAtColony = true,
            )
            "hunger" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.START_TURN,
                requiresColonyFoodZero = true,
            )
            "helpless" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.MOVE,
                requiresHelplessAtColony = true,
            )

            // Action modifier & equipment triggers
            "hunted" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.SEARCH,
                requiresNoiseAdded = true,
            )
            "hearts_and_minds", "spoiled" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.PLAY_ITEM,
                requiresFoodItemPlayed = true,
            )
            "no_ammo", "the_gunfighter" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.ATTACK,
                requiresWeaponEquipped = true,
            )
            "horde" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.MOVE,
                requiresNoFuelMove = true,
            )
            "airplane" -> DowCrossroadsCriteria(
                triggerType = DowTriggerType.MOVE,
                requiresPilotInPlay = true,
            )

            // Generic action/phase trigger fallback
            else -> DowCrossroadsCriteria(triggerType = card.triggerType)
        }
    }

    /**
     * Evaluates whether a newly performed game action satisfies every criterion of [card].
     */
    fun evaluateActionTrigger(
        state: DowGameState,
        card: DowCrossroadsDef,
        context: DowCrossroadsTriggerContext,
    ): DowCrossroadsCriteriaEval {
        val criteria = criteriaFor(card)
        val checks = mutableListOf<DowCriteriaCheck>()

        val triggerMatches = criteria.triggerType == DowTriggerType.ANY || criteria.triggerType == context.triggerType
        checks += DowCriteriaCheck(
            labelEn = triggerActionLabelEn(criteria.triggerType),
            labelFa = triggerActionLabelFa(criteria.triggerType),
            met = triggerMatches,
        )

        if (criteria.requiredLocationIds.isNotEmpty()) {
            val locMatched = context.locationId != null && context.locationId in criteria.requiredLocationIds
            val locNamesEn = criteria.requiredLocationIds.joinToString(" or ") { DowBoard.nameFor(it, false) }
            val locNamesFa = criteria.requiredLocationIds.joinToString(" یا ") { DowBoard.nameFor(it, true) }
            checks += DowCriteriaCheck(
                labelEn = "Site: $locNamesEn",
                labelFa = "مکان: $locNamesFa",
                met = locMatched,
            )
        }

        if (criteria.excludeColony) {
            val nonColony = context.locationId != null && context.locationId != DowBoard.COLONY_ID
            checks += DowCriteriaCheck(
                labelEn = "Outer Location (not Colony)",
                labelFa = "مکان بیرونی (غیر از کلنی)",
                met = nonColony,
            )
        }

        if (criteria.requiresColonyFoodZero) {
            val noFood = state.colony.food <= 0
            checks += DowCriteriaCheck(
                labelEn = "Colony Food supply is 0",
                labelFa = "ذخیره غذای کلنی صفر است",
                met = noFood,
            )
        }

        if (criteria.requiresHelplessAtColony) {
            val hasHelpless = state.colony.inCareCount() > 0
            checks += DowCriteriaCheck(
                labelEn = "Helpless survivor at Colony",
                labelFa = "بازمانده درمانده در کلنی حضور دارد",
                met = hasHelpless,
            )
        }

        if (criteria.requiresNoiseAdded) {
            checks += DowCriteriaCheck(
                labelEn = "Noise added while searching",
                labelFa = "سر و صدا هنگام جست‌وجو",
                met = context.noiseAdded > 0,
            )
        }

        if (criteria.requiresFoodItemPlayed) {
            checks += DowCriteriaCheck(
                labelEn = "Food card played",
                labelFa = "کارت غذا بازی شد",
                met = DowSymbol.FOOD in context.playedItemSymbols,
            )
        }

        if (criteria.requiresWeaponEquipped) {
            checks += DowCriteriaCheck(
                labelEn = "Weapon equipped or in hand",
                labelFa = "سلاح تجهیز یا در دست",
                met = context.hasWeaponEquipped || activePlayerHasWeapon(state),
            )
        }

        if (criteria.requiresNoFuelMove) {
            checks += DowCriteriaCheck(
                labelEn = "Move without Fuel card",
                labelFa = "حرکت بدون کارت سوخت",
                met = !context.usedFuel,
            )
        }

        if (criteria.requiresPilotInPlay) {
            val hasPilot = hasPilotOrTravelSpecialistInPlay(state)
            checks += DowCriteriaCheck(
                labelEn = "Pilot or traveler survivor in play",
                labelFa = "بازمانده خلبان یا مسافر در بازی",
                met = hasPilot,
            )
        }

        return DowCrossroadsCriteriaEval(
            card = card,
            criteria = criteria,
            matched = checks.all { it.met },
            checks = checks,
        )
    }

    /**
     * Evaluates ambient board criteria for the currently drawn Watch Card so the interactive
     * Crossroads Deck Drawer can show live readiness indicators and allow immediate trigger checks
     * when a card's criteria are already fulfilled on the tabletop.
     */
    fun evaluateLiveBoardWatch(
        state: DowGameState,
        card: DowCrossroadsDef,
        selectedSurvivorId: String? = null,
    ): DowCrossroadsCriteriaEval {
        val activePlayer = state.activePlayer()
        val focusSurvivor = activePlayer?.survivorById(selectedSurvivorId)
            ?: activePlayer?.livingSurvivors()?.firstOrNull()
        val locId = focusSurvivor?.locationId
        val criteria = criteriaFor(card)
        val checks = mutableListOf<DowCriteriaCheck>()

        // Ambient triggers (START_TURN, CRISIS when active crisis is revealed, or ANY) can fire immediately
        val phaseReady = when (criteria.triggerType) {
            DowTriggerType.START_TURN, DowTriggerType.ANY -> true
            DowTriggerType.CRISIS -> state.currentCrisisId != null
            else -> false
        }
        checks += DowCriteriaCheck(
            labelEn = triggerActionLabelEn(criteria.triggerType),
            labelFa = triggerActionLabelFa(criteria.triggerType),
            met = phaseReady || state.activeCrossroads?.cardId == card.id,
        )

        if (criteria.requiredLocationIds.isNotEmpty()) {
            val survivorAtSite = activePlayer?.livingSurvivors()?.any { it.locationId in criteria.requiredLocationIds } == true
            val locNamesEn = criteria.requiredLocationIds.joinToString(" or ") { DowBoard.nameFor(it, false) }
            val locNamesFa = criteria.requiredLocationIds.joinToString(" یا ") { DowBoard.nameFor(it, true) }
            checks += DowCriteriaCheck(
                labelEn = "Site: $locNamesEn",
                labelFa = "مکان: $locNamesFa",
                met = survivorAtSite,
            )
        }

        if (criteria.excludeColony) {
            val anyOutside = activePlayer?.livingSurvivors()?.any { it.locationId != DowBoard.COLONY_ID } == true
            checks += DowCriteriaCheck(
                labelEn = "Survivor at Outer Location",
                labelFa = "بازمانده در مکان بیرونی",
                met = anyOutside || (locId != null && locId != DowBoard.COLONY_ID),
            )
        }

        if (criteria.requiresColonyFoodZero) {
            checks += DowCriteriaCheck(
                labelEn = "Colony Food supply is 0",
                labelFa = "ذخیره غذای کلنی صفر است",
                met = state.colony.food <= 0,
            )
        }

        if (criteria.requiresHelplessAtColony) {
            checks += DowCriteriaCheck(
                labelEn = "Helpless survivor at Colony",
                labelFa = "بازمانده درمانده در کلنی",
                met = state.colony.inCareCount() > 0,
            )
        }

        if (criteria.requiresNoiseAdded) {
            val anyNoise = state.locations.values.any { it.noise > 0 }
            checks += DowCriteriaCheck(
                labelEn = "Noise token present on Search",
                labelFa = "نشانه سر و صدا هنگام جست‌وجو",
                met = anyNoise,
            )
        }

        if (criteria.requiresFoodItemPlayed) {
            val hasFoodInHand = activePlayer?.hand?.any { id ->
                val def = DowContent.itemById(id)
                def != null && (DowSymbol.FOOD in def.symbols || def.kind == DowItemKind.FOOD)
            } == true
            checks += DowCriteriaCheck(
                labelEn = "Play a Food item card",
                labelFa = "بازی کردن یک کارت غذا",
                met = hasFoodInHand,
            )
        }

        if (criteria.requiresWeaponEquipped) {
            checks += DowCriteriaCheck(
                labelEn = "Equipped or held Weapon",
                labelFa = "سلاح تجهیزشده یا در دست",
                met = activePlayerHasWeapon(state),
            )
        }

        if (criteria.requiresNoFuelMove) {
            checks += DowCriteriaCheck(
                labelEn = "Move without spending Fuel",
                labelFa = "حرکت بدون مصرف سوخت",
                met = true,
            )
        }

        if (criteria.requiresPilotInPlay) {
            checks += DowCriteriaCheck(
                labelEn = "Pilot or traveler survivor in play",
                labelFa = "بازمانده خلبان یا مسافر در بازی",
                met = hasPilotOrTravelSpecialistInPlay(state),
            )
        }

        return DowCrossroadsCriteriaEval(
            card = card,
            criteria = criteria,
            matched = checks.all { it.met },
            checks = checks,
        )
    }

    fun activePlayerHasWeapon(state: DowGameState): Boolean {
        val active = state.activePlayer() ?: return false
        val equippedIds = active.livingSurvivors().flatMap { it.equippedItemIds }
        val allIds = equippedIds + active.hand
        return allIds.any { id ->
            val item = DowContent.itemById(id)
            item != null && (item.kind == DowItemKind.WEAPON || DowSymbol.WEAPON in item.symbols)
        }
    }

    private fun hasPilotOrTravelSpecialistInPlay(state: DowGameState): Boolean {
        val livingDefs = state.allSurvivors()
            .filter { !it.second.isDead }
            .mapNotNull { DowContent.survivorById(it.second.cardId) }
        // Felicia Day counts as every survivor not currently in play; the roster contains
        // pilot/traveler survivors, so a living Felicia satisfies named-crossroads checks.
        if (livingDefs.any { it.id == "felicia_day" }) return true
        return livingDefs.any { def ->
            def.role.contains("pilot", ignoreCase = true) ||
                def.tags.any { it.contains("pilot", ignoreCase = true) || it.contains("travel", ignoreCase = true) } ||
                def.abilityKind.name.contains("MOVE")
        }
    }

    fun triggerActionLabelEn(type: DowTriggerType): String = when (type) {
        DowTriggerType.START_TURN -> "At the start of a turn"
        DowTriggerType.MOVE -> "On Survivor Move"
        DowTriggerType.SEARCH -> "On Location Search"
        DowTriggerType.ATTACK -> "On Zombie / Combat Attack"
        DowTriggerType.BARRICADE -> "On Building a Barricade"
        DowTriggerType.CLEAN_WASTE -> "On Cleaning Colony Waste"
        DowTriggerType.PLAY_ITEM -> "On Playing an Item Card"
        DowTriggerType.CRISIS -> "When a Crisis is Revealed"
        DowTriggerType.COLONY_PHASE -> "During the Colony Phase"
        DowTriggerType.ANY -> "Any Action Trigger"
    }

    fun triggerActionLabelFa(type: DowTriggerType): String = when (type) {
        DowTriggerType.START_TURN -> "در شروع نوبت"
        DowTriggerType.MOVE -> "هنگام حرکت بازمانده"
        DowTriggerType.SEARCH -> "هنگام جست‌وجو در مکان"
        DowTriggerType.ATTACK -> "هنگام حمله"
        DowTriggerType.BARRICADE -> "هنگام ساخت سنگر"
        DowTriggerType.CLEAN_WASTE -> "هنگام پاک‌سازی زباله"
        DowTriggerType.PLAY_ITEM -> "هنگام بازی کردن کارت کالا"
        DowTriggerType.CRISIS -> "هنگام رو شدن بحران"
        DowTriggerType.COLONY_PHASE -> "در مرحله کلنی"
        DowTriggerType.ANY -> "هر اقدام"
    }

    /**
     * Concise mechanical effect summary chips rendered on parchment Crossroads decision options.
     */
    fun effectChipLabel(effect: DowEffectDef, isPersian: Boolean): String {
        val v = effect.value
        val signed = if (v > 0) "+$v" else "$v"
        return when (effect.type) {
            DowEffectType.MORALE, DowEffectType.RAISE_MORALE ->
                if (isPersian) "روحیه $signed" else "$signed Morale"
            DowEffectType.FOOD ->
                if (isPersian) "غذا $signed" else "$signed Food"
            DowEffectType.ZOMBIES_LOCATION ->
                if (isPersian) "+$v زامبی (مکان)" else "+$v Zombies (Site)"
            DowEffectType.ZOMBIES_COLONY ->
                if (isPersian) "+$v زامبی (کلنی)" else "+$v Zombies (Colony)"
            DowEffectType.HELPLESS ->
                if (isPersian) "+$v درمانده" else "+$v Helpless"
            DowEffectType.WOUND_RANDOM ->
                if (isPersian) "+$v زخم" else "+$v Wound"
            DowEffectType.WOUND_ALL ->
                if (isPersian) "زخم به همه (+$v)" else "Wound All (+$v)"
            DowEffectType.EXPOSURE ->
                if (isPersian) "تاس خطرات ×$v" else "Exposure ×$v"
            DowEffectType.EXPOSURE_ALL ->
                if (isPersian) "خطرات برای همه ×$v" else "Exposure All ×$v"
            DowEffectType.ADD_ITEM ->
                if (isPersian) "+$v کالا" else "+$v Item"
            DowEffectType.ADD_SURVIVOR ->
                if (isPersian) "+$v بازمانده" else "+$v Survivor"
            DowEffectType.REMOVE_ZOMBIES ->
                if (isPersian) "حذف $v زامبی" else "Kill $v Zombies"
            DowEffectType.WASTE ->
                if (isPersian) "+$v زباله" else "+$v Waste"
            DowEffectType.REMOVE_WASTE ->
                if (isPersian) "پاک‌سازی $v زباله" else "Clean $v Waste"
            DowEffectType.DESPAIR ->
                if (isPersian) "+$v ناامیدی" else "+$v Despair"
            DowEffectType.REMOVE_DESPAIR ->
                if (isPersian) "-$v ناامیدی" else "-$v Despair"
            DowEffectType.NOISE ->
                if (isPersian) "+$v سر و صدا" else "+$v Noise"
            DowEffectType.BARRICADE ->
                if (isPersian) "+$v سنگر" else "+$v Barricade"
            DowEffectType.ACTION_DICE ->
                if (isPersian) "تاس اقدام $signed" else "$signed Action Die"
            DowEffectType.KILL_SURVIVOR ->
                if (isPersian) "مرگ بازمانده" else "Survivor Killed"
            DowEffectType.EXILE_TARGET ->
                if (isPersian) "تبعید" else "Exile"
            DowEffectType.NOTHING ->
                if (isPersian) "بدون تغییر" else "No Effect"
        }
    }

    fun isNegativeEffect(effect: DowEffectDef): Boolean = when (effect.type) {
        DowEffectType.MORALE, DowEffectType.FOOD, DowEffectType.ACTION_DICE -> effect.value < 0
        DowEffectType.ZOMBIES_LOCATION,
        DowEffectType.ZOMBIES_COLONY,
        DowEffectType.WOUND_RANDOM,
        DowEffectType.WOUND_ALL,
        DowEffectType.EXPOSURE,
        DowEffectType.EXPOSURE_ALL,
        DowEffectType.WASTE,
        DowEffectType.DESPAIR,
        DowEffectType.NOISE,
        DowEffectType.KILL_SURVIVOR,
        DowEffectType.EXILE_TARGET -> true
        else -> false
    }
}
