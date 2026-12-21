package com.example.games.deadofwinter.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRadioHelper
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.preparation.GamePreparationToggleCard
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.profile.ProfileAvatarPickerDialog
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.ArtworkDeckLobbyShowcase
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.GuildLobbyBottomBar
import com.example.core.ui.GuildLobbyHeader
import com.example.core.ui.GuildLobbyScaffold
import com.example.core.ui.GuildLobbySettingsSummaryCard
import com.example.core.ui.GuildMatchSettingsSheet
import com.example.core.ui.GuildMenuSectionHeader
import com.example.core.ui.HostLeaveOrTerminateDialog
import com.example.core.ui.LobbyArtCardPreview
import com.example.core.ui.NearbyPermissionStatusBanner
import com.example.core.ui.PressableTabletopCard
import com.example.core.ui.SavedLocalMatchBannerCard
import com.example.core.ui.openAppPermissionSettings
import com.example.core.ui.rememberNearbyPermissionGate
import com.example.core.voice.NearbyHostVoicePolicyCard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowBotDifficulty
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowArchiveDialog
import com.example.games.deadofwinter.ui.components.DowArchiveTab
import com.example.games.deadofwinter.ui.components.DowCardArtCatalog
import com.example.games.deadofwinter.ui.components.DowHelpTip
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState

/**
 * Shared GuildHall gilded curved header delegating directly to [GuildLobbyHeader].
 */
@Composable
internal fun DowGuildLobbyHeader(
    title: String,
    subtitle: String,
    leadingIcon: ImageVector,
    backTestTag: String,
    onBack: () -> Unit,
    onOpenArchive: (() -> Unit)? = null,
) {
    GuildLobbyHeader(
        title = title,
        subtitle = subtitle,
        leadingIcon = leadingIcon,
        backTestTag = backTestTag,
        onBack = onBack,
        onOpenRules = onOpenArchive,
        rulesTestTag = "dow_lobby_archive_btn",
    )
}

