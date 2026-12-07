package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.profile.PixelAvatarImage
import com.example.games.chinatown.model.GameMode
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAbilityKind
import com.example.games.deadofwinter.model.DowCrisisDef
import com.example.games.deadofwinter.model.DowCrossroadsDef
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.model.DowLogEntry
import com.example.games.deadofwinter.model.DowMainObjectiveEvaluation
import com.example.games.deadofwinter.model.DowObjectiveDef
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSecretObjectiveEvaluation
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowSurvivorDef
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.model.DowSymbol
import com.example.games.deadofwinter.model.DowVictoryType
import com.example.games.deadofwinter.ui.DowMotion
import com.example.games.deadofwinter.ui.DowPaperStock
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import com.example.games.deadofwinter.ui.DowType
import com.example.games.deadofwinter.ui.dowReveal
import com.example.games.deadofwinter.ui.rememberDowMotion
import com.example.games.deadofwinter.viewmodel.DowUiState
import kotlin.math.abs

/*
 * The Frostline Ledger's back matter: the card archive, the after-action ledger, the record book
 * and the colony debrief. Everything is paper: card fronts in a specimen grid, ruled ledger rows,
 * stamped totals and one wax seal at the end. No text walls below the 11sp floor.
 */

enum class DowArchiveTab { RULES, STORIES, CHARACTERS, CROSSROADS, ITEMS, CRISES }

// ===========================================================================
// Small ledger vocabulary
// ===========================================================================

@Composable
private fun LedgerStamp(
    text: String,
    color: Color,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    rotation: Float = -2f,
    filled: Boolean = false,
) {
    val shape = RoundedCornerShape(2.dp)
    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = rotation }
            .then(if (filled) Modifier.background(color, shape) else Modifier)
            .border(1.2.dp, color, shape)
            .padding(horizontal = 5.dp, vertical = 2.dp),
    ) {
        Text(
            text.uppercase(),
            color = if (filled) {
                if (color.luminance() > 0.18f) DowTokens.Ink else DowTokens.Bone
            } else {
                color
            },
            style = DowType.stamp(strings.isPersian).copy(
                fontSize = 9.sp,
                letterSpacing = if (strings.isPersian) 0.sp else 1.1.sp,
            ),
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}

@Composable
private fun LedgerRule(modifier: Modifier = Modifier, alpha: Float = 0.24f) {
    Canvas(modifier.fillMaxWidth().height(1.dp)) {
        drawLine(DowTokens.Ink.copy(alpha = alpha), Offset.Zero, Offset(size.width, 0f), 1f)
    }
}

@Composable
private fun LedgerTear(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(8.dp)) {
        drawLine(
            DowTokens.Ink.copy(alpha = 0.45f),
            Offset(0f, size.height / 2f),
            Offset(size.width, size.height / 2f),
            1f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f),
        )
    }
}

@Composable
private fun LedgerAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    accent: Color = DowTokens.Oxblood,
    strings: DowStrings,
) {
    val shape = RoundedCornerShape(4.dp)
    val bg = when {
        !enabled -> DowTokens.ParchmentDark.copy(alpha = 0.35f)
        primary -> accent
        else -> DowTokens.Bone
    }
    val fg = when {
        !enabled -> DowTokens.Ink.copy(alpha = 0.42f)
        primary -> if (accent.luminance() > 0.18f) DowTokens.Ink else DowTokens.Bone
        else -> DowTokens.Ink
    }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, if (primary) accent else DowTokens.Ink.copy(alpha = 0.42f), shape)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .semantics {
                role = Role.Button
                contentDescription = label
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = fg,
            style = DowType.label(strings.isPersian).copy(fontSize = 12.sp),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LedgerLabel(text: String, strings: DowStrings, color: Color = DowTokens.Oxblood) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.width(4.dp).height(14.dp).background(color, RoundedCornerShape(1.dp)))
        Text(
            text.uppercase(),
            color = color,
            style = DowType.stamp(strings.isPersian).copy(
                fontSize = 9.sp,
                letterSpacing = if (strings.isPersian) 0.sp else 1.2.sp,
            ),
        )
    }
}

@Composable
private fun LedgerRow(label: String, value: String, strings: DowStrings, accent: Color = DowTokens.Ink) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                modifier = Modifier.weight(1f),
            )
            Text(
                value,
                color = accent,
                style = DowType.instrument(strings.isPersian).copy(fontSize = 12.sp),
                maxLines = 1,
            )
        }
        Canvas(Modifier.fillMaxWidth().height(1.dp)) {
            drawLine(DowTokens.Ink.copy(alpha = 0.14f), Offset.Zero, Offset(size.width, 0f), 1f)
        }
    }
}

@Composable
private fun ArchiveHeader(title: String, subtitle: String, strings: DowStrings, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .background(DowTokens.Ink)
            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.width(6.dp).height(38.dp).background(DowTokens.Brass, RoundedCornerShape(1.dp)))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = DowTokens.Bone,
                style = DowType.cardTitle(strings.isPersian).copy(fontSize = 20.sp, lineHeight = 24.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                color = DowTokens.Parchment.copy(alpha = 0.72f),
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .semantics {
                    role = Role.Button
                    contentDescription = strings.close
                }
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(DowTokens.Oxblood)
                    .border(1.dp, DowTokens.Bone.copy(alpha = 0.32f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(15.dp)) {
                    drawLine(DowTokens.Bone, Offset.Zero, Offset(size.width, size.height), 1.8f, StrokeCap.Round)
                    drawLine(DowTokens.Bone, Offset(size.width, 0f), Offset(0f, size.height), 1.8f, StrokeCap.Round)
                }
            }
        }
    }
}

// ===========================================================================
// Archive catalog
// ===========================================================================

