package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowCrisisDef
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowSecretObjectiveDef
import com.example.games.deadofwinter.model.DowSurvivorDef
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Authentic physical Dead of Winter Survivor Card:
 * distressed snowdrift parchment stock, Influence shield, Attack/Search die thresholds,
 * wound/frostbite slots, current location stamp, equipped gear, and printed ability box.
 */
@Composable
fun DowPhysicalSurvivorCard(
    survivor: DowSurvivorState,
    def: DowSurvivorDef,
    playerColorIndex: Int,
    selected: Boolean,
    selectedDieValue: Int?,
    strings: DowStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Full-width layout for the vertical footer roster; the default keeps the standalone card size. */
    fullWidth: Boolean = false,
) {
    val canAttackWithDie = selectedDieValue != null && selectedDieValue >= def.attack
    val canSearchWithDie = selectedDieValue != null && selectedDieValue >= def.search
    val name = if (strings.isPersian) def.nameFa else def.name
    val role = if (strings.isPersian) def.roleFa else def.role
    val locationName = DowBoard.nameFor(survivor.locationId, strings.isPersian)

    Surface(
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier.width(214.dp))
            .shadow(if (selected) 8.dp else 3.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("dow_survivor_card_${survivor.instanceId}"),
        shape = RoundedCornerShape(14.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(
            width = if (selected) 2.6.dp else 1.5.dp,
            color = when {
                selected -> BurnishedGold
                survivor.isAtDeathThreshold() -> DeadOfWinterPalette.BiohazardCrimson
                survivor.frostbite > 0 -> DeadOfWinterPalette.FrostbiteCyan
                else -> DeadOfWinterPalette.SnowdriftPaperEdge
            },
        ),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column {
            // Top dark slate header bar with Influence shield
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeadOfWinterPalette.SurvivorHeaderSlate)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DowSurvivorPortraitMedallion(
                    cardId = def.id,
                    displayName = def.name,
                    playerColorIndex = playerColorIndex,
                    size = 44.dp,
                    selected = selected,
                    influence = survivor.influence,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (survivor.isLeader) "★ $name" else name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = DeadOfWinterPalette.SnowdriftPaper,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = role,
                        style = MaterialTheme.typography.labelSmall,
                        color = DeadOfWinterPalette.GlacierIce,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Printed Special Ability Box — pinned directly under the header so the footer
                // Survivors tab always shows it first, above the stats and location stamp.
                // Always the active language from the printed DowSurvivors definition.
                if (def.abilityText.isNotBlank() || def.abilityTextFa.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = strings.ability.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = if (strings.isPersian) 0.sp else 0.5.sp,
                                ),
                                color = DeadOfWinterPalette.CrossroadsHeaderAmber,
                                maxLines = 1,
                            )
                            // Show only the active language: the app has one UI language,
                            // and printing both readings on every card doubles the text.
                            val abilityBody = if (strings.isPersian) {
                                def.abilityTextFa.ifBlank { def.abilityText }
                            } else {
                                def.abilityText.ifBlank { def.abilityTextFa }
                            }
                            if (abilityBody.isNotBlank()) {
                                Text(
                                    text = abilityBody,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.sp,
                                        lineHeight = if (strings.isPersian) 15.sp else 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        textDirection = if (strings.isPersian) {
                                            TextDirection.Rtl
                                        } else {
                                            TextDirection.Ltr
                                        },
                                    ),
                                    color = DeadOfWinterPalette.WeatheredInk,
                                    modifier = Modifier.testTag(
                                        if (strings.isPersian) {
                                            "dow_survivor_ability_fa_${survivor.instanceId}"
                                        } else {
                                            "dow_survivor_ability_en_${survivor.instanceId}"
                                        },
                                    ),
                                )
                            }
                        }
                    }
                }

                // Attack & Search Threshold Badges (matching real card circles)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StatThresholdBadge(
                        icon = Icons.Default.Gavel,
                        label = strings.attackStat,
                        value = "${strings.digit(def.attack)}+",
                        highlighted = canAttackWithDie,
                        tint = DeadOfWinterPalette.BiohazardCrimson,
                        modifier = Modifier.weight(1f),
                    )
                    StatThresholdBadge(
                        icon = Icons.Default.Search,
                        label = strings.searchStat,
                        value = "${strings.digit(def.search)}+",
                        highlighted = canSearchWithDie,
                        tint = DeadOfWinterPalette.GlacierIceDeep,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Location stamp
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = DeadOfWinterPalette.WeatheredInkMuted,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = locationName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = DeadOfWinterPalette.WeatheredInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Wound & Frostbite tracker — tappable chips with a parchment mechanics popover.
                DowTrayStatusHint(
                    titleEn = "Wounds, frostbite & despair",
                    titleFa = "زخم، سرمازدگی و ناامیدی",
                    bodyEn = "Wounds and frostbite fill the printed injury slots; despair counts toward the same limit. At the limit the survivor dies. Frostbite adds 1 wound during the colony phase. Right now: " +
                        "${strings.digit(survivor.wounds)} wound(s), ${strings.digit(survivor.frostbite)} frostbite, " +
                        "${strings.digit(survivor.despair)} despair — limit ${strings.digit(survivor.woundLimit)}.",
                    bodyFa = "زخم و سرمازدگی خانه‌های جراحت را پر می‌کنند و ناامیدی هم به همان سقف شمرده می‌شود. با رسیدن به سقف بازمانده می‌میرد. سرمازدگی در مرحله کلنی ۱ زخم اضافه می‌کند. اکنون: " +
                        "${strings.digit(survivor.wounds)} زخم، ${strings.digit(survivor.frostbite)} سرمازدگی، " +
                        "${strings.digit(survivor.despair)} ناامیدی — سقف ${strings.digit(survivor.woundLimit)}.",
                    strings = strings,
                    testTag = "dow_status_hint_injuries_${survivor.instanceId}",
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    DowWoundFrostbiteTracker(
                        survivor = survivor,
                        strings = strings,
                        compact = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (survivor.equippedItemIds.isNotEmpty()) {
                    val gearDefs = survivor.equippedItemIds.mapNotNull { DowContent.itemById(it) }
                    val gearNames = gearDefs.joinToString(" · ") { if (strings.isPersian) it.nameFa else it.name }
                    DowTrayStatusHint(
                        titleEn = "Equipped gear",
                        titleFa = "تجهیزات همراه",
                        bodyEn = "Equipped gear stays attached to this survivor and adds its printed Attack, Search and Influence bonuses. It is not in your hand. Right now: ${gearDefs.joinToString(" · ") { it.name }}.",
                        bodyFa = "تجهیزات به این بازمانده چسبیده می‌مانند و پاداش‌های چاپ‌شده حمله، جست‌وجو و نفوذ را اضافه می‌کنند. در دست شما نیستند. اکنون: ${gearDefs.joinToString(" · ") { it.nameFa }}.",
                        strings = strings,
                        testTag = "dow_status_hint_equipped_${survivor.instanceId}",
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "${strings.equipped}: $gearNames",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DeadOfWinterPalette.GlacierIceDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            }
            DowRedTintedParchmentOverlay(
                wounds = survivor.wounds,
                frostbite = survivor.frostbite,
                despair = survivor.despair,
                woundLimit = survivor.woundLimit,
                isDead = survivor.isDead,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun StatThresholdBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    highlighted: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = if (highlighted) BurnishedGoldBright.copy(alpha = 0.35f) else tint.copy(alpha = 0.12f),
        border = BorderStroke(if (highlighted) 1.5.dp else 1.dp, if (highlighted) BurnishedGold else tint.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(13.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = DeadOfWinterPalette.WeatheredInk,
                maxLines = 1,
            )
        }
    }
}

/**
 * Authentic physical Dead of Winter Item Card.
 */
@Composable
fun DowPhysicalItemCard(
    item: DowItemDef,
    selected: Boolean,
    matchesCrisis: Boolean,
    strings: DowStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Full-width layout for the vertical footer hand; the default keeps the standalone card size. */
    fullWidth: Boolean = false,
) {
    val primarySymbol = item.symbols.firstOrNull()
    val accent = primarySymbol?.let(::dowSymbolColor) ?: DeadOfWinterPalette.SymbolJunk
    val title = if (strings.isPersian) item.nameFa else item.name
    val body = if (strings.isPersian) item.textFa.ifBlank { item.equipTextFa } else item.text.ifBlank { item.equipText }

    Surface(
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier.width(156.dp))
            .shadow(if (selected) 6.dp else 2.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("dow_item_card_${item.id}"),
        shape = RoundedCornerShape(12.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(
            width = if (selected) 2.4.dp else 1.2.dp,
            color = when {
                selected -> BurnishedGold
                matchesCrisis -> DeadOfWinterPalette.MoraleSafeJade
                else -> DeadOfWinterPalette.SnowdriftPaperEdge
            },
        ),
    ) {
        Column {
            // Unified GuildHall framed painted card art (matching Terraforming Mars cards)
            DowFramedCardArtBanner(
                artRes = DowCardArtCatalog.itemArtworkRes(item),
                contentDescription = title,
                height = 88.dp,
                cornerRadius = 0.dp,
                borderColor = accent.copy(alpha = 0.45f),
                tintGlaze = DowCardArtCatalog.itemTintColor(item.kind),
                scrimAlpha = 0.84f,
                testTag = "dow_item_art_${item.id}",
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (primarySymbol != null) {
                        Icon(
                            imageVector = dowSymbolIcon(primarySymbol),
                            contentDescription = dowSymbolLabel(primarySymbol, strings),
                            tint = DeadOfWinterPalette.SnowdriftPaper,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = primarySymbol?.let { dowSymbolLabel(it, strings) } ?: strings.noSymbol,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = DeadOfWinterPalette.SnowdriftPaper,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (matchesCrisis) {
                        Surface(shape = CircleShape, color = BurnishedGoldBright) {
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = DeadOfWinterPalette.WeatheredInk,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = DeadOfWinterPalette.WeatheredInk,
                    maxLines = if (fullWidth) 3 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (body.isNotBlank()) {
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                        color = DeadOfWinterPalette.WeatheredInkMuted,
                        // The full-width hand card can afford the whole printed effect; the
                        // narrow standalone card keeps its three-line summary.
                        maxLines = if (fullWidth) 8 else 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = if (item.equippable) strings.equippable else strings.discardToUse,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Physical Crisis Dossier Card showing required symbols, anonymous face-down contribution pile,
 * and fail/bonus outcomes.
 */
@Composable
fun DowPhysicalCrisisCard(
    crisis: DowCrisisDef,
    contributedCount: Int,
    requiredCount: Int,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    val title = if (strings.isPersian) crisis.titleFa else crisis.titleEn
    val narrative = if (strings.isPersian) crisis.narrativeFa else crisis.narrativeEn
    val symbolsText = crisis.preventSymbols.joinToString(" / ") { dowSymbolLabel(it, strings) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(1.8.dp, DeadOfWinterPalette.CrisisHeaderCrimson),
        shadowElevation = 4.dp,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeadOfWinterPalette.CrisisHeaderCrimson)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Default.Warning, contentDescription = strings.crisis, tint = BurnishedGoldBright, modifier = Modifier.size(18.dp))
                Text(
                    text = "${strings.crisis.uppercase()} · $title",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = DeadOfWinterPalette.SnowdriftPaper,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(shape = RoundedCornerShape(8.dp), color = DeadOfWinterPalette.BiohazardDark) {
                    Text(
                        text = strings.ratio(contributedCount, requiredCount),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = BurnishedGoldBright,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            DowFramedCardArtBanner(
                artRes = DowCardArtCatalog.crisisArtworkRes(crisis),
                contentDescription = title,
                height = 76.dp,
                cornerRadius = 0.dp,
                borderColor = DeadOfWinterPalette.CrisisHeaderCrimson.copy(alpha = 0.45f),
                tintGlaze = DeadOfWinterPalette.BiohazardCrimson,
                scrimAlpha = 0.72f,
                testTag = "dow_crisis_card_art_${crisis.id}",
            )

            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Physical anonymous face-down card pile using our painterly card back
                Box(
                    modifier = Modifier
                        .size(width = 58.dp, height = 82.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.5.dp, BurnishedGold, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    com.example.core.ui.AsyncDrawableImage(
                        resId = R.drawable.img_dow_cardback,
                        contentDescription = strings.crisis,
                        contentScale = ContentScale.Crop,
                        placeholderColor = DeadOfWinterPalette.FrostTableNight,
                        targetWidthDp = 58.dp,
                        targetHeightDp = 82.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(shape = CircleShape, color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.85f)) {
                        Text(
                            text = strings.number(contributedCount),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = BurnishedGoldBright,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${strings.t("Prevent with", "پیشگیری با")}: $symbolsText",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = DeadOfWinterPalette.CrisisHeaderCrimson,
                    )
                    Text(
                        text = narrative,
                        style = MaterialTheme.typography.bodySmall,
                        color = DeadOfWinterPalette.WeatheredInk,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = strings.t(
                            "Fail: -${crisis.failureMorale} Morale  ·  +2 Bonus: +${crisis.bonusMorale} Morale",
                            "شکست: -${strings.digit(crisis.failureMorale)} روحیه · برتری +۲: +${strings.digit(crisis.bonusMorale)} روحیه",
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = DeadOfWinterPalette.WeatheredInkMuted,
                    )
                }
            }
        }
    }
}

/**
 * Privacy-guarded Secret / Betrayer / Exiled Objective Card with tap-to-peek cover
 * displaying the authentic Dead of Winter waxed card back when concealed.
 */
@Composable
fun DowSecretObjectiveCard(
    objective: DowSecretObjectiveDef?,
    isBetrayer: Boolean,
    isExiled: Boolean,
    progressText: String,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    var revealed by remember(objective?.id) { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { revealed = !revealed }
            .testTag("dow_secret_objective_toggle"),
        shape = RoundedCornerShape(14.dp),
        color = if (revealed) DeadOfWinterPalette.SnowdriftPaper else DeadOfWinterPalette.SecretHeaderObsidian,
        border = BorderStroke(
            1.6.dp,
            when {
                revealed && isBetrayer -> DeadOfWinterPalette.BetrayerCrimson
                revealed && isExiled -> DeadOfWinterPalette.ExilePurple
                else -> BurnishedGold
            },
        ),
        shadowElevation = 3.dp,
    ) {
        if (!revealed) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                com.example.core.ui.AsyncDrawableImage(
                    resId = R.drawable.img_dow_cardback,
                    contentDescription = strings.secretObjective,
                    contentScale = ContentScale.Crop,
                    placeholderColor = DeadOfWinterPalette.SecretHeaderObsidian,
                    targetWidthDp = 44.dp,
                    targetHeightDp = 60.dp,
                    modifier = Modifier
                        .size(width = 44.dp, height = 60.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, BurnishedGold, RoundedCornerShape(6.dp)),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(16.dp))
                        Text(
                            text = strings.secretObjective,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = DeadOfWinterPalette.SnowdriftPaper,
                        )
                    }
                    Text(
                        text = strings.t("Tap to peek secretly (keep hidden from other players)", "برای مشاهده محرمانه لمس کنید (از دیگران پنهان نگه دارید)"),
                        style = MaterialTheme.typography.bodySmall,
                        color = DeadOfWinterPalette.GlacierIce,
                    )
                }
                Icon(Icons.Default.Visibility, contentDescription = strings.reveal, tint = BurnishedGoldBright)
            }
        } else {
            val headerBg = when {
                isExiled -> DeadOfWinterPalette.ExilePurple
                isBetrayer -> DeadOfWinterPalette.BetrayerCrimson
                else -> DeadOfWinterPalette.SurvivorHeaderSlate
            }
            val roleBadge = when {
                isExiled -> strings.exile
                isBetrayer -> strings.betrayer
                else -> strings.t("Loyal Survivor", "بازمانده وفادار")
            }
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerBg)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(16.dp))
                    Text(
                        text = roleBadge.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = BurnishedGoldBright,
                    )
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.VisibilityOff, contentDescription = strings.hidden, tint = DeadOfWinterPalette.SnowdriftPaper, modifier = Modifier.size(18.dp))
                }
                DowFramedCardArtBanner(
                    artRes = DowCardArtCatalog.objectiveArtworkRes(isBetrayer = isBetrayer, isExiled = isExiled),
                    contentDescription = roleBadge,
                    height = 74.dp,
                    cornerRadius = 0.dp,
                    borderColor = headerBg.copy(alpha = 0.45f),
                    tintGlaze = headerBg,
                    scrimAlpha = 0.68f,
                    testTag = "dow_secret_objective_art",
                )
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = objective?.let { if (strings.isPersian) it.titleFa else it.titleEn }
                            ?: strings.t("Co-op Mission — Complete the Main Objective", "مأموریت همکاری — تکمیل هدف اصلی"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = DeadOfWinterPalette.WeatheredInk,
                    )
                    if (objective != null) {
                        Text(
                            text = if (strings.isPersian) objective.goal.descriptionFa.ifBlank { objective.narrativeFa }
                            else objective.goal.descriptionEn.ifBlank { objective.narrativeEn },
                            style = MaterialTheme.typography.bodySmall,
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                        )
                    }
                    if (progressText.isNotBlank()) {
                        Text(
                            text = progressText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = headerBg,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Self-contained tappable status chip for the physical cards and the footer tray.
 * Keeps the visible chip exactly where it was, guarantees a >=40dp invisible touch box, and opens
 * a parchment popover that explains the status mechanically and for the current values.
 *
 * The popover is a separate [Popup], so opening it never shifts the card, the tray or the board.
 * It mirrors the [DowHelpTip] pattern: outside-tap dismiss and a 160ms fade + scale on first open.
 * Tags follow `dow_status_hint_<name>` / `dow_status_hint_popover_<name>`.
 */
@Composable
internal fun DowTrayStatusHint(
    titleEn: String,
    titleFa: String,
    bodyEn: String,
    bodyFa: String,
    strings: DowStrings,
    testTag: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    var expanded by remember { mutableStateOf(false) }
    var hasShownOnce by remember { mutableStateOf(false) }
    val popoverTag = if (testTag.startsWith("dow_status_hint_")) {
        "dow_status_hint_popover_" + testTag.removePrefix("dow_status_hint_")
    } else {
        "${testTag}_popover"
    }
    // Keep the parchment card fully on-screen near any edge or corner of the deck.
    val positionProvider = remember {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val x = anchorBounds.left
                    .coerceAtMost(windowSize.width - popupContentSize.width)
                    .coerceAtLeast(0)
                val below = anchorBounds.bottom + 6
                val y = if (below + popupContentSize.height <= windowSize.height) {
                    below
                } else {
                    (anchorBounds.top - popupContentSize.height - 6).coerceAtLeast(0)
                }
                return IntOffset(x, y)
            }
        }
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable {
                haptics.cardTap()
                expanded = !expanded
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        content()

        if (expanded) {
            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true),
            ) {
                var appeared by remember { mutableStateOf(false) }
                val animateEntrance = remember { !hasShownOnce }
                LaunchedEffect(Unit) {
                    appeared = true
                    hasShownOnce = true
                }
                AnimatedVisibility(
                    visible = appeared,
                    enter = if (animateEntrance) {
                        fadeIn(animationSpec = tween(durationMillis = 160)) +
                            scaleIn(
                                initialScale = 0.96f,
                                animationSpec = tween(durationMillis = 160),
                            )
                    } else {
                        EnterTransition.None
                    },
                    exit = ExitTransition.None,
                ) {
                    Surface(
                        modifier = Modifier
                            .widthIn(min = 220.dp, max = 290.dp)
                            .testTag(popoverTag),
                        shape = RoundedCornerShape(14.dp),
                        color = DeadOfWinterPalette.SnowdriftPaper,
                        border = BorderStroke(1.4.dp, BurnishedGold),
                        shadowElevation = 10.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = strings.t(titleEn, titleFa),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = DeadOfWinterPalette.CrossroadsHeaderAmber,
                            )
                            Text(
                                text = strings.t(bodyEn, bodyFa),
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                color = DeadOfWinterPalette.WeatheredInk,
                            )
                            Text(
                                text = strings.t("Tap outside to close.", "برای بستن بیرون را لمس کنید."),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = DeadOfWinterPalette.WeatheredInkMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}