@Composable
private fun dowSummaryPills(
    uiState: DowUiState,
    strings: DowStrings,
): List<String> {
    val scenarios = remember(uiState.settings.includedSets, uiState.settings.modules) {
        DowContent.scenariosFor(uiState.settings)
    }
    val activeScenario = scenarios.firstOrNull { it.id == uiState.settings.scenarioId }
    val scenarioLabel = if (activeScenario != null) {
        if (strings.isPersian) activeScenario.titleFa else activeScenario.titleEn
    } else {
        strings.t("Random Story", "داستان تصادفی")
    }
    val editionsLabel = strings.t(
        "${uiState.settings.includedSets.size} Editions",
        "${strings.digit(uiState.settings.includedSets.size)} نسخه",
    )
    val variantsCount = uiState.settings.variants.count { it != DowVariant.FIRST_PLAYER_VOTE.name }
    val variantsLabel = strings.t(
        "$variantsCount Variants",
        "${strings.digit(variantsCount)} حالت",
    )
    val modulesLabel = if (uiState.settings.modules.isNotEmpty()) {
        strings.t(
            "${uiState.settings.modules.size} Modules",
            "${strings.digit(uiState.settings.modules.size)} ماژول",
        )
    } else {
        null
    }
    val prepLabel = if (uiState.preparationStageEnabled) {
        strings.t("Prep Stage On", "مرحله آماده‌سازی")
    } else {
        null
    }
    return listOfNotNull(scenarioLabel, editionsLabel, variantsLabel, modulesLabel, prepLabel)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DowMatchSettingsContent(
    uiState: DowUiState,
    strings: DowStrings,
    viewModel: DowSessionViewModel,
    canEditPrep: Boolean,
    showNearbyVoice: Boolean = false,
    isNearbyHost: Boolean = false,
    isNearbyGuestConnected: Boolean = false,
) {
    val scenarios = remember(uiState.settings.includedSets, uiState.settings.modules) {
        DowContent.scenariosFor(uiState.settings)
    }


/**
 * Settings section header with an in-flow help question mark. The tip sits in the
 * header row itself (never over the chips below) and explains every option in the
 * section in plain language.
 */


    // 1. Editions
    DowSettingsSectionHeader(
        title = strings.t("INCLUDED EDITIONS", "نسخه‌های فعال"),
        helpEn = "Each edition contributes the survivor, item and location cards it shipped with. Dead of Winter is the base game; The Long Night adds Raxxon, improvements, despair and more survivors; Warring Colonies adds the rival colony and its two-player duel cards; Promos adds standalone bonus survivors and items. Turning an edition off removes its cards from this match.",
        helpFa = "هر نسخه کارت‌های بازمانده، کالا و مکان خودش را اضافه می‌کند. «زمستان مردگان» بازی پایه است؛ «شب طولانی» راکسون، بهسازی‌ها، ناامیدی و بازمانده‌های بیشتر می‌آورد؛ «مستعمره‌های متخاصم» مستعمره رقیب و کارت‌های دوئل دو نفره را اضافه می‌کند؛ «کارت‌های ویژه» بازمانده‌ها و کالاهای جایزه مستقل را. با خاموش کردن هر نسخه، کارت‌هایش از این مسابقه حذف می‌شود.",
        strings = strings,
        tipTag = "dow_help_editions",
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DowSet.entries.forEach { set ->
            FilterChip(
                selected = uiState.settings.hasSet(set),
                onClick = { viewModel.toggleSet(set) },
                label = { Text(if (strings.isPersian) set.labelFa else set.labelEn) },
                modifier = Modifier.testTag("dow_set_${set.name}"),
            )
        }
    }

    // 2. Scenario Picker & Briefing Preview
    DowSettingsSectionHeader(
        title = "${strings.scenario.uppercase()} (${strings.digit(scenarios.size)})",
        helpEn = "A story sets the main objective, starting morale and the round limit. Random Story picks one compatible with the enabled editions. The briefing under the chips shows the exact goal text this match will use; the Hardcore Objective variant swaps in the tougher goal for the same story.",
        helpFa = "داستان، هدف اصلی، روحیه شروع و سقف دورها را تعیین می‌کند. «داستان تصادفی» یکی از داستان‌های سازگار با نسخه‌های فعال را انتخاب می‌کند. خلاصه زیر گزینه‌ها متن دقیق هدف این مسابقه را نشان می‌دهد؛ با فعال بودن «هدف سخت‌گیرانه»، هدف دشوارتر همان داستان اعمال می‌شود.",
        strings = strings,
        tipTag = "dow_help_scenario",
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FilterChip(
            selected = uiState.settings.scenarioId == null,
            onClick = { viewModel.setScenario(null) },
            label = { Text(strings.t("Random Story", "داستان تصادفی")) },
            modifier = Modifier.testTag("dow_scenario_random"),
        )
        scenarios.forEach { sc ->
            FilterChip(
                selected = uiState.settings.scenarioId == sc.id,
                onClick = { viewModel.setScenario(sc.id) },
                label = {
                    Text(
                        text = if (strings.isPersian) sc.titleFa else sc.titleEn,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                modifier = Modifier.testTag("dow_scenario_${sc.id}"),
            )
        }
    }

    val chosenScenario = scenarios.firstOrNull { it.id == uiState.settings.scenarioId }
    if (chosenScenario != null) {
        val goal = if (uiState.settings.isHardcore()) chosenScenario.hardcoreGoal else chosenScenario.goal
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (strings.isPersian) chosenScenario.titleFa else chosenScenario.titleEn,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${strings.morale} ${strings.digit(chosenScenario.startingMorale)} · ${strings.round} ${strings.digit(chosenScenario.rounds)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BurnishedGold,
                    )
                }
                Text(
                    text = if (strings.isPersian) goal.descriptionFa else goal.descriptionEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    // 3. Variants
    DowSettingsSectionHeader(
        title = strings.variants.uppercase(),
        helpEn = "A hidden betrayer is part of every non-coop table (use Guaranteed Betrayer below to control whether the role is certain). Full Co-op removes the traitor entirely. Panic Deck adds the optional colony-noise Panic cards. Rest at Colony adds the optional Rest action. Player Elimination lets dead players leave the table. Hardcore Objective uses the harder goal. Despair Tokens add despair markers that must be cleared. Lone Wolf gives one player a private solo objective. Morale Exile Trial automatically summons an exile vote whenever morale drops.",
        helpFa = "خیانتکار پنهان بخشی از هر میز غیرهمکارانه است (برای قطعی یا احتمالی بودن نقش از «خیانتکار قطعی» پایین استفاده کنید). «همکاری کامل» خائن را حذف می‌کند. «دسته وحشت» کارت‌های اختیاری وحشت را اضافه می‌کند. «استراحت در کلنی» اقدام اختیاری استراحت را فعال می‌کند. «حذف بازیکن» به بازیکنان مرده اجازه خروج می‌دهد. «هدف سخت‌گیرانه» هدف دشوارتر را اعمال می‌کند. «نشانه‌های ناامیدی» نشانه‌هایی اضافه می‌کند. «گرگ تنها» هدف انفرادی خصوصی می‌دهد. «دادگاه تبعید روحیه» با هر افت روحیه خودکار رأی تبعید تشکیل می‌دهد.",
        strings = strings,
        tipTag = "dow_help_variants",
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DowVariant.entries
            .filter { it != DowVariant.FIRST_PLAYER_VOTE && it != DowVariant.BETRAYAL }
            .forEach { variant ->
                FilterChip(
                    selected = uiState.settings.hasVariant(variant),
                    onClick = { viewModel.toggleVariant(variant) },
                    label = { Text(if (strings.isPersian) variant.labelFa else variant.labelEn) },
                    modifier = Modifier.testTag("dow_variant_${variant.name}"),
                )
            }
    }

    // 4. Expansion Modules
    DowSettingsSectionHeader(
        title = strings.modules.uppercase(),
        helpEn = "Raxxon adds the Raxxon search site, experimental items and the exposure deck. Improvements unlock colony upgrades paid for with action dice. Bandits adds roaming raiders that can rob survivors. Random Items widens the item variety found in every search deck.",
        helpFa = "«راکسون» مکان جست‌وجوی راکسون، کالاهای آزمایشی و دسته مواجهه را اضافه می‌کند. «بهسازی‌ها» ارتقاهای کلنی را که با تاس اقدام پرداخت می‌شوند باز می‌کند. «راهزنان» مهاجمان دوره‌گردی اضافه می‌کند که می‌توانند بازمانده‌ها را غارت کنند. «کالاهای تصادفی» تنوع کالاهای هر دسته جست‌وجو را بیشتر می‌کند.",
        strings = strings,
        tipTag = "dow_help_modules",
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DowModule.entries.forEach { mod ->
            FilterChip(
                selected = uiState.settings.hasModule(mod),
                onClick = { viewModel.toggleModule(mod) },
                label = { Text(if (strings.isPersian) mod.labelFa else mod.labelEn) },
                modifier = Modifier.testTag("dow_module_${mod.name}"),
            )
        }
    }

    // 5. Narrative & Betrayal Rules
    DowSettingsSectionHeader(
        title = strings.t("TABLE RULES", "قوانین میز"),
        helpEn = "These switches change how this table runs. Crossroads draws and triggers a private story card every turn. Guaranteed Betrayer forces one traitor instead of leaving betrayal to chance. Mature Crossroads Stories allows darker card text. Action Focus Pulse zooms the affected site and survivor after each action; turn it off for a completely still board.",
        helpFa = "این کلیدها رفتار همین میز را تغییر می‌دهند. «چهارراه» هر نوبت یک کارت داستانی خصوصی می‌کشد و فعال می‌کند. «خیانتکار قطعی» وجود یک خائن را تضمین می‌کند. «کارت‌های چهارراه بزرگسال» متن‌های تیره‌تر را مجاز می‌کند. «پالس تمرکز اقدام» پس از هر اقدام مکان و بازمانده درگیر را بزرگ‌نمایی می‌کند.",
        strings = strings,
        tipTag = "dow_help_table_rules",
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = strings.t("Crossroads Narrative Deck", "دسته کارت‌های چهارراه"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                DowHelpTip(
                    textEn = "When on, a private Crossroads watch card is drawn automatically at the start of each turn and triggers when its condition is met. Only the active player reads it.",
                    textFa = "با فعال بودن، هر نوبت در آغاز یک کارت نگهبان چهارراه به‌صورت خودکار کشیده می‌شود و هنگام تحقق شرطش فعال می‌گردد. فقط بازیکن فعال آن را می‌خواند.",
                    strings = strings,
                    compact = true,
                    testTag = "dow_help_crossroads_rule",
                )
                Switch(
                    checked = uiState.settings.crossroadsEnabled,
                    onCheckedChange = viewModel::setCrossroadsEnabled,
                    modifier = Modifier.testTag("dow_crossroads_switch"),
                )
            }
            if (!uiState.settings.isCoop() && !uiState.settings.isPrisonersDilemma()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = strings.t("Guaranteed Betrayer", "خیانتکار قطعی"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    DowHelpTip(
                        textEn = "Guarantees one player is the traitor instead of leaving the role to chance. Turn it off for the standard hidden-pool possibility.",
                        textFa = "تضمین می‌کند یک بازیکن خائن باشد، به‌جای اینکه نقش به شانس سپرده شود. خاموش کردن آن حالت استاندارد استخر پنهان را فعال می‌کند.",
                        strings = strings,
                        compact = true,
                        testTag = "dow_help_betrayal_rule",
                    )
                    Switch(
                        checked = uiState.settings.betrayalGuaranteed,
                        onCheckedChange = viewModel::setBetrayalGuaranteed,
                        modifier = Modifier.testTag("dow_betrayal_guaranteed_switch"),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = strings.t("Mature Crossroads Stories", "کارت‌های چهارراه بزرگسال"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                DowHelpTip(
                    textEn = "Allows Crossroads cards with darker or more graphic story text. Turn it off for a milder deck.",
                    textFa = "اجازه می‌دهد کارت‌های چهارراه با متن تیره‌تر یا خشن‌تر وارد شوند. برای دسته‌ای ملایم‌تر خاموشش کنید.",
                    strings = strings,
                    compact = true,
                    testTag = "dow_help_mature_rule",
                )
                Switch(
                    checked = uiState.settings.matureContentEnabled,
                    onCheckedChange = viewModel::setMatureContentEnabled,
                    modifier = Modifier.testTag("dow_mature_content_switch"),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.t("Action Focus Pulse", "پالس تمرکز اقدام"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = strings.t(
                            "Zoom & pulse the affected site and survivor after each action",
                            "بزرگ‌نمایی و پالس مکان و بازمانده درگیر بعد از هر اقدام",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DowHelpTip(
                    textEn = "A short Risk-like camera pulse highlights the board location and survivor touched by the latest action, including bot turns. Tap anywhere to skip it; switch this off for a completely still board.",
                    textFa = "یک پالس کوتاه شبیه ریسک، مکان و بازمانده درگیر آخرین اقدام را برجسته می‌کند، حتی نوبت ربات‌ها. با لمس هرجا رد می‌شود؛ برای تخته کاملاً ثابت این گزینه را خاموش کنید.",
                    strings = strings,
                    compact = true,
                    testTag = "dow_action_focus_help_tip",
                )
                Spacer(Modifier.width(4.dp))
                Switch(
                    checked = uiState.settings.actionFocusEnabled,
                    onCheckedChange = viewModel::setActionFocusEnabled,
                    modifier = Modifier.testTag("dow_action_focus_switch"),
                )
            }
        }
    }

    if (showNearbyVoice) {
        NearbyHostVoicePolicyCard(
            isHost = isNearbyHost,
            isConnectedToHost = isNearbyGuestConnected,
            voiceChatEnabled = uiState.nearbyVoiceChatEnabled,
            isPersian = strings.isPersian,
            onToggleVoiceChat = viewModel::setNearbyVoiceChatEnabled,
        )
    }

    GamePreparationToggleCard(
        enabled = uiState.preparationStageEnabled,
        canEdit = canEditPrep,
        isPersian = strings.isPersian,
        onToggle = viewModel::setPreparationStageEnabled,
    )
}

@Composable
fun DowPassAndPlayLobbyScreen(
    uiState: DowUiState,
    strings: DowStrings,
    viewModel: DowSessionViewModel,
    onBack: () -> Unit,
    onStartMatch: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val haptics = rememberBoardHaptics()
    var showArchive by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var editingAvatarSeat by remember { mutableStateOf<LobbySeat?>(null) }

    val summaryPills = dowSummaryPills(uiState, strings)
    val botCount = uiState.passAndPlaySeats.count { it.isBot }
    val humanCount = uiState.passAndPlaySeats.size - botCount

    GuildLobbyScaffold(
        title = "${strings.title} · ${strings.passAndPlay}",
        subtitle = strings.subtitle,
        leadingIcon = Icons.Default.AcUnit,
        backTestTag = "dow_pnp_back_btn",
        onBack = onBack,
        onOpenSettings = { showSettingsSheet = true },
        settingsTestTag = "dow_lobby_settings_btn",
        onOpenRules = { showArchive = true },
        rulesTestTag = "dow_lobby_archive_btn",
        rootTestTag = "dow_pnp_lobby",
        bottomBar = {
            GuildLobbyBottomBar(
                leftSummary = summaryPills.firstOrNull().orEmpty(),
                rightSummary = strings.t(
                    "$humanCount Human · $botCount Bot",
                    "${strings.digit(humanCount)} انسان · ${strings.digit(botCount)} ربات",
                ),
                ctaLabel = strings.start,
                ctaIcon = Icons.Default.PlayArrow,
                ctaEnabled = uiState.passAndPlaySeats.size >= 2,
                ctaTestTag = "dow_pnp_start_btn",
                onCtaClick = {
                    haptics.milestoneConfirm()
                    viewModel.startPassAndPlayMatch()
                    if (viewModel.uiState.value.gameState != null) onStartMatch()
                },
            )
        },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            uiState.savedLocalMatch?.let { saved ->
                item {
                    SavedLocalMatchBannerCard(
                        summary = saved,
                        gameTitle = strings.title,
                        isPersian = strings.isPersian,
                        onResume = {
                            if (viewModel.resumeSavedLocalMatch()) onStartMatch()
                        },
                        onRestart = { viewModel.discardSavedLocalMatch() },
                    )
                }
            }

            item(key = "dow_deck_showcase") {
                val deckCards = remember(strings.isPersian) {
                    listOf(
                        LobbyArtCardPreview(
                            artRes = DowCardArtCatalog.itemArtworkRes(DowItemKind.FOOD),
                            label = strings.t("Supplies", "تدارکات"),
                            accentColor = DeadOfWinterPalette.SymbolFood,
                        ),
                        LobbyArtCardPreview(
                            artRes = DowCardArtCatalog.itemArtworkRes(DowItemKind.MEDICINE),
                            label = strings.t("Gear", "تجهیزات"),
                            accentColor = DeadOfWinterPalette.SymbolMedicine,
                        ),
                        LobbyArtCardPreview(
                            artRes = DowCardArtCatalog.crossroadsArtworkRes(),
                            label = strings.crossroads,
                            accentColor = DeadOfWinterPalette.CrossroadsHeaderAmber,
                        ),
                        LobbyArtCardPreview(
                            artRes = DowCardArtCatalog.crisisArtworkRes(),
                            label = strings.crisis,
                            accentColor = DeadOfWinterPalette.BiohazardCrimson,
                        ),
                        LobbyArtCardPreview(
                            artRes = DowCardArtCatalog.objectiveArtworkRes(),
                            label = strings.t("Objectives", "اهداف"),
                            accentColor = BurnishedGoldBright,
                        ),
                    )
                }
                ArtworkDeckLobbyShowcase(
                    cards = deckCards,
                    title = strings.t("Colony Decks Ready", "دسته‌های کارت کلنی آماده است"),
                    subtitle = strings.t(
                        "Items · Crossroads · Crisis · Secret Objectives",
                        "تدارکات · چهارراه · بحران · اهداف پنهان",
                    ),
                    animationKey = Pair(uiState.settings.scenarioId, uiState.settings.includedSets.size),
                    testTag = "dow_lobby_card_showcase",
                )
            }

            // Uncluttered Match Configuration Summary Card (opens Match Settings Sheet)
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        DowHelpTip(
                            textEn = "Choose editions, a story, variants, modules, Crossroads, and the Action Focus Pulse. Everything here is applied when you start the match.",
                            textFa = "نسخه‌ها، داستان، حالت‌ها، ماژول‌ها، چهارراه و پالس تمرکز اقدام را انتخاب کنید. همه این‌ها هنگام شروع مسابقه اعمال می‌شوند.",
                            strings = strings,
                            testTag = "dow_pnp_config_help_tip",
                            compact = true,
                        )
                    }
                    GuildLobbySettingsSummaryCard(
                        title = strings.t("Match Settings & Scenario", "تنظیمات مسابقه و داستان"),
                        subtitle = strings.t("Editions, scenarios, variants, modules & rules", "نسخه‌ها، داستان‌ها، حالت‌ها و قوانین"),
                        summaryPills = summaryPills,
                        customizeLabel = strings.t("Customize", "سفارشی‌سازی"),
                        summaryTestTag = "dow_pnp_settings_summary",
                        onClick = { showSettingsSheet = true },
                    )
                }
            }

            // Player Seats Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${strings.survivors} (${strings.ratio(uiState.passAndPlaySeats.size, 5)})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (uiState.passAndPlaySeats.size < 5) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                viewModel.addPassAndPlaySeat()
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dow_pnp_add_seat_btn"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.t("Add Player", "افزودن بازیکن"))
                        }
                        Spacer(Modifier.width(6.dp))
                        DowHelpTip(
                            textEn = "Adds a fifth seat. Tap the Smart Bot badge on a seat to switch it between a human hot-seat player and a bot.",
                            textFa = "صندلی پنجم را اضافه می‌کند. برای تغییر بین بازیکن انسانی و ربات، نشان ربات روی صندلی را لمس کنید.",
                            strings = strings,
                            compact = true,
                            testTag = "dow_pnp_add_help_tip",
                        )
                    }
                }
            }

            items(uiState.passAndPlaySeats, key = { it.id }) { seat ->
                Box(modifier = Modifier.animateItem()) {
                    DowLobbySeatRow(
                        seat = seat,
                        canRemove = uiState.passAndPlaySeats.size > 2,
                        strings = strings,
                        onNameChange = { viewModel.updatePassAndPlaySeatName(seat.id, it) },
                        onPickAvatar = { editingAvatarSeat = seat },
                        onCycleColor = { viewModel.cyclePassAndPlaySeatColor(seat.id) },
                        onToggleBot = { viewModel.togglePassAndPlaySeatBot(seat.id) },
                        onCycleDifficulty = { viewModel.cyclePassAndPlaySeatBotDifficulty(seat.id) },
                        onRemove = { viewModel.removePassAndPlaySeat(seat.id) },
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showSettingsSheet) {
        GuildMatchSettingsSheet(
            title = strings.t("Dead of Winter Settings", "تنظیمات سرمای مرگ"),
            subtitle = strings.t("All scenarios, editions, variants & table rules", "همه داستان‌ها، نسخه‌ها، حالت‌ها و قوانین میز"),
            onDismiss = { showSettingsSheet = false },
            sheetTestTag = "dow_match_settings_sheet",
        ) {
            DowMatchSettingsContent(
                uiState = uiState,
                strings = strings,
                viewModel = viewModel,
                canEditPrep = true,
            )
        }
    }

    editingAvatarSeat?.let { seat ->
        ProfileAvatarPickerDialog(
            currentName = seat.name,
            currentAvatarId = seat.avatarId,
            onSave = { newName, newAvatar ->
                viewModel.updatePassAndPlaySeatName(seat.id, newName)
                viewModel.updatePassAndPlaySeatAvatar(seat.id, newAvatar)
                editingAvatarSeat = null
            },
            onDismiss = { editingAvatarSeat = null },
        )
    }

    if (showArchive) {
        DowArchiveDialog(
            strings = strings,
            initialTab = DowArchiveTab.RULES,
            onDismiss = { showArchive = false },
        )
    }
}

@Composable
private fun DowLobbySeatRow(
    seat: LobbySeat,
    canRemove: Boolean,
    strings: DowStrings,
    onNameChange: (String) -> Unit,
    onPickAvatar: () -> Unit,
    onCycleColor: () -> Unit,
    onToggleBot: () -> Unit,
    onCycleDifficulty: () -> Unit,
    onRemove: () -> Unit,
) {
    val seatColor = DeadOfWinterPalette.standeeColor(seat.colorIndex)
    val diff = DowBotDifficulty.fromNameSafe(seat.botDifficulty)
    PressableTabletopCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onPickAvatar),
                    contentAlignment = Alignment.Center,
                ) {
                    PixelAvatarMedallion(
                        avatarId = seat.avatarId,
                        ringColor = seatColor,
                        size = 44.dp,
                        isBot = seat.isBot,
                    )
                }
                OutlinedTextField(
                    value = seat.name,
                    onValueChange = onNameChange,
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dow_seat_name_${seat.id}"),
                    label = { Text(if (seat.isBot) strings.t("AI Survivor", "بازمانده هوشمند") else strings.t("Player Name", "نام بازیکن")) },
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onCycleColor)
                        .testTag("dow_seat_color_${seat.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(seatColor)
                            .border(2.dp, BurnishedGoldBright, CircleShape),
                    )
                }
                if (canRemove) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.testTag("dow_seat_remove_${seat.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = strings.cancel,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = seat.isBot,
                    onClick = onToggleBot,
                    leadingIcon = {
                        Icon(
                            imageVector = if (seat.isBot) Icons.Default.SmartToy else Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text(if (seat.isBot) strings.t("Bot", "ربات") else strings.t("Human", "انسان")) },
                    modifier = Modifier.testTag("dow_seat_bot_${seat.id}"),
                )
                if (seat.isBot) {
                    FilterChip(
                        selected = true,
                        onClick = onCycleDifficulty,
                        label = { Text(if (strings.isPersian) diff.labelFa else diff.labelEn) },
                        modifier = Modifier.testTag("dow_seat_diff_${seat.id}"),
                    )
                }
            }
        }
    }
}