@Composable
fun DowArchiveDialog(
    strings: DowStrings,
    initialTab: DowArchiveTab = DowArchiveTab.STORIES,
    onDismiss: () -> Unit,
) {
    var tab by remember { mutableStateOf(initialTab) }
    var setFilter by remember { mutableStateOf<DowSet?>(null) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            DowPaper(
                modifier = Modifier
                    .widthIn(max = 1180.dp)
                    .fillMaxWidth(0.97f)
                    .fillMaxHeight(0.95f)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                stock = DowPaperStock.MANILA,
                elevation = 20.dp,
                handlingSeed = tab.ordinal * 31 + 1954,
            ) {
                Column(Modifier.fillMaxSize()) {
                    ArchiveHeader(
                        title = strings.t("The Card Archive", "بایگانی کارت‌ها"),
                        subtitle = strings.t(
                            "Every story, survivor, crossroads, item and crisis in the box",
                            "همه داستان‌ها، بازمانده‌ها، چهارراه‌ها، کالاها و بحران‌های جعبه",
                        ),
                        strings = strings,
                        onDismiss = onDismiss,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .background(DowTokens.Ink.copy(alpha = 0.06f))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ArchiveTab(DowArchiveTab.RULES, strings.rules, tab, strings) {
                            tab = DowArchiveTab.RULES
                            selectedId = null
                        }
                        ArchiveTab(DowArchiveTab.STORIES, strings.stories, tab, strings) {
                            tab = DowArchiveTab.STORIES
                            selectedId = null
                        }
                        ArchiveTab(DowArchiveTab.CHARACTERS, strings.characters, tab, strings) {
                            tab = DowArchiveTab.CHARACTERS
                            selectedId = null
                        }
                        ArchiveTab(DowArchiveTab.CROSSROADS, strings.crossroads, tab, strings) {
                            tab = DowArchiveTab.CROSSROADS
                            selectedId = null
                        }
                        ArchiveTab(DowArchiveTab.ITEMS, strings.items, tab, strings) {
                            tab = DowArchiveTab.ITEMS
                            selectedId = null
                        }
                        ArchiveTab(DowArchiveTab.CRISES, strings.crisis, tab, strings) {
                            tab = DowArchiveTab.CRISES
                            selectedId = null
                        }
                    }
                    if (tab != DowArchiveTab.RULES) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SetFilter(strings.t("All sets", "همه مجموعه‌ها"), setFilter == null, strings) {
                                setFilter = null
                                selectedId = null
                            }
                            DowSet.entries.forEach { set ->
                                SetFilter(
                                    label = if (strings.isPersian) set.labelFa else set.labelEn,
                                    selected = setFilter == set,
                                    strings = strings,
                                ) {
                                    setFilter = set
                                    selectedId = null
                                }
                            }
                        }
                    }
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                        val detailBeside = maxWidth >= 1000.dp
                        if (tab == DowArchiveTab.RULES) {
                            RulesArchive(strings)
                        } else if (detailBeside) {
                            Row(Modifier.fillMaxSize()) {
                                Box(Modifier.weight(1f).fillMaxHeight()) {
                                    CatalogGrid(
                                        tab = tab,
                                        strings = strings,
                                        setFilter = setFilter,
                                        selectedId = selectedId,
                                        compact = false,
                                        onSelect = { selectedId = it },
                                    )
                                }
                                Box(
                                    Modifier
                                        .width(340.dp)
                                        .fillMaxHeight()
                                        .padding(start = 8.dp),
                                ) {
                                    ArchiveDetailPane(tab, selectedId, strings) { selectedId = null }
                                }
                            }
                        } else {
                            CatalogGrid(
                                tab = tab,
                                strings = strings,
                                setFilter = setFilter,
                                selectedId = selectedId,
                                compact = maxWidth < 600.dp,
                                onSelect = { selectedId = it },
                            )
                            selectedId?.let { id ->
                                ArchiveDetailDialog(
                                    tab = tab,
                                    id = id,
                                    strings = strings,
                                    onDismiss = { selectedId = null },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveTab(
    value: DowArchiveTab,
    label: String,
    active: DowArchiveTab,
    strings: DowStrings,
    onClick: () -> Unit,
) {
    val selected = value == active
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
            .background(if (selected) DowTokens.PaperIndex else DowTokens.Ink.copy(alpha = 0.05f))
            .border(
                1.dp,
                if (selected) DowTokens.Oxblood else DowTokens.Ink.copy(alpha = 0.22f),
                RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) DowTokens.Oxblood else DowTokens.InkMuted,
            style = DowType.label(strings.isPersian).copy(
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Black else FontWeight.Bold,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun SetFilter(label: String, selected: Boolean, strings: DowStrings, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (selected) DowTokens.Ink else DowTokens.Bone.copy(alpha = 0.55f))
            .border(
                1.dp,
                if (selected) DowTokens.Ink else DowTokens.Ink.copy(alpha = 0.20f),
                RoundedCornerShape(3.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) DowTokens.Bone else DowTokens.InkMuted,
            style = DowType.label(strings.isPersian).copy(fontSize = 11.sp),
            maxLines = 1,
        )
    }
}

@Composable
private fun CatalogGrid(
    tab: DowArchiveTab,
    strings: DowStrings,
    setFilter: DowSet?,
    selectedId: String?,
    compact: Boolean,
    onSelect: (String) -> Unit,
) {
    val columns = if (compact) 2 else 4
    when (tab) {
        DowArchiveTab.STORIES -> {
            val stories = remember(setFilter) {
                DowContent.storyArchiveScenarios().filter { setFilter == null || it.set == setFilter }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                gridItems(stories, key = { it.id }) { story ->
                    StorySpecimen(story, strings, selectedId == story.id) { onSelect(story.id) }
                }
            }
        }
        DowArchiveTab.CHARACTERS -> {
            val survivors = remember(setFilter) {
                DowContent.characterArchive().filter { setFilter == null || it.set == setFilter }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                gridItems(survivors, key = { it.id }) { survivor ->
                    DowSurvivorCardFace(
                        def = survivor,
                        state = archiveSurvivorState(survivor),
                        playerColor = DowTokens.Steel,
                        strings = strings,
                        modifier = Modifier.fillMaxWidth(),
                        selected = selectedId == survivor.id,
                        onClick = { onSelect(survivor.id) },
                    )
                }
            }
        }
        DowArchiveTab.CROSSROADS -> {
            val cards = remember(setFilter) {
                DowContent.crossroadsArchive().filter { setFilter == null || it.set == setFilter }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                gridItems(cards, key = { it.id }) { card ->
                    Box(Modifier.fillMaxWidth()) {
                        DowCrossroadsCardFace(
                            card = card,
                            strings = strings,
                            modifier = Modifier.fillMaxWidth(),
                            onChoose = {},
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .then(
                                    if (selectedId == card.id) {
                                        Modifier.border(2.dp, DowTokens.Brass, RoundedCornerShape(6.dp))
                                    } else {
                                        Modifier
                                    },
                                )
                                .semantics {
                                    role = Role.Button
                                    contentDescription = if (strings.isPersian) card.titleFa else card.titleEn
                                }
                                .clickable { onSelect(card.id) },
                        )
                    }
                }
            }
        }
        DowArchiveTab.ITEMS -> {
            val items = remember(setFilter) {
                DowContent.items.filter { setFilter == null || it.set == setFilter }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                gridItems(items, key = { it.id }) { item ->
                    DowItemFace(
                        item = item,
                        strings = strings,
                        modifier = Modifier.fillMaxWidth(),
                        selected = selectedId == item.id,
                        onClick = { onSelect(item.id) },
                    )
                }
            }
        }
        DowArchiveTab.CRISES -> {
            val crises = remember(setFilter) {
                DowContent.crises.filter { setFilter == null || it.set == setFilter }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                gridItems(crises, key = { it.id }) { crisis ->
                    DowCrisisCardFace(
                        crisis = crisis,
                        score = 0,
                        needed = 1,
                        strings = strings,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onSelect(crisis.id) },
                    )
                }
            }
        }
        DowArchiveTab.RULES -> Unit
    }
}

private fun archiveSurvivorState(def: DowSurvivorDef): DowSurvivorState =
    DowSurvivorState(
        instanceId = "archive_${def.id}",
        cardId = def.id,
        locationId = DowBoard.COLONY_ID,
    )

@Composable
private fun StorySpecimen(
    objective: DowObjectiveDef,
    strings: DowStrings,
    selected: Boolean,
    onClick: () -> Unit,
) {
    DowCardFrame(
        modifier = Modifier.fillMaxWidth().aspectRatio(5f / 7f),
        stock = DowPaperStock.FORM,
        selected = selected,
        handlingSeed = objective.id.hashCode(),
        tabColor = DowTokens.Hazard,
        tabGlyph = DowGlyph.PINNED_SHEET,
        onClick = onClick,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = 10.dp, top = 22.dp, end = 7.dp, bottom = 7.dp),
        ) {
            Text(
                (if (strings.isPersian) objective.set.labelFa else objective.set.labelEn).uppercase(),
                color = DowTokens.Oxblood,
                style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (strings.isPersian) objective.titleFa else objective.titleEn,
                color = DowTokens.Ink,
                style = DowType.cardTitle(strings.isPersian).copy(fontSize = 15.sp, lineHeight = 19.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (strings.isPersian) objective.narrativeFa else objective.narrativeEn,
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 15.sp),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp),
            )
            Spacer(Modifier.weight(0.35f))
            Text(
                strings.goal.uppercase(),
                color = DowTokens.Oxblood,
                style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
            )
            Text(
                if (strings.isPersian) objective.goal.descriptionFa else objective.goal.descriptionEn,
                color = DowTokens.Ink,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 15.sp),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(0.25f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${strings.morale} ${strings.number(objective.startingMorale)}",
                    color = DowTokens.InkMuted,
                    style = DowType.instrument(strings.isPersian).copy(fontSize = 9.sp),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    "${strings.round} ${strings.number(objective.rounds)}",
                    color = DowTokens.InkMuted,
                    style = DowType.instrument(strings.isPersian).copy(fontSize = 9.sp),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    objective.id.uppercase(),
                    color = DowTokens.InkMuted.copy(alpha = 0.65f),
                    style = DowType.micro(strings.isPersian).copy(fontSize = 8.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

// ===========================================================================
// Archive detail
// ===========================================================================

@Composable
private fun ArchiveDetailPane(
    tab: DowArchiveTab,
    id: String?,
    strings: DowStrings,
    onClose: () -> Unit,
) {
    DowPaper(
        modifier = Modifier.fillMaxSize(),
        stock = DowPaperStock.INDEX,
        elevation = 8.dp,
        handlingSeed = (id ?: tab.name).hashCode(),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(DowTokens.Ink.copy(alpha = 0.06f))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    strings.t("INDEX CARD", "کارت فهرست"),
                    color = DowTokens.Oxblood,
                    style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
                    modifier = Modifier.weight(1f),
                )
                if (id != null) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .semantics {
                                role = Role.Button
                                contentDescription = strings.close
                            }
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("×", color = DowTokens.InkMuted, fontSize = 20.sp)
                    }
                }
            }
            LedgerRule()
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (id == null) {
                    ArchiveEmptyDetail(strings)
                } else {
                    ArchiveDetailContent(tab, id, strings)
                }
            }
        }
    }
}

