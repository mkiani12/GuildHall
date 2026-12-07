package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.profile.PixelAvatarImage
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.model.DowObjectiveDef
import com.example.games.deadofwinter.model.DowSecretObjectiveDef
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import com.example.games.deadofwinter.viewmodel.DowUiState

enum class DowArchiveTab { RULES, STORIES, CHARACTERS, CROSSROADS }

@Composable
fun DowArchiveDialog(
    strings: DowStrings,
    initialTab: DowArchiveTab = DowArchiveTab.STORIES,
    onDismiss: () -> Unit,
) {
    var tab by remember { mutableStateOf(initialTab) }
    var setFilter by remember { mutableStateOf<DowSet?>(null) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.96f)
                    .fillMaxHeight(0.94f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(DowTokens.Charcoal, DowTokens.Ink)))
                    .border(2.dp, DowTokens.Gold.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DowTokens.Ink)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.MenuBook, null, tint = DowTokens.Gold, modifier = Modifier.size(20.dp))
                    Column(Modifier.weight(1f)) {
                        Text(strings.storyArchive, color = DowTokens.ParchmentLight, fontWeight = FontWeight.Black, fontSize = 17.sp)
                        Text(
                            strings.t("Every story, survivor and crossroads in the box", "همه داستان‌ها، بازمانده‌ها و چهارراه‌های جعبه"),
                            color = DowTokens.Parchment.copy(alpha = 0.6f),
                            fontSize = 8.5.sp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(DowTokens.Parchment.copy(alpha = 0.1f))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Outlined.Close, null, tint = DowTokens.ParchmentLight, modifier = Modifier.size(16.dp)) }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DowTokens.Charcoal)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    ArchiveTabChip(strings.t("Rules", "قوانین"), tab == DowArchiveTab.RULES, DowTokens.Hazard) { tab = DowArchiveTab.RULES }
                    ArchiveTabChip(strings.t("Stories", "داستان‌ها"), tab == DowArchiveTab.STORIES, DowTokens.Crimson) { tab = DowArchiveTab.STORIES }
                    ArchiveTabChip(strings.characters, tab == DowArchiveTab.CHARACTERS, DowTokens.Moss) { tab = DowArchiveTab.CHARACTERS }
                    ArchiveTabChip(strings.crossroads, tab == DowArchiveTab.CROSSROADS, DowTokens.Frost) { tab = DowArchiveTab.CROSSROADS }
                }
                if (tab != DowArchiveTab.RULES) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        SetFilterChip(strings.t("All", "همه"), setFilter == null) { setFilter = null }
                        DowSet.entries.forEach { set ->
                            SetFilterChip(if (strings.isPersian) set.labelFa else set.labelEn, setFilter == set) { setFilter = set }
                        }
                    }
                }
                when (tab) {
                    DowArchiveTab.RULES -> RulesArchive(strings)
                    DowArchiveTab.STORIES -> StoriesArchive(strings, setFilter)
                    DowArchiveTab.CHARACTERS -> CharactersArchive(strings, setFilter)
                    DowArchiveTab.CROSSROADS -> CrossroadsArchive(strings, setFilter)
                }
            }
        }
    }
}