@Composable
fun DowNearbyLobbyScreen(
    uiState: DowUiState,
    nearbyState: NearbyConnectionUiState,
    strings: DowStrings,
    viewModel: DowSessionViewModel,
    onBack: () -> Unit,
    onStartMatch: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = rememberBoardHaptics()
    var showHostLeaveDialog by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showArchive by remember { mutableStateOf(false) }

    val nearbyPermissionGate = rememberNearbyPermissionGate()

    val handleBack = {
        if (nearbyState.role == NearbyRole.HOST && nearbyState.connectedEndpoints.isNotEmpty()) {
            showHostLeaveDialog = true
        } else {
            viewModel.stopNearbySession()
            onBack()
        }
    }
    BackHandler(onBack = handleBack)

    val isHost = nearbyState.role == NearbyRole.HOST
    val summaryPills = dowSummaryPills(uiState, strings) + listOf(
        if (uiState.nearbyVoiceChatEnabled) strings.t("Voice On", "صدا روشن") else strings.t("Voice Off", "صدا خاموش"),
    )

    GuildLobbyScaffold(
        title = "${strings.title} · ${strings.nearby}",
        subtitle = strings.t("Local Wi-Fi & Bluetooth Table", "میز محلی وای‌فای و بلوتوث"),
        leadingIcon = Icons.Default.WifiFind,
        backTestTag = "dow_nearby_back_btn",
        onBack = handleBack,
        onOpenSettings = { showSettingsSheet = true },
        settingsTestTag = "dow_nearby_settings_btn",
        onOpenRules = { showArchive = true },
        rulesTestTag = "dow_nearby_archive_btn",
        rootTestTag = "dow_nearby_lobby",
        bottomBar = {
            if (isHost) {
                GuildLobbyBottomBar(
                    leftSummary = summaryPills.firstOrNull().orEmpty(),
                    rightSummary = "${strings.survivors}: ${strings.ratio(uiState.nearbyRoster.size, 5)}",
                    ctaLabel = strings.start,
                    ctaIcon = Icons.Default.PlayArrow,
                    ctaEnabled = uiState.nearbyRoster.size >= 2,
                    ctaTestTag = "dow_nearby_start_btn",
                    onCtaClick = {
                        haptics.milestoneConfirm()
                        viewModel.startNearbyMatchAsHost()
                        if (viewModel.uiState.value.gameState != null) onStartMatch()
                    },
                )
            }
        },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!nearbyPermissionGate.hasPermissions) {
                item {
                    NearbyPermissionStatusBanner(
                        gate = nearbyPermissionGate,
                        isPersian = strings.isPersian,
                        testTagPrefix = "dow_nearby_permission",
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.cardTap()
                            nearbyPermissionGate.runWithPermissions {
                                viewModel.startNearbyHost()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("dow_nearby_host_btn"),
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = IvoryCardSurface)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.t("Host Table", "میزبانی میز"), color = IvoryCardSurface, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            haptics.cardTap()
                            nearbyPermissionGate.runWithPermissions {
                                viewModel.startNearbyScan()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("dow_nearby_join_btn"),
                    ) {
                        Icon(Icons.Default.BluetoothConnected, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.t("Find Table", "جست‌وجوی میز"))
                    }

                    DowHelpTip(
                        textEn = "Host Table opens a local Wi-Fi/Bluetooth room on this device. Find Table scans for nearby hosts. The host starts the match once seats are filled.",
                        textFa = "میزبانی میز یک اتاق محلی وای‌فای/بلوتوث روی این دستگاه باز می‌کند. جست‌وجوی میز میزبان‌های نزدیک را پیدا می‌کند. میزبان پس از پر شدن صندلی‌ها بازی را شروع می‌کند.",
                        strings = strings,
                        compact = true,
                        testTag = "dow_nearby_mode_help_tip",
                    )
                }
            }

            // Compact Settings & Voice Policy Summary Card
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        DowHelpTip(
                            textEn = "Host-only settings: scenario, editions, modules and voice policy. Guests can review the same configuration before the match begins.",
                            textFa = "تنظیمات مخصوص میزبان: داستان، نسخه‌ها، ماژول‌ها و سیاست صدا. مهمان‌ها می‌توانند پیش از شروع همان تنظیمات را ببینند.",
                            strings = strings,
                            testTag = "dow_nearby_config_help_tip",
                            compact = true,
                        )
                    }
                    GuildLobbySettingsSummaryCard(
                        title = strings.t("Table Settings & Voice Policy", "تنظیمات میز و گفتگو"),
                        subtitle = strings.t("Scenario, editions, voice chat & prep stage", "داستان، نسخه‌ها، چت صوتی و آماده‌سازی"),
                        summaryPills = summaryPills,
                        customizeLabel = if (isHost) strings.t("Customize", "سفارشی‌سازی") else strings.t("View", "مشاهده"),
                        summaryTestTag = "dow_nearby_settings_summary",
                        onClick = { showSettingsSheet = true },
                    )
                }
            }

            if (nearbyState.statusMessage.isNotBlank()) {
                item {
                    PressableTabletopCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = nearbyState.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = { openAppPermissionSettings(context) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(strings.t("Permissions", "مجوزها"))
                            }
                        }
                    }
                }
            }

            // Discovered Tables (for guests)
            if (nearbyState.discoveredTables.isNotEmpty()) {
                items(nearbyState.discoveredTables, key = { it.endpointId }) { table ->
                    PressableTabletopCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            nearbyPermissionGate.runWithPermissions {
                                viewModel.connectToNearbyTable(table.endpointId, table.tableName)
                            }
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = table.tableName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.t("Join", "پیوستن"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = ImperialJade,
                            )
                        }
                    }
                }
            }

            // Connected Roster (with Host Add/Remove AI Bot controls)
            if (uiState.nearbyRoster.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${strings.survivors} (${strings.ratio(uiState.nearbyRoster.size, 5)})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (isHost && uiState.nearbyRoster.size < 5) {
                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    viewModel.addNearbyBot()
                                },
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("dow_nearby_add_bot_btn"),
                            ) {
                                Icon(Icons.Default.SmartToy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.t("Add Bot", "افزودن ربات"))
                            }
                            Spacer(Modifier.width(6.dp))
                            DowHelpTip(
                                textEn = "Seats an AI survivor. Bots use the selected difficulty and act automatically on their turns.",
                                textFa = "یک بازمانده هوش مصنوعی اضافه می‌کند. ربات‌ها از سختی انتخابی استفاده می‌کنند و در نوبت خودکار عمل می‌کنند.",
                                strings = strings,
                                compact = true,
                                testTag = "dow_nearby_add_help_tip",
                            )
                        }
                    }
                }
                items(uiState.nearbyRoster, key = { it.id }) { seat ->
                    PressableTabletopCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PixelAvatarMedallion(
                                avatarId = seat.avatarId,
                                ringColor = DeadOfWinterPalette.standeeColor(seat.colorIndex),
                                size = 40.dp,
                                isBot = seat.isBot,
                            )
                            Text(
                                text = seat.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (seat.host) {
                                Text(
                                    text = strings.t("Host", "میزبان"),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = BurnishedGold,
                                )
                            } else if (isHost && seat.isBot) {
                                IconButton(
                                    onClick = { viewModel.removeNearbyBot(seat.id) },
                                    modifier = Modifier.testTag("dow_nearby_remove_bot_${seat.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = strings.cancel,
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        GuildMatchSettingsSheet(
            title = strings.t("Nearby Table Settings", "تنظیمات میز محلی"),
            subtitle = strings.t("Scenario, editions, voice policy & preparation", "داستان، نسخه‌ها، چت صوتی و آماده‌سازی"),
            onDismiss = { showSettingsSheet = false },
            sheetTestTag = "dow_nearby_settings_sheet",
        ) {
            DowMatchSettingsContent(
                uiState = uiState,
                strings = strings,
                viewModel = viewModel,
                canEditPrep = isHost,
                showNearbyVoice = true,
                isNearbyHost = isHost,
                isNearbyGuestConnected = nearbyState.role == NearbyRole.GUEST && nearbyState.hostEndpointId != null,
            )
        }
    }

    if (showArchive) {
        DowArchiveDialog(
            strings = strings,
            initialTab = DowArchiveTab.RULES,
            onDismiss = { showArchive = false },
        )
    }

    if (showHostLeaveDialog) {
        HostLeaveOrTerminateDialog(
            isPersian = strings.isPersian,
            isOnline = false,
            isLobby = true,
            onTerminateGame = {
                showHostLeaveDialog = false
                viewModel.stopNearbySession()
                onBack()
            },
            onStay = { showHostLeaveDialog = false },
        )
    }
}

@Composable
fun DowSettingsSectionHeader(
    title: String,
    helpEn: String,
    helpFa: String,
    strings: DowStrings,
    tipTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            GuildMenuSectionHeader(title = title)
        }
        DowHelpTip(
            textEn = helpEn,
            textFa = helpFa,
            strings = strings,
            compact = true,
            testTag = tipTag,
        )
    }
}