@Composable
private fun ArchiveDetailDialog(
    tab: DowArchiveTab,
    id: String,
    strings: DowStrings,
    onDismiss: () -> Unit,
) {
    val title = when (tab) {
        DowArchiveTab.STORIES -> DowContent.mainObjectiveById(id).let { if (strings.isPersian) it.titleFa else it.titleEn }
        DowArchiveTab.CHARACTERS -> DowContent.survivorById(id)?.let { if (strings.isPersian) it.nameFa else it.name } ?: id
        DowArchiveTab.CROSSROADS -> DowContent.crossroadsById(id)?.let { if (strings.isPersian) it.titleFa else it.titleEn } ?: id
        DowArchiveTab.ITEMS -> DowContent.itemById(id)?.let { if (strings.isPersian) it.nameFa else it.name } ?: id
        DowArchiveTab.CRISES -> DowContent.crisisById(id)?.let { if (strings.isPersian) it.titleFa else it.titleEn } ?: id
        DowArchiveTab.RULES -> strings.rules
    }
    DowCardDialog(
        title = title,
        subtitle = strings.t("Card archive", "بایگانی کارت‌ها"),
        stock = DowPaperStock.INDEX,
        onDismiss = onDismiss,
        strings = strings,
    ) {
        ArchiveDetailContent(tab, id, strings)
    }
}

@Composable
private fun ArchiveEmptyDetail(strings: DowStrings) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DowGlyphIcon(DowGlyph.PINNED_SHEET, Modifier.size(38.dp), color = DowTokens.InkMuted)
        Text(
            strings.t("Pull a card from the drawer.", "کارتی از کشو بردارید."),
            color = DowTokens.Ink,
            style = DowType.body(strings.isPersian),
            textAlign = TextAlign.Center,
        )
        Text(
            strings.t(
                "The catalog shows the actual card fronts. Tap a specimen to read its rules.",
                "فهرست، روی کارت‌ها را نشان می‌دهد. برای خواندن قوانین روی نمونه ضربه بزنید.",
            ),
            color = DowTokens.InkMuted,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ArchiveDetailContent(tab: DowArchiveTab, id: String, strings: DowStrings) {
    when (tab) {
        DowArchiveTab.STORIES -> {
            val story = DowContent.mainObjectiveById(id)
            ArchiveStoryDetail(story, strings)
        }
        DowArchiveTab.CHARACTERS -> {
            val survivor = DowContent.survivorById(id)
            if (survivor != null) ArchiveCharacterDetail(survivor, strings)
        }
        DowArchiveTab.CROSSROADS -> {
            val card = DowContent.crossroadsById(id)
            if (card != null) ArchiveCrossroadsDetail(card, strings)
        }
        DowArchiveTab.ITEMS -> {
            val item = DowContent.itemById(id)
            if (item != null) ArchiveItemDetail(item, strings)
        }
        DowArchiveTab.CRISES -> {
            val crisis = DowContent.crisisById(id)
            if (crisis != null) ArchiveCrisisDetail(crisis, strings)
        }
        DowArchiveTab.RULES -> Unit
    }
}

@Composable
private fun ArchiveStoryDetail(objective: DowObjectiveDef, strings: DowStrings) {
    LedgerStamp(
        if (strings.isPersian) objective.set.labelFa else objective.set.labelEn,
        DowTokens.InkSoft,
        strings,
        rotation = 0f,
    )
    Text(
        if (strings.isPersian) objective.titleFa else objective.titleEn,
        color = DowTokens.Ink,
        style = DowType.cardTitle(strings.isPersian).copy(fontSize = 20.sp, lineHeight = 25.sp),
    )
    Text(
        if (strings.isPersian) objective.narrativeFa else objective.narrativeEn,
        color = DowTokens.InkMuted,
        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
    )
    LedgerRule()
    LedgerLabel(strings.goal, strings)
    Text(
        if (strings.isPersian) objective.goal.descriptionFa else objective.goal.descriptionEn,
        color = DowTokens.Ink,
        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 12.sp, lineHeight = 17.sp),
    )
    if (objective.hardcoreGoal != objective.goal) {
        LedgerLabel(strings.challenge, strings, DowTokens.Crimson)
        Text(
            if (strings.isPersian) objective.hardcoreGoal.descriptionFa else objective.hardcoreGoal.descriptionEn,
            color = DowTokens.Crimson,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
        )
    }
    if (objective.setupEn.isNotBlank()) {
        LedgerLabel(strings.setup, strings)
        Text(
            if (strings.isPersian) objective.setupFa else objective.setupEn,
            color = DowTokens.InkMuted,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
        )
    }
    LedgerRow(strings.morale, strings.digit(objective.startingMorale), strings)
    LedgerRow(strings.round, strings.digit(objective.rounds), strings)
    LedgerRow(
        strings.t("Starting zombies", "زامبی‌های آغازین"),
        "${strings.number(objective.startZombiesColony)} · ${strings.number(objective.startZombiesLocations)}",
        strings,
    )
    if (objective.tags.isNotEmpty()) {
        Text(
            objective.tags.joinToString(" · "),
            color = DowTokens.InkMuted,
            style = DowType.micro(strings.isPersian).copy(fontSize = 8.sp),
        )
    }
}

