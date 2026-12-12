package com.example.games.deadofwinter.engine

import com.example.games.deadofwinter.model.DowDiceRoll
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowRngState
import com.example.games.deadofwinter.model.DowSurvivorDef
import kotlin.math.pow
import kotlin.random.Random

/** The persisted die instance lives with the model; this alias keeps the documented name. */
typealias DowDieInstance = com.example.games.deadofwinter.model.DowDieInstance

/**
 * The single face table for Dead of Winter.
 *
 * Every die kind, physical face, probability and expected-death formula lives here. The engine,
 * bots and UI read these tables; no other file may map a number to a face. All lists are ordered
 * physical faces and `sides == faces.size`.
 *
 * Face counts follow the redesign bible §6.2. The standard exposure die keeps the legacy
 * 6/3/2/1 distribution as a named baseline rather than an unexamined constant.
 */

enum class DowDieClass { ACTION, EXPOSURE, BITE_SPREAD, TEST }

enum class DowDieSymbol { PIP, STAR, BLANK, WOUND, FROSTBITE, BITTEN }

enum class DowExposureCause { MOVE, ATTACK_ZOMBIE, ATTACK_SURVIVOR, SEARCH_RAXXON, CROSSROADS, START_TURN, COLONY_PHASE, TEST }

enum class DowBiteChoice { KILL, ROLL }

data class DowDieFace(
    val id: String,
    val rank: Int,
    val symbol: DowDieSymbol,
    val labelEn: String,
    val labelFa: String,
)

data class DowDieKind(
    val id: String,
    val labelEn: String,
    val labelFa: String,
    val dieClass: DowDieClass,
    val sides: Int,
    val faces: List<DowDieFace>,
    val tags: Set<String> = emptySet(),
) {
    val maxRank: Int get() = faces.maxOfOrNull { it.rank } ?: 0
    fun face(id: String?): DowDieFace? = faces.firstOrNull { it.id == id }
}

data class DowDiceProfile(
    val id: String,
    val actionKindId: String,
    val exposureKindId: String,
    val biteSpreadKindId: String = INHERIT,
) {
    companion object {
        const val INHERIT = "INHERIT"
    }
}

data class DowDieResult(
    val dieId: String,
    val kindId: String,
    val faceId: String,
    val rank: Int,
    val symbol: DowDieSymbol,
    val sides: Int,
)

data class DowExposureOdds(
    val kindId: String,
    val sides: Int,
    val pBlank: Double,
    val pWound: Double,
    val pFrostbite: Double,
    val pBitten: Double,
    val expectedWoundTokens: Double,
)

/**
 * Per-survivor adjustments applied before an exposure/death probability is computed. Defaults are
 * the printed standard rules; survivor defs opt in through their policy fields.
 *
 * The spread flags describe whether this survivor can catch someone else's chain; callers exclude
 * such survivors from `othersAtLocation`. They never reduce the chain the victim's own bite starts.
 */
data class DowExposurePolicy(
    val woundLimit: Int = 3,
    val biteToWound: Boolean = false,
    val frostbiteToWound: Boolean = false,
    val biteSpreadIgnored: Boolean = false,
    val biteSpreadImmune: Boolean = false,
    val faceOverride: Map<DowDieSymbol, DowDieSymbol> = emptyMap(),
)

data class DowExposureResult(
    val state: DowGameState,
    val rolls: List<DowDiceRoll>,
)

/** Deterministic, resumable random source backed by [DowRngState]. */
class DowRng(private val seed: Long, draws: Long = 0L) : Random() {
    private var draws: Long = draws

    /** The number of raw 64-bit draws consumed so far. */
    val drawsConsumed: Long get() = draws

    fun snapshot(): DowRngState = DowRngState(seed = seed, draws = draws)

    override fun nextBits(bitCount: Int): Int {
        if (bitCount == 0) return 0
        draws += 1
        val mixed = mix64(seed + draws * GOLDEN_GAMMA)
        return (mixed ushr (64 - bitCount)).toInt()
    }