@Composable
private fun ArchiveTabChip(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) accent.copy(alpha = 0.85f) else DowTokens.Parchment.copy(alpha = 0.07f))
            .border(1.dp, if (selected) accent else DowTokens.Parchment.copy(alpha = 0.12f), RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(label, color = if (selected) DowTokens.Ink else DowTokens.Parchment.copy(alpha = 0.7f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SetFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(if (selected) DowTokens.Parchment else DowTokens.Ink.copy(alpha = 0.5f))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(label, color = if (selected) DowTokens.Ink else DowTokens.Parchment.copy(alpha = 0.65f), fontSize = 7.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun RulesArchive(strings: DowStrings) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            SetupStepsCard(strings)
        }
        items(DowContent.rulesSections) { section ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(DowTokens.Parchment.copy(alpha = 0.94f))
                    .padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(if (strings.isPersian) section.titleFa else section.titleEn, color = DowTokens.Oxblood, fontWeight = FontWeight.Black, fontSize = 12.sp)
                Text(
                    if (strings.isPersian) section.bodyFa else section.bodyEn,
                    color = DowTokens.Ink.copy(alpha = 0.82f),
                    fontSize = 9.5.sp,
                    lineHeight = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun SetupStepsCard(strings: DowStrings) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(DowTokens.Ink.copy(alpha = 0.72f))
            .border(1.dp, DowTokens.Gold.copy(alpha = 0.3f), RoundedCornerShape(9.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(strings.setup, color = DowTokens.Gold, fontWeight = FontWeight.Black, fontSize = 12.sp)
        DowContent.setupSteps.forEachIndexed { index, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(DowTokens.Crimson),
                    contentAlignment = Alignment.Center,
                ) { Text((index + 1).toString(), color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black) }
                Column {
                    Text(if (strings.isPersian) step.titleFa else step.titleEn, color = DowTokens.ParchmentLight, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    Text(if (strings.isPersian) step.bodyFa else step.bodyEn, color = DowTokens.Parchment.copy(alpha = 0.68f), fontSize = 8.5.sp, lineHeight = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun StoriesArchive(strings: DowStrings, setFilter: DowSet?) {
    val objectives = remember(setFilter) {
        DowContent.storyArchiveScenarios().filter { setFilter == null || it.set == setFilter }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(objectives, key = { it.id }) { objective ->
            StoryCard(objective, strings)
        }
    }
}

@Composable
private fun StoryCard(objective: DowObjectiveDef, strings: DowStrings) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(listOf(DowTokens.ParchmentLight, DowTokens.Parchment, DowTokens.ParchmentDark)),
            )
            .border(1.dp, DowTokens.Ink.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DowTokens.Charcoal)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                (if (strings.isPersian) objective.set.labelFa else objective.set.labelEn).uppercase(),
                color = DowTokens.Gold,
                fontSize = 7.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
            )
            Spacer(Modifier.weight(1f))
            Text("${strings.digit(objective.startingMorale)} ${strings.morale} · ${strings.digit(objective.rounds)} ${strings.round}", color = DowTokens.Parchment.copy(alpha = 0.65f), fontSize = 7.5.sp)
        }
        Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(if (strings.isPersian) objective.titleFa else objective.titleEn, color = DowTokens.Oxblood, fontWeight = FontWeight.Black, fontSize = 16.sp)
            Text(if (strings.isPersian) objective.narrativeFa else objective.narrativeEn, color = DowTokens.Ink.copy(alpha = 0.82f), fontSize = 9.5.sp, lineHeight = 15.sp)
            Box(Modifier.fillMaxWidth().height(1.dp).background(DowTokens.Ink.copy(alpha = 0.2f)))
            Text(strings.goal, color = DowTokens.Ink, fontWeight = FontWeight.Black, fontSize = 9.sp)
            Text(if (strings.isPersian) objective.goal.descriptionFa else objective.goal.descriptionEn, color = DowTokens.Ink.copy(alpha = 0.85f), fontSize = 9.5.sp)
            if (objective.hardcoreGoal != objective.goal) {
                Text(
                    "${strings.challenge}: " + if (strings.isPersian) objective.hardcoreGoal.descriptionFa else objective.hardcoreGoal.descriptionEn,
                    color = DowTokens.Crimson,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (objective.setupEn.isNotBlank()) {
                Text(strings.setup, color = DowTokens.Ink, fontWeight = FontWeight.Black, fontSize = 8.5.sp)
                Text(if (strings.isPersian) objective.setupFa else objective.setupEn, color = DowTokens.Ink.copy(alpha = 0.7f), fontSize = 8.5.sp)
            }
        }
    }
}

@Composable
private fun CharactersArchive(strings: DowStrings, setFilter: DowSet?) {
    val survivors = remember(setFilter) {
        DowContent.characterArchive().filter { setFilter == null || it.set == setFilter }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(survivors, key = { it.id }) { survivor ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(DowTokens.Parchment.copy(alpha = 0.94f))
                    .padding(9.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.width(98.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(survivor.name, color = DowTokens.Oxblood, fontWeight = FontWeight.Black, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (strings.isPersian) survivor.roleFa else survivor.role, color = DowTokens.Ink.copy(alpha = 0.6f), fontSize = 8.sp, maxLines = 1)
                    Text(
                        "INF ${strings.digit(survivor.influence)} · ATK ${survivor.attack}+ · SRC ${survivor.search}+",
                        color = DowTokens.Ink.copy(alpha = 0.7f),
                        fontSize = 7.5.sp,
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        if (strings.isPersian) survivor.abilityTextFa else survivor.abilityText,
                        color = DowTokens.Ink.copy(alpha = 0.85f),
                        fontSize = 8.5.sp,
                        lineHeight = 13.sp,
                    )
                    Text(
                        if (strings.isPersian) survivor.set.labelFa else survivor.set.labelEn,
                        color = DowTokens.Ink.copy(alpha = 0.45f),
                        fontSize = 7.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun CrossroadsArchive(strings: DowStrings, setFilter: DowSet?) {
    val cards = remember(setFilter) {
        DowContent.crossroadsArchive().filter { setFilter == null || it.set == setFilter }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(cards, key = { it.id }) { card ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(DowTokens.Parchment.copy(alpha = 0.95f))
                    .border(1.dp, DowTokens.Ink.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (strings.isPersian) card.titleFa else card.titleEn, color = DowTokens.Oxblood, fontWeight = FontWeight.Black, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text(
                        if (strings.isPersian) card.set.labelFa else card.set.labelEn,
                        color = DowTokens.Ink.copy(alpha = 0.45f),
                        fontSize = 7.sp,
                    )
                }
                Text(if (strings.isPersian) card.triggerFa else card.triggerEn, color = DowTokens.Ink.copy(alpha = 0.6f), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                Text(if (strings.isPersian) card.narrativeFa else card.narrativeEn, color = DowTokens.Ink.copy(alpha = 0.84f), fontSize = 9.5.sp, lineHeight = 15.sp)
                card.options.forEach { option ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(DowTokens.ParchmentDark.copy(alpha = 0.4f))
                            .padding(7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(if (strings.isPersian) option.labelFa else option.labelEn, color = DowTokens.Ink, fontWeight = FontWeight.Bold, fontSize = 8.5.sp)
                        Text(if (strings.isPersian) option.resultFa else option.resultEn, color = DowTokens.Ink.copy(alpha = 0.68f), fontSize = 8.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun DowLogDialog(
    state: DowGameState,
    strings: DowStrings,
    viewingPlayerId: String,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .fillMaxHeight(0.9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(DowTokens.Ink)
                    .border(1.dp, DowTokens.Gold.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(DowTokens.Charcoal).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.log, color = DowTokens.ParchmentLight, fontWeight = FontWeight.Black, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Outlined.Close, null, tint = DowTokens.ParchmentLight) }
                }
                val visible = state.log.filter { it.privateToPlayerId == null || it.privateToPlayerId == viewingPlayerId }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    items(visible.reversed(), key = { it.id }) { entry ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                            Text("R${entry.round}", color = DowTokens.Gold, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                            Text(entry.summary, color = DowTokens.Parchment.copy(alpha = 0.85f), fontSize = 8.5.sp, lineHeight = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DowStatsDialog(
    uiState: DowUiState,
    strings: DowStrings,
    onDismiss: () -> Unit,
) {
    val state = uiState.gameState ?: return
    val mainEval = com.example.games.deadofwinter.engine.DowEngine.evaluateMainObjective(state)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .fillMaxHeight(0.92f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(DowTokens.Parchment)
                    .border(2.dp, DowTokens.Ink.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(DowTokens.Charcoal).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.stats, color = DowTokens.ParchmentLight, fontWeight = FontWeight.Black, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Box(Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Close, null, tint = DowTokens.ParchmentLight)
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(DowTokens.Charcoal.copy(alpha = 0.1f))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(strings.colony, color = DowTokens.Oxblood, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            StatLine(strings.morale, "${strings.digit(state.colony.morale)} / 10", strings)
                            StatLine(strings.food, strings.digit(state.colony.food), strings)
                            StatLine(strings.waste, "${strings.digit(state.colony.waste.size)} / 10", strings)
                            StatLine(strings.helpless, strings.digit(state.colony.helpless), strings)
                            StatLine(
                                strings.crisis,
                                state.currentCrisis()?.let { if (strings.isPersian) it.titleFa else it.titleEn } ?: "—",
                                strings,
                            )
                            StatLine(
                                strings.objective,
                                "${strings.digit(mainEval.progress)} / ${strings.digit(mainEval.target)}",
                                strings,
                            )
                        }
                    }
                    item {
                        Text(strings.characters, color = DowTokens.Oxblood, fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                    items(state.players, key = { it.id }) { player ->
                        val objective = DowContent.secretObjectiveById(if (player.isExiled) player.exileObjectiveId else player.secretObjectiveId)
                        val eval = com.example.games.deadofwinter.engine.DowEngine.evaluateSecretObjective(state, player.id)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(DowTokens.ParchmentDark.copy(alpha = 0.42f))
                                .padding(9.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                Box(Modifier.size(28.dp).clip(CircleShape)) {
                                    PixelAvatarImage(player.avatarId, Modifier.size(28.dp).clip(CircleShape))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(player.name, color = DowTokens.Ink, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                    Text(
                                        "${strings.digit(player.livingSurvivors().size)} ${strings.survivors} · " +
                                            "${strings.digit(player.hand.size)} ${strings.items} · " +
                                            (if (player.isBot) strings.t("BOT", "ربات") else strings.t("Human", "انسانی")),
                                        color = DowTokens.Ink.copy(alpha = 0.55f),
                                        fontSize = 8.sp,
                                    )
                                }
                                if (player.isExiled) Text(strings.exile, color = DowTokens.Oxblood, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                if (player.isLoneWolf) Text(strings.loneWolf, color = DowTokens.Frost, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${strings.t("Kills", "کشته‌ها")} ${strings.digit(player.stats.zombiesKilled)}", color = DowTokens.Ink.copy(alpha = 0.75f), fontSize = 8.sp)
                                Text("${strings.t("Searches", "جست‌وجوها")} ${strings.digit(player.stats.searches)}", color = DowTokens.Ink.copy(alpha = 0.75f), fontSize = 8.sp)
                                Text("${strings.t("Barricades", "سنگرها")} ${strings.digit(player.stats.barricadesBuilt)}", color = DowTokens.Ink.copy(alpha = 0.75f), fontSize = 8.sp)
                                Text("${strings.t("Lost", "ازدست‌رفته")} ${strings.digit(player.stats.survivorsLost)}", color = DowTokens.Ink.copy(alpha = 0.75f), fontSize = 8.sp)
                            }
                            if (objective != null && (state.isOver() || player.id == uiState.viewingPlayerId)) {
                                Text(
                                    text = "${strings.secretObjective}: " +
                                        (if (strings.isPersian) objective.titleFa else objective.titleEn) +
                                        (if (eval != null) " · ${strings.digit(eval.progress)}/${strings.digit(eval.target)}" else ""),
                                    color = if (objective.isBetrayal) DowTokens.Crimson else DowTokens.Ink.copy(alpha = 0.7f),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    item {
                        Text(
                            text = strings.t(
                                "A colony can win the main objective and still leave individual survivors without their secret objective.",
                                "کلنی می‌تواند هدف اصلی را ببرد و بازهم بازمانده‌هایی بدون هدف پنهان بمانند.",
                            ),
                            color = DowTokens.Ink.copy(alpha = 0.55f),
                            fontSize = 8.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String, strings: DowStrings) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = DowTokens.Ink.copy(alpha = 0.62f), fontSize = 9.sp)
        Text(value, color = DowTokens.Ink, fontWeight = FontWeight.Bold, fontSize = 9.sp)
    }
}

@Composable
fun DowVictoryOverlay(
    state: DowGameState,
    strings: DowStrings,
    onRematch: () -> Unit,
    onExit: () -> Unit,
) {
    val winners = state.winnerIds
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(DowTokens.TableWood.copy(alpha = 0.96f), DowTokens.Table, Color.Black),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 640.dp)
                .fillMaxHeight(0.94f)
                .shadow(24.dp, RoundedCornerShape(6.dp))
                .clip(RoundedCornerShape(6.dp))
                .background(
                    Brush.verticalGradient(listOf(DowTokens.ParchmentLight, DowTokens.Parchment, DowTokens.ParchmentWarm)),
                )
                .border(2.dp, DowTokens.Ink.copy(alpha = 0.82f), RoundedCornerShape(6.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DowWaxSeal("★", Modifier.size(44.dp), DowTokens.Oxblood)
                Column(Modifier.weight(1f)) {
                    Text(
                        strings.t("COLONY DEBRIEF", "گزارش کلنی"),
                        color = DowTokens.Oxblood.copy(alpha = 0.7f),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp,
                    )
                    Text(
                        if (strings.isPersian) (state.victoryTitleFa ?: strings.gameOver) else (state.victoryTitleEn ?: strings.gameOver),
                        color = DowTokens.Oxblood,
                        fontWeight = FontWeight.Black,
                        fontSize = 32.sp,
                        lineHeight = 34.sp,
                    )
                }
            }
            Text(
                if (strings.isPersian) (state.victorySummaryFa ?: "") else (state.victorySummaryEn ?: ""),
                color = DowTokens.Ink.copy(alpha = 0.8f),
                fontSize = 10.5.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Box(Modifier.fillMaxWidth().height(1.dp).background(DowTokens.Ink.copy(alpha = 0.25f)))
            Column(Modifier.weight(1f, fill = false).heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                state.players.forEach { player ->
                    val objective = DowContent.secretObjectiveById(if (player.isExiled) player.exileObjectiveId else player.secretObjectiveId)
                    val won = player.id in winners
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (won) DowTokens.Green.copy(alpha = 0.16f) else DowTokens.Oxblood.copy(alpha = 0.08f))
                            .padding(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(Modifier.size(28.dp).clip(CircleShape)) {
                            PixelAvatarImage(player.avatarId, Modifier.size(28.dp).clip(CircleShape))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(player.name, color = DowTokens.Ink, fontWeight = FontWeight.Black, fontSize = 10.sp)
                            if (objective != null) {
                                Text(
                                    text = (if (strings.isPersian) objective.titleFa else objective.titleEn) +
                                        if (player.isBetrayer) " · ${strings.betrayer}" else "",
                                    color = if (player.isBetrayer) DowTokens.Crimson else DowTokens.Ink.copy(alpha = 0.6f),
                                    fontSize = 8.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Text(
                            if (won) strings.winner else strings.t("Lost", "باخت"),
                            color = if (won) DowTokens.Green else DowTokens.Oxblood,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp,
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onRematch,
                    colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Oxblood),
                    modifier = Modifier.weight(1f),
                ) { Text(strings.remake, fontSize = 10.sp) }
                Button(
                    onClick = onExit,
                    colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Charcoal),
                    modifier = Modifier.weight(1f),
                ) { Text(strings.exit, fontSize = 10.sp) }
            }
        }
    }
}