@Composable
private fun ArchiveCharacterDetail(def: DowSurvivorDef, strings: DowStrings) {
    DowSurvivorCardFace(
        def = def,
        state = archiveSurvivorState(def),
        playerColor = DowTokens.Steel,
        strings = strings,
        modifier = Modifier.fillMaxWidth(),
    )
    LedgerRule()
    LedgerLabel(
        when {
            def.abilityKind == DowAbilityKind.FLAVOR -> strings.narrativeOnly
            def.passive -> strings.passive
            else -> strings.ability
        },
        strings,
    )
    Text(
        if (strings.isPersian) def.abilityTextFa else def.abilityText,
        color = DowTokens.Ink,
        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 12.sp, lineHeight = 17.sp),
    )
    if (def.abilityKind == DowAbilityKind.FLAVOR) {
        LedgerStamp(strings.noMechanicalEffect, DowTokens.InkSoft, strings, rotation = -1f)
    }
    LedgerRow(strings.influence, strings.digit(def.influence), strings)
    LedgerRow(strings.attackStat, "${strings.number(def.attack)}+", strings)
    LedgerRow(strings.searchStat, "${strings.number(def.search)}+", strings)
    LedgerRow(strings.t("Wound limit", "حد زخم"), strings.digit(def.woundLimit), strings)
    def.tags.takeIf { it.isNotEmpty() }?.let { tags ->
        Text(
            tags.joinToString(" · "),
            color = DowTokens.InkMuted,
            style = DowType.micro(strings.isPersian).copy(fontSize = 8.sp),
        )
    }
}

@Composable
private fun ArchiveCrossroadsDetail(card: DowCrossroadsDef, strings: DowStrings) {
    LedgerStamp(
        if (strings.isPersian) card.set.labelFa else card.set.labelEn,
        DowTokens.InkSoft,
        strings,
        rotation = 0f,
    )
    Text(
        if (strings.isPersian) card.titleFa else card.titleEn,
        color = DowTokens.Ink,
        style = DowType.cardTitle(strings.isPersian).copy(fontSize = 20.sp, lineHeight = 25.sp),
    )
    Text(
        if (strings.isPersian) card.triggerFa else card.triggerEn,
        color = DowTokens.Oxblood,
        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (card.vote) LedgerStamp(strings.storyVote, DowTokens.InkSoft, strings, rotation = 0f)
        if (card.mature) LedgerStamp(strings.mature, DowTokens.Crimson, strings, rotation = 0f)
    }
    LedgerRule()
    Text(
        if (strings.isPersian) card.narrativeFa else card.narrativeEn,
        color = DowTokens.Ink,
        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 12.sp, lineHeight = 17.sp),
    )
    LedgerTear()
    card.options.forEach { option ->
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(DowTokens.Bone.copy(alpha = 0.65f))
                .border(1.dp, DowTokens.Ink.copy(alpha = 0.22f), RoundedCornerShape(4.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                if (strings.isPersian) option.labelFa else option.labelEn,
                color = DowTokens.Ink,
                style = DowType.label(strings.isPersian).copy(fontSize = 12.sp),
            )
            Text(
                if (strings.isPersian) option.resultFa else option.resultEn,
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
            )
        }
    }
}

@Composable
private fun ArchiveItemDetail(item: DowItemDef, strings: DowStrings) {
    DowItemFace(
        item = item,
        strings = strings,
        modifier = Modifier.fillMaxWidth(0.66f),
    )
    LedgerRule()
    LedgerLabel(strings.t("Effect", "اثر"), strings)
    Text(
        (if (strings.isPersian) item.textFa.ifBlank { item.equipTextFa } else item.text.ifBlank { item.equipText })
            .ifBlank { strings.noMechanicalEffect },
        color = DowTokens.Ink,
        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 12.sp, lineHeight = 17.sp),
    )
    if (item.symbols.isNotEmpty()) {
        Text(
            item.symbols.joinToString(" · ") { archiveSymbolLabel(it, strings) },
            color = DowTokens.InkMuted,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
        )
    }
    LedgerRow(strings.t("Kind", "نوع"), archiveItemKindLabel(item.kind, strings), strings)
    LedgerRow(strings.t("Use", "کاربرد"), if (item.equippable) strings.equippable else strings.discardToUse, strings)
    LedgerRow(strings.t("Deck", "دسته"), item.deck, strings)
    item.tags.takeIf { it.isNotEmpty() }?.let { tags ->
        Text(
            tags.joinToString(" · "),
            color = DowTokens.InkMuted,
            style = DowType.micro(strings.isPersian).copy(fontSize = 8.sp),
        )
    }
}

@Composable
private fun ArchiveCrisisDetail(crisis: DowCrisisDef, strings: DowStrings) {
    DowCrisisCardFace(
        crisis = crisis,
        score = 0,
        needed = 1,
        strings = strings,
        modifier = Modifier.fillMaxWidth(0.76f),
    )
    LedgerRule()
    LedgerLabel(strings.t("Prevent with", "جلوگیری با"), strings)
    Text(
        crisis.preventSymbols.joinToString(" · ") { archiveSymbolLabel(it, strings) },
        color = DowTokens.Ink,
        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 12.sp, lineHeight = 17.sp),
    )
    LedgerLabel(strings.t("If it fails", "اگر شکست بخورد"), strings, DowTokens.Crimson)
    val lines = buildList {
        if (crisis.failureMorale > 0) add(strings.moraleDelta(-crisis.failureMorale))
        if (crisis.failureZombiesColony > 0) add("${strings.zombieDelta(crisis.failureZombiesColony)} ${strings.colony}")
        if (crisis.failureZombiesLocations > 0) add("${strings.zombieDelta(crisis.failureZombiesLocations)} ${strings.survivors}")
        if (crisis.failureDespair > 0) add("${strings.despair} ${strings.signed(crisis.failureDespair)}")
        if (crisis.failureWaste > 0) add("${strings.waste} ${strings.signed(crisis.failureWaste)}")
        if (crisis.failureBandits > 0) add("${strings.bandit} ${strings.signed(crisis.failureBandits)}")
    }
    lines.forEach { line ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(4.dp).background(DowTokens.Crimson, CircleShape))
            Text(
                line,
                color = DowTokens.Ink,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
            )
        }
    }
    LedgerRow(strings.t("If prevented", "اگر جلوگیری شود"), strings.moraleDelta(crisis.bonusMorale), strings, DowTokens.MossInk)
    LedgerRow(strings.t("Deck", "دسته"), if (strings.isPersian) crisis.set.labelFa else crisis.set.labelEn, strings)
}

private fun archiveItemKindLabel(kind: DowItemKind, strings: DowStrings): String = when (kind) {
    DowItemKind.FOOD -> strings.food
    DowItemKind.FUEL -> strings.t("Fuel", "سوخت")
    DowItemKind.MEDICINE -> strings.t("Medicine", "دارو")
    DowItemKind.WEAPON -> strings.t("Weapon", "سلاح")
    DowItemKind.TOOL -> strings.t("Tool", "ابزار")
    DowItemKind.SURVIVOR -> strings.survivors
    DowItemKind.BULLET -> strings.t("Bullet", "گلوله")
    DowItemKind.EXPERIMENT -> strings.experiment
    DowItemKind.JUNK -> strings.t("Junk", "آشغال")
}

private fun archiveSymbolLabel(symbol: DowSymbol, strings: DowStrings): String = when (symbol) {
    DowSymbol.FOOD -> strings.food
    DowSymbol.FUEL -> strings.t("Fuel", "سوخت")
    DowSymbol.MEDICINE -> strings.t("Medicine", "دارو")
    DowSymbol.TOOL -> strings.t("Tool", "ابزار")
    DowSymbol.WEAPON -> strings.t("Weapon", "سلاح")
    DowSymbol.SURVIVOR -> strings.survivors
    DowSymbol.BULLET -> strings.t("Bullet", "گلوله")
    DowSymbol.JUNK -> strings.t("Junk", "آشغال")
}