    private companion object {
        const val GOLDEN_GAMMA: Long = -0x61c8864680b583ebL // 0x9E3779B97F4A7C15

        fun mix64(value: Long): Long {
            var z = value
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L // 0xBF58476D1CE4E5B9
            z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L // 0x94D049BB133111EB
            return z xor (z ushr 31)
        }
    }
}

object DowDiceSystem {

    // -----------------------------------------------------------------------
    // Face construction
    // -----------------------------------------------------------------------

    private fun actionKind(id: String, labelEn: String, labelFa: String, ranks: List<Int>) = DowDieKind(
        id = id,
        labelEn = labelEn,
        labelFa = labelFa,
        dieClass = DowDieClass.ACTION,
        sides = ranks.size,
        faces = ranks.mapIndexed { index, rank ->
            DowDieFace(
                id = "${id}_f${index + 1}",
                rank = rank,
                symbol = DowDieSymbol.PIP,
                labelEn = "$rank",
                labelFa = "$rank",
            )
        },
    )

    private fun exposureFace(
        kind: String,
        index: Int,
        symbol: DowDieSymbol,
        labelEn: String,
        labelFa: String,
    ) = DowDieFace(
        id = "${kind}_f${index + 1}",
        rank = index + 1,
        symbol = symbol,
        labelEn = labelEn,
        labelFa = labelFa,
    )

    /** Builds an exposure die from symbol counts, blank first in canonical order. */
    private fun exposureKind(
        id: String,
        labelEn: String,
        labelFa: String,
        blanks: Int,
        wounds: Int,
        frostbite: Int,
        bitten: Int,
    ): DowDieKind {
        val symbols = buildList {
            repeat(blanks) { add(DowDieSymbol.BLANK) }
            repeat(wounds) { add(DowDieSymbol.WOUND) }
            repeat(frostbite) { add(DowDieSymbol.FROSTBITE) }
            repeat(bitten) { add(DowDieSymbol.BITTEN) }
        }
        val faces = symbols.mapIndexed { index, symbol ->
            exposureFace(
                kind = id,
                index = index,
                symbol = symbol,
                labelEn = when (symbol) {
                    DowDieSymbol.BLANK -> "Blank"
                    DowDieSymbol.WOUND -> "Bleeding"
                    DowDieSymbol.FROSTBITE -> "Frostbite"
                    DowDieSymbol.BITTEN -> "Bitten"
                    else -> symbol.name
                },
                labelFa = when (symbol) {
                    DowDieSymbol.BLANK -> "خالی"
                    DowDieSymbol.WOUND -> "خون‌ریزی"
                    DowDieSymbol.FROSTBITE -> "سرمازدگی"
                    DowDieSymbol.BITTEN -> "گاز گرفته"
                    else -> symbol.name
                },
            )
        }
        return DowDieKind(
            id = id,
            labelEn = labelEn,
            labelFa = labelFa,
            dieClass = DowDieClass.EXPOSURE,
            sides = faces.size,
            faces = faces,
        )
    }

    private fun spreadKind(
        id: String,
        labelEn: String,
        labelFa: String,
        blanks: Int,
        bitten: Int,
    ): DowDieKind {
        val symbols = List(blanks) { DowDieSymbol.BLANK } + List(bitten) { DowDieSymbol.BITTEN }
        val faces = symbols.mapIndexed { index, symbol ->
            exposureFace(
                kind = id,
                index = index,
                symbol = symbol,
                labelEn = if (symbol == DowDieSymbol.BLANK) "Blank" else "Bitten",
                labelFa = if (symbol == DowDieSymbol.BLANK) "خالی" else "گاز گرفته",
            )
        }
        return DowDieKind(
            id = id,
            labelEn = labelEn,
            labelFa = labelFa,
            dieClass = DowDieClass.BITE_SPREAD,
            sides = faces.size,
            faces = faces,
        )
    }

    // -----------------------------------------------------------------------
    // Catalog
    // -----------------------------------------------------------------------

    const val ACTION_STANDARD = "ACTION_STANDARD"
    const val ACTION_REINFORCED = "ACTION_REINFORCED"
    const val ACTION_BLESSED = "ACTION_BLESSED"
    const val ACTION_CURSED = "ACTION_CURSED"

    const val EXPOSURE_STANDARD = "EXPOSURE_STANDARD"
    const val EXPOSURE_MILD = "EXPOSURE_MILD"
    const val EXPOSURE_COLD_SNAP = "EXPOSURE_COLD_SNAP"
    const val EXPOSURE_BLOODBATH = "EXPOSURE_BLOODBATH"
    const val EXPOSURE_WHITEOUT = "EXPOSURE_WHITEOUT"
    const val EXPOSURE_PLAGUE = "EXPOSURE_PLAGUE"

    const val BITE_SPREAD_STANDARD = "BITE_SPREAD_STANDARD"
    const val BITE_SPREAD_SLOW = "BITE_SPREAD_SLOW"
    const val BITE_SPREAD_FAST = "BITE_SPREAD_FAST"

    const val PROFILE_STANDARD = "STANDARD"
    const val PROFILE_FIRST_NIGHT = "FIRST_NIGHT"
    const val PROFILE_COLD_SNAP = "COLD_SNAP"
    const val PROFILE_BLOODBATH = "BLOODBATH"
    const val PROFILE_WHITEOUT = "WHITEOUT"
    const val PROFILE_PLAGUE = "PLAGUE"

    val kinds: Map<String, DowDieKind> = listOf(
        actionKind(ACTION_STANDARD, "Action d6", "تاس اقدام d6", listOf(1, 2, 3, 4, 5, 6)),
        actionKind(ACTION_REINFORCED, "Reinforced d8", "تاس تقویت‌شده d8", (1..8).toList()),
        actionKind(
            ACTION_BLESSED,
            "Blessed d10",
            "تاس برکت‌یافته d10",
            listOf(1, 2, 3, 4, 5, 6, 6, 7, 7, 8),
        ),
        actionKind(ACTION_CURSED, "Cursed d8", "تاس نفرین‌شده d8", listOf(1, 1, 2, 2, 3, 3, 4, 6)),
        exposureKind(EXPOSURE_STANDARD, "Exposure d12", "تاس مواجهه d12", blanks = 6, wounds = 3, frostbite = 2, bitten = 1),
        exposureKind(EXPOSURE_MILD, "Mild exposure d16", "مواجهه ملایم d16", blanks = 10, wounds = 3, frostbite = 2, bitten = 1),
        exposureKind(EXPOSURE_COLD_SNAP, "Cold snap d16", "سرمای ناگهانی d16", blanks = 5, wounds = 5, frostbite = 5, bitten = 1),
        exposureKind(EXPOSURE_BLOODBATH, "Bloodbath d12", "قتل‌عام d12", blanks = 4, wounds = 5, frostbite = 1, bitten = 2),
        exposureKind(EXPOSURE_WHITEOUT, "Whiteout d16", "سفیدکور d16", blanks = 4, wounds = 4, frostbite = 5, bitten = 3),
        exposureKind(EXPOSURE_PLAGUE, "Plague d16", "طاعون d16", blanks = 6, wounds = 3, frostbite = 2, bitten = 5),
        spreadKind(BITE_SPREAD_STANDARD, "Bite spread d12", "گسترش گاز d12", blanks = 6, bitten = 6),
        spreadKind(BITE_SPREAD_SLOW, "Slow bite d12", "گاز کند d12", blanks = 8, bitten = 4),
        spreadKind(BITE_SPREAD_FAST, "Fast bite d8", "گاز سریع d8", blanks = 3, bitten = 5),
    ).associateBy { it.id }

    val profiles: Map<String, DowDiceProfile> = listOf(
        DowDiceProfile(PROFILE_STANDARD, ACTION_STANDARD, EXPOSURE_STANDARD),
        DowDiceProfile(PROFILE_FIRST_NIGHT, ACTION_STANDARD, EXPOSURE_MILD),
        DowDiceProfile(PROFILE_COLD_SNAP, ACTION_STANDARD, EXPOSURE_COLD_SNAP),
        DowDiceProfile(PROFILE_BLOODBATH, ACTION_REINFORCED, EXPOSURE_BLOODBATH),
        DowDiceProfile(PROFILE_WHITEOUT, ACTION_BLESSED, EXPOSURE_WHITEOUT),
        DowDiceProfile(PROFILE_PLAGUE, ACTION_STANDARD, EXPOSURE_PLAGUE),
    ).associateBy { it.id }