// ===========================================================================
// Rules archive
// ===========================================================================

@Composable
private fun RulesArchive(strings: DowStrings) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            DowPaper(
                modifier = Modifier.fillMaxWidth(),
                stock = DowPaperStock.INDEX,
                elevation = 3.dp,
                handlingSeed = 1954,
            ) {
                Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        strings.setup,
                        color = DowTokens.Oxblood,
                        style = DowType.cardTitle(strings.isPersian).copy(fontSize = 17.sp),
                    )
                    DowContent.setupSteps.forEachIndexed { index, step ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                            Box(
                                Modifier
                                    .size(22.dp)
                                    .background(DowTokens.Ink, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    strings.digit(index + 1),
                                    color = DowTokens.Bone,
                                    style = DowType.instrument(strings.isPersian).copy(fontSize = 11.sp),
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (strings.isPersian) step.titleFa else step.titleEn,
                                    color = DowTokens.Ink,
                                    style = DowType.label(strings.isPersian).copy(fontSize = 12.sp),
                                )
                                Text(
                                    if (strings.isPersian) step.bodyFa else step.bodyEn,
                                    color = DowTokens.InkMuted,
                                    style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
                                )
                            }
                        }
                    }
                }
            }
        }
        items(DowContent.rulesSections) { section ->
            DowPaper(
                modifier = Modifier.fillMaxWidth(),
                stock = DowPaperStock.FORM,
                elevation = 2.dp,
                handlingSeed = section.titleEn.hashCode(),
            ) {
                Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (strings.isPersian) section.titleFa else section.titleEn,
                        color = DowTokens.Oxblood,
                        style = DowType.cardTitle(strings.isPersian).copy(fontSize = 16.sp),
                    )
                    Text(
                        if (strings.isPersian) section.bodyFa else section.bodyEn,
                        color = DowTokens.Ink,
                        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
                    )
                }
            }
        }
    }
}

// ===========================================================================
// Field record (log)
// ===========================================================================

@Composable
fun DowLogDialog(
    state: DowGameState,
    strings: DowStrings,
    viewingPlayerId: String,
    onDismiss: () -> Unit,
) {
    val visible = remember(state.log, viewingPlayerId) {
        state.log.filter { it.privateToPlayerId == null || it.privateToPlayerId == viewingPlayerId }
    }
    var filter by remember { mutableStateOf("ALL") }
    val categories = remember(visible) {
        val priority = listOf("DEATH", "EXPOSURE", "BITE", "FROSTBITE", "STARVATION", "OVERRUN", "CRISIS", "SEARCH", "MOVE", "INFO", "SETUP")
        listOf("ALL") + visible.map { it.category }.distinct()
            .sortedBy { priority.indexOf(it).let { index -> if (index < 0) priority.size else index } }
    }
    val shown = remember(visible, filter) {
        if (filter == "ALL") visible else visible.filter { it.category == filter }
    }
    DowCardDialog(
        title = strings.log,
        subtitle = strings.t(
            "The colony's record, ${strings.number(visible.size)} entries",
            "دفتر کلنی، ${strings.number(visible.size)} گزارش",
        ),
        stock = DowPaperStock.FORM,
        onDismiss = onDismiss,
        scrollable = false,
        strings = strings,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            categories.forEach { category ->
                LedgerFilterChip(
                    label = if (category == "ALL") strings.t("All", "همه") else categoryLabel(category, strings),
                    selected = filter == category,
                    strings = strings,
                ) { filter = category }
            }
        }
        LedgerRule()
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (shown.isEmpty()) {
                item {
                    Text(
                        strings.t("No records yet.", "هنوز گزارشی نیست."),
                        color = DowTokens.InkMuted,
                        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
            items(shown.reversed(), key = { it.id }) { entry ->
                LedgerEntryRow(entry, strings)
            }
        }
    }
}

@Composable
private fun LedgerFilterChip(
    label: String,
    selected: Boolean,
    strings: DowStrings,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (selected) DowTokens.Ink else DowTokens.Bone.copy(alpha = 0.55f))
            .border(1.dp, if (selected) DowTokens.Ink else DowTokens.Ink.copy(alpha = 0.20f), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) DowTokens.Bone else DowTokens.InkMuted,
            style = DowType.label(strings.isPersian).copy(fontSize = 11.sp),
            maxLines = 1,
        )
    }
}

@Composable
private fun LedgerEntryRow(entry: DowLogEntry, strings: DowStrings) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .width(34.dp)
                .background(DowTokens.Ink, RoundedCornerShape(2.dp))
                .padding(vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                strings.t("R", "د") + strings.digit(entry.round),
                color = DowTokens.Bone,
                style = DowType.instrument(strings.isPersian).copy(fontSize = 9.sp),
                maxLines = 1,
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    categoryLabel(entry.category, strings),
                    color = categoryInk(entry.category),
                    style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
                )
                if (strings.isPersian && entry.summary.any { it.code in 0x0041..0x007A }) {
                    Text(
                        strings.fieldRecord,
                        color = DowTokens.InkMuted,
                        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                    )
                }
            }
            Text(
                entry.summary,
                color = DowTokens.Ink,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
            )
        }
    }
    LedgerRule(alpha = 0.12f)
}

private fun categoryLabel(category: String, strings: DowStrings): String = when (category) {
    "ALL" -> strings.t("All", "همه")
    "DEATH" -> strings.death
    "EXPOSURE" -> strings.t("Exposure", "مواجهه")
    "BITE" -> strings.bitten
    "FROSTBITE" -> strings.frostbite
    "STARVATION" -> strings.starvation
    "OVERRUN" -> strings.overrun
    "CRISIS" -> strings.crisis
    "SEARCH" -> strings.search
    "MOVE" -> strings.move
    "SETUP" -> strings.setup
    else -> strings.t("Field record", "گزارش میدانی")
}

private fun categoryInk(category: String): Color = when (category) {
    "DEATH", "BITE", "OVERRUN" -> DowTokens.Crimson
    "CRISIS", "STARVATION" -> DowTokens.Oxblood
    "FROSTBITE", "EXPOSURE" -> DowTokens.Steel
    "SEARCH", "MOVE" -> DowTokens.InkSoft
    else -> DowTokens.InkMuted
}

// ===========================================================================
// After-action ledger (stats)
// ===========================================================================