    fun kind(id: String?): DowDieKind = kinds[id] ?: kinds.getValue(ACTION_STANDARD)

    fun profile(id: String?): DowDiceProfile = profiles[id] ?: profiles.getValue(PROFILE_STANDARD)

    fun spreadKindFor(profileId: String?, exposureKindId: String): String {
        val configured = profile(profileId).biteSpreadKindId
        return if (configured == DowDiceProfile.INHERIT || configured.isBlank()) exposureKindId else configured
    }

    /** The exposure kind a survivor rolls for a cause, before any explicit override. */
    fun exposureKindForProfile(profileId: String?): String = profile(profileId).exposureKindId

    fun symbolOf(name: String?): DowDieSymbol? =
        if (name == null) null else DowDieSymbol.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }

    /**
     * Translates a survivor's printed policies into the probability policy. Spread immunity is
     * deliberately not applied here: it protects the survivor from *other* chains, not from the
     * chain their own bite would start.
     */
    fun policyFor(def: DowSurvivorDef?): DowExposurePolicy {
        if (def == null) return DowExposurePolicy()
        val override = def.exposureFaceOverride.mapNotNull { (from, to) ->
            val fromSymbol = symbolOf(from) ?: return@mapNotNull null
            val toSymbol = symbolOf(to) ?: return@mapNotNull null
            fromSymbol to toSymbol
        }.toMap()
        return DowExposurePolicy(
            woundLimit = def.woundLimit,
            biteToWound = def.bitePolicy == DowSurvivorDef.POLICY_TO_WOUND ||
                def.abilityKind == com.example.games.deadofwinter.model.DowAbilityKind.BITE_TO_WOUND,
            frostbiteToWound = def.frostbitePolicy == DowSurvivorDef.POLICY_TO_WOUND ||
                def.abilityKind == com.example.games.deadofwinter.model.DowAbilityKind.FROSTBITE_TO_WOUND,
            faceOverride = override,
        )
    }

    /** True when this survivor can receive a spread bite from someone else's chain. */
    fun canReceiveSpread(def: DowSurvivorDef?): Boolean {
        if (def == null) return true
        return def.biteSpreadPolicy != DowSurvivorDef.POLICY_IGNORED &&
            def.biteSpreadPolicy != DowSurvivorDef.POLICY_IMMUNE &&
            def.abilityKind != com.example.games.deadofwinter.model.DowAbilityKind.BITE_SPREAD_IMMUNE
    }

    // -----------------------------------------------------------------------
    // Probability functions
    // -----------------------------------------------------------------------

    private fun count(kind: DowDieKind, symbol: DowDieSymbol): Int = kind.faces.count { it.symbol == symbol }

    fun odds(kindId: String, faceOverride: Map<DowDieSymbol, DowDieSymbol> = emptyMap()): DowExposureOdds {
        val kind = kind(kindId)
        if (kind.faces.isEmpty()) {
            return DowExposureOdds(kind.id, kind.sides, 0.0, 0.0, 0.0, 0.0, 0.0)
        }
        val n = kind.faces.size.toDouble()
        val adjusted = kind.faces.map { faceOverride[it.symbol] ?: it.symbol }
        val blanks = adjusted.count { it == DowDieSymbol.BLANK }
        val wounds = adjusted.count { it == DowDieSymbol.WOUND }
        val frost = adjusted.count { it == DowDieSymbol.FROSTBITE }
        val bites = adjusted.count { it == DowDieSymbol.BITTEN }
        val pWound = wounds / n
        val pFrost = frost / n
        return DowExposureOdds(
            kindId = kind.id,
            sides = kind.sides,
            pBlank = blanks / n,
            pWound = pWound,
            pFrostbite = pFrost,
            pBitten = bites / n,
            expectedWoundTokens = pWound + pFrost,
        )
    }

    /** P(rank >= threshold) for an action die. */
    fun pAtLeast(kindId: String, threshold: Int): Double {
        val kind = kind(kindId)
        if (kind.faces.isEmpty()) return 0.0
        return kind.faces.count { it.rank >= threshold }.toDouble() / kind.faces.size
    }

    /** E[extra chain deaths] for m other eligible survivors at the location. */
    fun expectedChainDeaths(spreadKindId: String, othersAtLocation: Int): Double {
        if (othersAtLocation <= 0) return 0.0
        val q = 1.0 - odds(spreadKindId).pBlank
        if (q <= 0.0) return 0.0
        if (q >= 1.0) return othersAtLocation.toDouble()
        return q * (1.0 - q.pow(othersAtLocation.toDouble())) / (1.0 - q)
    }

    /**
     * Expected deaths from one exposure roll for a survivor at [currentWounds].
     *
     * `m=2` other eligible survivors, `W=woundLimit`; policy adjustments are applied before the
     * formula so Hugo/Sparky/Harman/Buddy all pay the printed cost.
     */
    fun expectedDeaths(
        kindId: String,
        currentWounds: Int,
        othersAtLocation: Int,
        policy: DowExposurePolicy = DowExposurePolicy(),
        spreadKindId: String = DowDiceProfile.INHERIT,
    ): Double {
        val base = odds(kindId, policy.faceOverride)
        val spread = if (spreadKindId == DowDiceProfile.INHERIT) kindId else spreadKindId
        // `othersAtLocation` is expected to exclude survivors who ignore/immune the spread; the
        // victim's own spread policy must not reduce the chain their bite would start.
        val m = othersAtLocation.coerceAtLeast(0)
        val woundTerm = base.pWound + base.pFrostbite
        val biteTerm = if (policy.biteToWound) {
            base.pBitten
        } else {
            base.pBitten * (1.0 + expectedChainDeaths(spread, m))
        }
        val woundDeath = if (currentWounds >= policy.woundLimit - 1) woundTerm else 0.0
        return woundDeath + biteTerm
    }

    // -----------------------------------------------------------------------
    // Rolling
    // -----------------------------------------------------------------------

    fun roll(kindId: String, random: Random): DowDieResult {
        val kind = kind(kindId)
        require(kind.faces.isNotEmpty()) { "Die kind $kindId has no faces" }
        val face = kind.faces[random.nextInt(kind.faces.size)]
        return DowDieResult(
            dieId = "roll_${kind.id}_${face.id}",
            kindId = kind.id,
            faceId = face.id,
            rank = face.rank,
            symbol = face.symbol,
            sides = kind.sides,
        )
    }

    fun faceForRank(kindId: String, rank: Int): DowDieFace? =
        kind(kindId).faces.firstOrNull { it.rank == rank }

    /** Legacy view of a player's dice: `dice` when present, otherwise the two Int mirrors. */
    fun legacyDice(player: DowPlayerState): List<DowDieInstance> {
        if (player.dice.isNotEmpty()) return player.dice
        val standard = kind(ACTION_STANDARD)
        val unused = player.unusedDice.mapIndexed { index, rank ->
            DowDieInstance(
                id = "die_${player.id}_$index",
                kindId = standard.id,
                faceId = standard.faces.getOrNull(rank - 1)?.id ?: standard.faces.first().id,
                rank = rank,
                spent = false,
            )
        }
        val used = player.usedDice.mapIndexed { index, rank ->
            DowDieInstance(
                id = "die_${player.id}_u$index",
                kindId = standard.id,
                faceId = standard.faces.getOrNull(rank - 1)?.id ?: standard.faces.first().id,
                rank = rank,
                spent = true,
            )
        }
        return unused + used
    }

    fun maxRank(kindId: String): Int = kind(kindId).maxRank

    /** Maps a die symbol to the legacy persisted `DowDiceRoll.face` value. */
    fun legacyFaceName(symbol: DowDieSymbol): String? = when (symbol) {
        DowDieSymbol.BLANK -> "BLANK"
        DowDieSymbol.WOUND -> "WOUND"
        DowDieSymbol.FROSTBITE -> "FROSTBITE"
        DowDieSymbol.BITTEN -> "BITTEN"
        DowDieSymbol.PIP, DowDieSymbol.STAR -> null
    }
}