@Composable
fun DowStatsDialog(
    uiState: DowUiState,
    strings: DowStrings,
    onDismiss: () -> Unit,
) {
    val state = uiState.gameState ?: return
    val mainEval = DowEngine.evaluateMainObjective(state)
    val lostCare = state.colony.helplessPeople.filter { it.status != "IN_CARE" }
    DowCardDialog(
        title = strings.stats,
        subtitle = strings.t(
            "After-action ledger · Round ${strings.number(state.round)}",
            "دفتر پس از نبرد · دور ${strings.number(state.round)}",
        ),
        stock = DowPaperStock.INDEX,
        onDismiss = onDismiss,
        scrollable = false,
        strings = strings,
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "colony") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LedgerLabel(strings.colony, strings)
                    LedgerRow(strings.morale, strings.ratio(state.colony.morale, 10), strings)
                    LedgerRow(strings.food, strings.digit(state.colony.food), strings)
                    LedgerRow(strings.waste, strings.ratio(state.colony.waste.size, 10), strings)
                    LedgerRow(strings.helpless, strings.digit(state.colony.inCareCount()), strings)
                    LedgerRow(
                        strings.t("Helpless lost", "درمانده‌های ازدست‌رفته"),
                        strings.digit(state.totalHelplessLost),
                        strings,
                        DowTokens.Oxblood,
                    )
                    if (lostCare.isNotEmpty()) {
                        Text(
                            strings.t("In our care: ", "زیر پرستار ما: ") +
                                lostCare.joinToString(" · ") { if (strings.isPersian) it.nameFa else it.nameEn },
                            color = DowTokens.InkMuted,
                            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 15.sp),
                        )
                    }
                    LedgerRow(
                        strings.t("Survivors lost", "بازمانده‌های ازدست‌رفته"),
                        strings.digit(state.totalSurvivorsLost),
                        strings,
                        DowTokens.Crimson,
                    )
                    LedgerRow(
                        strings.crisis,
                        state.currentCrisis()?.let { if (strings.isPersian) it.titleFa else it.titleEn } ?: "—",
                        strings,
                    )
                }
            }
            item(key = "activity") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LedgerLabel(strings.t("Field entries by round", "گزارش‌ها به تفکیک دور"), strings, DowTokens.InkSoft)
                    ActivitySparkline(state, strings)
                }
            }
            item(key = "main_objective") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LedgerLabel(strings.objective, strings)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ObjectiveRing(
                            value = mainEval.progress,
                            target = mainEval.target,
                            complete = mainEval.complete,
                            strings = strings,
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (strings.isPersian) mainEval.objective.titleFa else mainEval.objective.titleEn,
                                color = DowTokens.Ink,
                                style = DowType.objectName(strings.isPersian).copy(fontSize = 14.sp),
                            )
                            Text(
                                if (strings.isPersian) mainEval.objective.goal.descriptionFa else mainEval.objective.goal.descriptionEn,
                                color = DowTokens.InkMuted,
                                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
                            )
                        }
                    }
                }
            }
            item(key = "players_header") {
                LedgerLabel(strings.characters, strings)
            }
            items(state.players, key = { it.id }) { player ->
                PlayerLedger(player, state, uiState.viewingPlayerId, strings)
            }
            item(key = "note") {
                Text(
                    strings.t(
                        "A colony can win the main objective and still leave individual survivors without their secret objective.",
                        "کلنی می‌تواند هدف اصلی را ببرد و بازهم بازمانده‌هایی بدون هدف پنهان بمانند.",
                    ),
                    color = DowTokens.InkMuted,
                    style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 16.sp),
                )
            }
        }
    }
}

@Composable
private fun ActivitySparkline(state: DowGameState, strings: DowStrings) {
    val rounds = state.round.coerceAtLeast(1)
    val counts = (1..rounds).map { round -> state.log.count { it.round == round } }
    val maxCount = (counts.maxOrNull() ?: 0).coerceAtLeast(1)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(Modifier.fillMaxWidth().height(58.dp)) {
            val baselineY = size.height - 2f
            drawLine(
                DowTokens.Ink.copy(alpha = 0.35f),
                Offset(0f, baselineY),
                Offset(size.width, baselineY),
                1f,
            )
            val step = if (counts.isEmpty()) size.width else size.width / counts.size
            counts.forEachIndexed { index, count ->
                val barHeight = (count.toFloat() / maxCount) * (size.height - 8f)
                drawRect(
                    DowTokens.Oxblood.copy(alpha = if (count == 0) 0.18f else 0.72f),
                    topLeft = Offset(index * step + step * 0.18f, baselineY - barHeight),
                    size = androidx.compose.ui.geometry.Size(step * 0.64f, barHeight),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            (1..rounds).forEach { round ->
                Text(
                    strings.digit(round),
                    color = DowTokens.InkMuted,
                    style = DowType.instrument(strings.isPersian).copy(fontSize = 9.sp),
                )
            }
        }
        Text(
            strings.t(
                "The ledger counts field entries, not hidden morale history.",
                "دفتر گزارش‌های میدانی را می‌شمارد، نه تاریخ پنهان روحیه را.",
            ),
            color = DowTokens.InkMuted,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
        )
    }
}

@Composable
private fun ObjectiveRing(value: Int, target: Int, complete: Boolean, strings: DowStrings) {
    val fraction = if (target <= 0) 1f else (value.toFloat() / target).coerceIn(0f, 1f)
    Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 6.dp.toPx()
            drawArc(
                DowTokens.Ink.copy(alpha = 0.16f),
                0f,
                360f,
                useCenter = false,
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                style = Stroke(stroke),
            )
            drawArc(
                if (complete) DowTokens.MossInk else DowTokens.Oxblood,
                -90f,
                360f * fraction,
                useCenter = false,
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        Text(
            strings.ratio(value, target),
            color = DowTokens.Ink,
            style = DowType.instrument(strings.isPersian).copy(fontSize = 11.sp),
        )
    }
}

@Composable
private fun PlayerLedger(
    player: DowPlayerState,
    state: DowGameState,
    viewingPlayerId: String,
    strings: DowStrings,
) {
    val objective = DowContent.secretObjectiveById(if (player.isExiled) player.exileObjectiveId else player.secretObjectiveId)
    val eval = DowEngine.evaluateSecretObjective(state, player.id)
    val canReadObjective = state.isOver() || player.id == viewingPlayerId
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(DowTokens.ParchmentDark.copy(alpha = 0.20f))
            .border(1.dp, DowTokens.Ink.copy(alpha = 0.18f), RoundedCornerShape(4.dp))
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(Modifier.size(34.dp).clip(CircleShape)) {
                PixelAvatarImage(player.avatarId, Modifier.size(34.dp).clip(CircleShape))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    player.name,
                    color = DowTokens.Ink,
                    style = DowType.objectName(strings.isPersian).copy(fontSize = 14.sp),
                )
                Text(
                    "${strings.number(player.livingSurvivors().size)} ${strings.survivors} · " +
                        "${strings.number(player.hand.size)} ${strings.items} · " +
                        if (player.isBot) strings.t("BOT", "ربات") else strings.t("HUMAN", "انسانی"),
                    color = DowTokens.InkMuted,
                    style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                )
            }
            if (player.isExiled) LedgerStamp(strings.exile, DowTokens.Oxblood, strings, rotation = 0f)
            if (player.isLoneWolf) LedgerStamp(strings.loneWolf, DowTokens.Frost, strings, rotation = 0f)
        }
        if (canReadObjective && objective != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (eval != null) {
                    ObjectiveRing(
                        value = eval.progress,
                        target = eval.target,
                        complete = eval.complete,
                        strings = strings,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        if (strings.isPersian) objective.titleFa else objective.titleEn,
                        color = if (objective.isBetrayal) DowTokens.Crimson else DowTokens.Ink,
                        style = DowType.label(strings.isPersian).copy(fontSize = 12.sp),
                    )
                    if (objective.isBetrayal) {
                        LedgerStamp(strings.betrayer, DowTokens.Crimson, strings, rotation = -2f)
                    }
                }
            }
        }
        val stats = player.stats
        LedgerRow(strings.t("Kills", "کشته‌ها"), strings.digit(stats.zombiesKilled), strings)
        LedgerRow(strings.t("Searches", "جست‌وجوها"), strings.digit(stats.searches), strings)
        LedgerRow(strings.t("Barricades", "سنگرها"), strings.digit(stats.barricadesBuilt), strings)
        LedgerRow(strings.t("Items found", "کالاهای یافته"), strings.digit(stats.itemsFound), strings)
        LedgerRow(strings.wounds, strings.digit(stats.woundsTaken), strings)
        LedgerRow(strings.frostbite, strings.digit(stats.frostbiteTaken), strings)
        LedgerRow(strings.despair, strings.digit(stats.despairTaken), strings)
        LedgerRow(strings.t("Survivors lost", "بازمانده‌های ازدست‌رفته"), strings.digit(stats.survivorsLost), strings)
        LedgerRow(strings.t("Crisis cards", "کارت‌های بحران"), strings.digit(stats.crisisCardsAdded), strings)
        val roster = player.survivors
        if (roster.isNotEmpty()) {
            LedgerRule()
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                roster.forEach { survivor ->
                    val def = DowContent.survivorById(survivor.cardId)
                    if (def != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DowSurvivorMini(
                                def = def,
                                state = survivor,
                                playerColor = DowTokens.playerColor(player.colorIndex),
                                strings = strings,
                                modifier = Modifier.widthIn(min = 148.dp, max = 190.dp),
                            )
                            if (survivor.isDead) {
                                LedgerStamp(strings.lost, DowTokens.Oxblood, strings, rotation = -3f)
                            } else if (survivor.isLeader) {
                                LedgerStamp(
                                    strings.t("LEADER", "رهبر"),
                                    DowTokens.Brass,
                                    strings,
                                    rotation = 0f,
                                    filled = true,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ===========================================================================
// Victory debrief
// ===========================================================================

@Composable
fun DowVictoryOverlay(
    state: DowGameState,
    strings: DowStrings,
    onRematch: () -> Unit,
    onExit: () -> Unit,
) {
    val winners = state.winnerIds
    val motion = rememberDowMotion()
    var skipped by remember { mutableStateOf(false) }
    val revealEnabled = !skipped && !motion.reduced
    val canRematch = state.modeEnum() == GameMode.PASS_AND_PLAY
    val orderedPlayers = remember(state.players) {
        state.players.sortedBy { if (it.isBetrayer) 1 else 0 }
    }
    val fallen = remember(state.log, state.players) {
        state.allSurvivors().filter { it.second.isDead }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(DowTokens.TableWood.copy(alpha = 0.98f), DowTokens.Table, Color.Black),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Tap anywhere to finish the staged reveal; controls sit above this layer.
        Box(
            Modifier
                .fillMaxSize()
                .clickable { skipped = true },
        )
        BoxWithConstraints(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 980.dp)
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.94f),
        ) {
            DowPaper(
                modifier = Modifier.fillMaxSize(),
                stock = DowPaperStock.INDEX,
                elevation = 24.dp,
                handlingSeed = 1954,
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DowTokens.Ink)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .dowReveal(visible = true, delayMs = 300, enabled = revealEnabled),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DowWaxSeal("★", Modifier.size(44.dp), DowTokens.Oxblood)
                        Column(Modifier.weight(1f)) {
                            Text(
                                strings.t("COLONY DEBRIEF", "گزارش کلنی"),
                                color = DowTokens.Hazard,
                                style = DowType.stamp(strings.isPersian).copy(fontSize = 9.sp),
                            )
                            Text(
                                if (strings.isPersian) {
                                    state.victoryTitleFa ?: strings.gameOver
                                } else {
                                    state.victoryTitleEn ?: strings.gameOver
                                },
                                color = DowTokens.Bone,
                                style = DowType.display(strings.isPersian).copy(fontSize = 30.sp, lineHeight = 36.sp),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        LedgerStamp(
                            when (state.victoryTypeEnum()) {
                                DowVictoryType.MAIN_OBJECTIVE -> strings.t("HELD", "دوام آورد")
                                DowVictoryType.COLONY_COLLAPSED -> strings.t("FELL", "فروپاشید")
                                DowVictoryType.ROUNDS_EXHAUSTED -> strings.t("CLOCK", "زمان")
                                DowVictoryType.RIVAL_COLONY -> strings.t("RIVAL", "رقیب")
                                DowVictoryType.ABANDONED -> strings.t("ABANDONED", "رها")
                                null -> strings.t("END", "پایان")
                            },
                            if (state.victoryTypeEnum() == DowVictoryType.MAIN_OBJECTIVE) DowTokens.MossInk else DowTokens.Crimson,
                            strings,
                            rotation = -3f,
                            filled = true,
                        )
                    }
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        val twoColumn = maxWidth >= 700.dp && maxWidth > maxHeight
                        if (twoColumn) {
                            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    VictorySummary(state, winners, strings)
                                    FinalState(state, strings)
                                    FallenRoll(state, fallen, strings)
                                    BiteRecord(state, strings)
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    orderedPlayers.forEachIndexed { index, player ->
                                        PlayerDebrief(
                                            player = player,
                                            state = state,
                                            won = player.id in winners,
                                            strings = strings,
                                            modifier = Modifier.dowReveal(
                                                visible = true,
                                                delayMs = 700 + index * DowMotion.Stagger,
                                                enabled = revealEnabled,
                                            ),
                                        )
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                VictorySummary(state, winners, strings)
                                orderedPlayers.forEachIndexed { index, player ->
                                    PlayerDebrief(
                                        player = player,
                                        state = state,
                                        won = player.id in winners,
                                        strings = strings,
                                        modifier = Modifier.dowReveal(
                                            visible = true,
                                            delayMs = 700 + index * DowMotion.Stagger,
                                            enabled = revealEnabled,
                                        ),
                                    )
                                }
                                FinalState(state, strings)
                                FallenRoll(state, fallen, strings)
                                BiteRecord(state, strings)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DowTokens.Ink.copy(alpha = 0.06f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (canRematch) {
                            LedgerAction(
                                label = strings.rematch,
                                onClick = onRematch,
                                modifier = Modifier.weight(1f),
                                primary = true,
                                accent = DowTokens.Oxblood,
                                strings = strings,
                            )
                            LedgerAction(
                                label = strings.returnToHall,
                                onClick = onExit,
                                modifier = Modifier.weight(1f),
                                accent = DowTokens.Steel,
                                strings = strings,
                            )
                        } else {
                            LedgerAction(
                                label = strings.returnToHall,
                                onClick = onExit,
                                modifier = Modifier.weight(1f),
                                primary = true,
                                accent = DowTokens.Oxblood,
                                strings = strings,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VictorySummary(state: DowGameState, winners: List<String>, strings: DowStrings) {
    val summary = if (strings.isPersian) state.victorySummaryFa.orEmpty() else state.victorySummaryEn.orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            summary.ifBlank {
                when (state.victoryTypeEnum()) {
                    DowVictoryType.MAIN_OBJECTIVE -> strings.t(
                        "The main objective is complete. The colony holds for now.",
                        "هدف اصلی کامل شد. کلنی برای حالا دوام می‌آورد.",
                    )
                    DowVictoryType.COLONY_COLLAPSED -> strings.t(
                        "Morale reached zero. The doors are open and the cold is inside.",
                        "روحیه به صفر رسید. درها باز است و سرما داخل شده.",
                    )
                    DowVictoryType.ROUNDS_EXHAUSTED -> strings.t(
                        "The calendar ran out before the work was finished.",
                        "تقویم پیش از پایان کار تمام شد.",
                    )
                    DowVictoryType.RIVAL_COLONY -> strings.t(
                        "A rival colony took what the winter left.",
                        "کلنی رقیب آنچه زمستان گذاشته بود را برد.",
                    )
                    DowVictoryType.ABANDONED, null -> strings.t(
                        "The table is quiet. The story ends here.",
                        "میز ساکت است. داستان اینجا پایان می‌یابد.",
                    )
                }
            },
            color = DowTokens.Ink,
            style = DowType.body(strings.isPersian).copy(fontSize = 12.sp, lineHeight = 18.sp),
        )
        if (winners.isEmpty()) {
            LedgerStamp(strings.noOneWins, DowTokens.InkMuted, strings, rotation = -2f)
        } else {
            val names = winners.mapNotNull { id -> state.playerById(id)?.name }.joinToString(" · ")
            Text(
                "${strings.winners}: $names",
                color = DowTokens.MossInk,
                style = DowType.label(strings.isPersian).copy(fontSize = 12.sp),
            )
        }
        LedgerRule()
    }
}

@Composable
private fun PlayerDebrief(
    player: DowPlayerState,
    state: DowGameState,
    won: Boolean,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    val objective = DowContent.secretObjectiveById(if (player.isExiled) player.exileObjectiveId else player.secretObjectiveId)
    val eval: DowSecretObjectiveEvaluation? = DowEngine.evaluateSecretObjective(state, player.id)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(if (won) DowTokens.MossInk.copy(alpha = 0.08f) else DowTokens.Oxblood.copy(alpha = 0.06f))
            .border(
                1.dp,
                if (won) DowTokens.MossInk.copy(alpha = 0.45f) else DowTokens.Ink.copy(alpha = 0.20f),
                RoundedCornerShape(4.dp),
            )
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(Modifier.size(36.dp).clip(CircleShape)) {
                PixelAvatarImage(player.avatarId, Modifier.size(36.dp).clip(CircleShape))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    player.name,
                    color = DowTokens.Ink,
                    style = DowType.objectName(strings.isPersian).copy(fontSize = 14.sp),
                )
                Text(
                    "${strings.number(player.livingSurvivors().size)} ${strings.survivors} · " +
                        "${strings.t("Kills", "کشته‌ها")} ${strings.digit(player.stats.zombiesKilled)} · " +
                        "${strings.t("Lost", "ازدست‌رفته")} ${strings.digit(player.stats.survivorsLost)}",
                    color = DowTokens.InkMuted,
                    style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                )
            }
            if (player.isBetrayer) {
                LedgerStamp(strings.betrayer, DowTokens.Crimson, strings, rotation = -3f, filled = true)
            }
            LedgerStamp(
                if (won) strings.winner else strings.t("Lost", "باخت"),
                if (won) DowTokens.MossInk else DowTokens.Oxblood,
                strings,
                rotation = if (won) 1f else -1f,
                filled = true,
            )
        }
        if (objective != null) {
            Text(
                (if (strings.isPersian) objective.titleFa else objective.titleEn) +
                    if (player.isBetrayer) " · ${strings.betrayer}" else "",
                color = if (player.isBetrayer) DowTokens.Crimson else DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (eval != null) {
                Text(
                    "${strings.progress}: ${strings.ratio(eval.progress, eval.target)}",
                    color = DowTokens.Ink,
                    style = DowType.instrument(strings.isPersian).copy(fontSize = 11.sp),
                )
            }
        }
    }
}

@Composable
private fun FinalState(state: DowGameState, strings: DowStrings) {
    val overrunDoors = state.colony.entranceZombies.indices.count { index ->
        (state.colony.entranceZombies.getOrNull(index) ?: 0) >= 3 &&
            (state.colony.entranceBarricades.getOrNull(index) ?: 0) == 0
    }
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        LedgerLabel(strings.finalState, strings, DowTokens.InkSoft)
        LedgerRow(strings.morale, strings.ratio(state.colony.morale, 10), strings)
        LedgerRow(strings.food, strings.digit(state.colony.food), strings)
        LedgerRow(strings.waste, strings.digit(state.colony.waste.size), strings)
        LedgerRow(strings.helpless, strings.digit(state.colony.inCareCount()), strings)
        LedgerRow(strings.t("Doors overrun", "درهای درهم‌شکسته"), strings.digit(overrunDoors), strings, DowTokens.Crimson)
        LedgerRow(strings.t("Helpless lost", "درمانده‌های ازدست‌رفته"), strings.digit(state.totalHelplessLost), strings)
        LedgerRow(strings.t("Survivors lost", "بازمانده‌های ازدست‌رفته"), strings.digit(state.totalSurvivorsLost), strings)
        LedgerRow(
            strings.objective,
            strings.ratio(DowEngine.evaluateMainObjective(state).progress, DowEngine.evaluateMainObjective(state).target),
            strings,
        )
    }
}

@Composable
private fun FallenRoll(
    state: DowGameState,
    fallen: List<Pair<DowPlayerState, DowSurvivorState>>,
    strings: DowStrings,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LedgerLabel(strings.theFallen, strings, DowTokens.Oxblood)
            Text(
                strings.number(fallen.size),
                color = DowTokens.InkMuted,
                style = DowType.instrument(strings.isPersian).copy(fontSize = 11.sp),
            )
        }
        if (fallen.isEmpty()) {
            Text(
                strings.t("No names on the wall.", "هیچ نامی روی دیوار نیست."),
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
            )
        }
        fallen.forEach { (player, survivor) ->
            val def = DowContent.survivorById(survivor.cardId)
            val name = def?.let { if (strings.isPersian) it.nameFa else it.name } ?: survivor.cardId
            val record = deathRecord(state, name)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                DowPortrait(
                    def?.id?.hashCode() ?: survivor.cardId.hashCode(),
                    Modifier.size(30.dp).clip(RoundedCornerShape(3.dp)),
                    playerColor = DowTokens.playerColor(player.colorIndex),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        name,
                        color = DowTokens.Ink,
                        style = DowType.label(strings.isPersian).copy(fontSize = 12.sp),
                    )
                    Text(
                        "${DowBoard.nameFor(survivor.locationId, strings.isPersian)} · " +
                            (record?.summary ?: strings.lostToCold),
                        color = DowTokens.InkMuted,
                        style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 15.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                LedgerStamp(strings.lost, DowTokens.Oxblood, strings, rotation = -3f)
            }
            LedgerRule(alpha = 0.12f)
        }
        val lostCare = state.colony.helplessPeople.filter { it.status != "IN_CARE" }
        if (lostCare.isNotEmpty()) {
            Text(
                strings.t("In our care: ", "زیر پرستار ما: ") +
                    lostCare.joinToString(" · ") { if (strings.isPersian) it.nameFa else it.nameEn },
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 15.sp),
            )
        }
        Text(
            strings.t(
                "Helpless people lost: ${strings.number(state.totalHelplessLost)}",
                "درمانده‌های ازدست‌رفته: ${strings.number(state.totalHelplessLost)}",
            ),
            color = DowTokens.InkMuted,
            style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp),
        )
    }
}

private fun deathRecord(state: DowGameState, name: String): DowLogEntry? {
    val keys = setOf("DEATH", "BITE", "FROSTBITE", "DESPAIR", "OVERRUN")
    return state.log.lastOrNull { it.category in keys && it.summary.contains(name, ignoreCase = true) }
}

@Composable
private fun BiteRecord(state: DowGameState, strings: DowStrings) {
    val bites = remember(state.log) {
        state.log.filter {
            it.category == "BITE" ||
                it.summary.contains("bite", ignoreCase = true) ||
                it.summary.contains("Bite", ignoreCase = true)
        }.takeLast(5)
    }
    if (bites.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        LedgerLabel(strings.t("Bite record", "گزارش گاز"), strings, DowTokens.Crimson)
        bites.forEach { entry ->
            Text(
                strings.t("R", "د") + strings.digit(entry.round) + " · " + entry.summary,
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian).copy(fontSize = 11.sp, lineHeight = 15.sp),
            )
        }
    }
}
