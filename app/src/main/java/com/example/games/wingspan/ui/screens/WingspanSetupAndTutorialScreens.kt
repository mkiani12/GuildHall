package com.example.games.wingspan.ui.screens

import com.example.core.theme.WingspanArtPalette

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.AsyncDrawableImage
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.games.wingspan.data.WingspanCatalog
import com.example.games.wingspan.data.WingspanExpansionInfo
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.WingspanExpansion
import com.example.games.wingspan.ui.WingspanStrings
import com.example.games.wingspan.ui.components.WingspanHabitatBadge
import com.example.games.wingspan.ui.components.WingspanPillChip
import com.example.games.wingspan.ui.components.WingspanPrimaryButton
import com.example.games.wingspan.ui.components.WingspanRulesDialog
import com.example.games.wingspan.ui.theme.WingspanTokens
import com.example.games.wingspan.viewmodel.WingspanSeatDraft
import com.example.games.wingspan.viewmodel.WingspanUiState

@Composable
fun WingspanSetupScreen(
    uiState: WingspanUiState,
    onToggleExpansion: (WingspanExpansion) -> Unit,
    onSelectAllExpansions: () -> Unit,
    onClearExpansions: () -> Unit,
    onSetPlayerCount: (Int) -> Unit,
    onUpdateSeatName: (Int, String) -> Unit,
    onToggleSeatBot: (Int) -> Unit,
    onCycleBotDifficulty: (Int) -> Unit,
    onStartMatch: () -> Unit,
    onOpenTutorial: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val isPersian = appStrings.isPersian
    val strings = remember(isPersian) { WingspanStrings(isPersian) }
    var showRules by remember { mutableStateOf(false) }
    val bg = WingspanTokens.uiBackground
    val birdCount = remember(uiState.expansions) { WingspanCatalog.allBirdIdsFor(uiState.expansions).size }

    Box(modifier = Modifier.fillMaxSize().background(bg)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // ---------------- Hero ----------------
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(330.dp),
            ) {
                AsyncDrawableImage(
                    resId = R.drawable.img_wingspan_hero,
                    contentDescription = strings.appTitle,
                    contentScale = ContentScale.Crop,
                    placeholderColor = WingspanTokens.ForestDeep,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to WingspanArtPalette.C_66000000,
                                0.35f to WingspanArtPalette.C_22000000,
                                0.72f to WingspanArtPalette.C_B3101B17,
                                1.0f to bg,
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.back,
                        onClick = onBack,
                    )
                    Spacer(Modifier.weight(1f))
                    WingspanPillChip(
                        text = strings.rules,
                        selected = true,
                        onClick = { showRules = true },
                        accent = WingspanTokens.GoldBright,
                        modifier = Modifier
                            .background(WingspanArtPalette.C_99101B17, RoundedCornerShape(999.dp))
                            .height(38.dp),
                    )
                    WingspanPillChip(
                        text = strings.howToPlay,
                        selected = true,
                        onClick = onOpenTutorial,
                        accent = WingspanTokens.GoldBright,
                        modifier = Modifier
                            .background(WingspanArtPalette.C_99101B17, RoundedCornerShape(999.dp))
                            .height(38.dp),
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = strings.t("A GILDED TABLETOP EXPEDITION", "یک سفر رومیزی زرین"),
                        color = WingspanTokens.GoldBright,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.2.sp,
                    )
                    Text(
                        text = strings.appTitle,
                        color = WingspanArtPalette.C_FFFFF8E8,
                        fontFamily = WingspanTokens.displayFont(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 40.sp,
                        lineHeight = 42.sp,
                    )
                    Text(
                        text = strings.tagline,
                        color = WingspanArtPalette.C_FFEADFCB,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 17.sp,
                    )
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        HeroTag("${strings.digits(1)}–${strings.digits(5)} ${strings.playersLabel}")
                        HeroTag("${strings.digits(4)} ${strings.t("rounds", "دور")}")
                        HeroTag("${strings.digits(26)} ${strings.t("turns", "نوبت")}")
                        HeroTag("${strings.digits(birdCount)} ${strings.t("birds", "پرنده")}")
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // ---------------- Expansions ----------------
                SectionHeader(
                    title = strings.expansionsTitle,
                    subtitle = strings.expansionsSubtitle,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WingspanPillChip(
                        text = strings.baseOnly,
                        selected = uiState.expansions.isEmpty(),
                        onClick = onClearExpansions,
                    )
                    WingspanPillChip(
                        text = strings.allExpansions,
                        selected = uiState.expansions.size == WingspanExpansion.entries.size,
                        onClick = onSelectAllExpansions,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${strings.digits(uiState.expansions.size)}/${strings.digits(4)}",
                        color = WingspanTokens.uiTextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                val infos = remember { WingspanCatalog.expansionInfos() }
                infos.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        pair.forEach { info ->
                            ExpansionCard(
                                info = info,
                                selected = info.expansion in uiState.expansions,
                                strings = strings,
                                onClick = { onToggleExpansion(info.expansion) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                // ---------------- Table / seats ----------------
                SectionHeader(
                    title = strings.tableTitle,
                    subtitle = strings.turnsPerRound,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(WingspanTokens.uiSurface.copy(alpha = 0.86f))
                        .border(1.1.dp, WingspanTokens.uiBorder, RoundedCornerShape(20.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = strings.playersLabel,
                            color = WingspanTokens.uiTextPrimary,
                            fontFamily = WingspanTokens.displayFont(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            modifier = Modifier.weight(1f),
                        )
                        RoundStepperSmall(
                            icon = Icons.Default.Remove,
                            enabled = uiState.seats.size > 1,
                            onClick = { onSetPlayerCount(uiState.seats.size - 1) },
                        )
                        Text(
                            text = strings.digits(uiState.seats.size),
                            color = WingspanTokens.uiTextPrimary,
                            fontFamily = WingspanTokens.displayFont(),
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            modifier = Modifier.widthIn(min = 24.dp),
                            textAlign = TextAlign.Center,
                        )
                        RoundStepperSmall(
                            icon = Icons.Default.Add,
                            enabled = uiState.seats.size < 5,
                            onClick = { onSetPlayerCount(uiState.seats.size + 1) },
                        )
                    }
                    uiState.seats.forEachIndexed { index, seat ->
                        SeatRow(
                            index = index,
                            seat = seat,
                            strings = strings,
                            onNameChange = { onUpdateSeatName(index, it) },
                            onToggleBot = { onToggleSeatBot(index) },
                            onCycleDifficulty = { onCycleBotDifficulty(index) },
                        )
                    }
                    Text(
                        text = strings.t(
                            "Pass-and-play: hand the device around the table. Every other seat can be a smart bot or a human friend.",
                            "نوبتی: دستگاه را دور میز بچرخانید. هر صندلی دیگر می‌تواند ربات هوشمند یا دوست شما باشد."
                        ),
                        color = WingspanTokens.uiTextMuted,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                    )
                }

                // ---------------- Summary & start ----------------
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    WingspanTokens.ForestDeep.copy(alpha = 0.94f),
                                    WingspanTokens.Forest.copy(alpha = 0.94f),
                                    WingspanTokens.TealDeep.copy(alpha = 0.94f),
                                )
                            )
                        )
                        .border(1.2.dp, WingspanTokens.GoldBright.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                        .padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.t("READY TO TAKE FLIGHT", "آماده پرواز"),
                                color = WingspanTokens.GoldBright,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.4.sp,
                            )
                            Text(
                                text = strings.t(
                                    "${uiState.seats.size} at the table · $birdCount birds",
                                    "${uiState.seats.size} نفر سر میز · $birdCount پرنده"
                                ),
                                color = WingspanArtPalette.C_FFF3E9D7,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = if (uiState.expansions.isEmpty()) {
                                    strings.t("Base game", "بازی پایه")
                                } else {
                                    strings.t(
                                        "${uiState.expansions.size} of 4 expansions",
                                        "${uiState.expansions.size} از ۴ بسته الحاقی"
                                    )
                                },
                                color = WingspanTokens.GoldBright,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        WingspanHabitatBadge(Habitat.FOREST, size = 28.dp)
                        WingspanHabitatBadge(Habitat.GRASSLAND, size = 28.dp)
                        WingspanHabitatBadge(Habitat.WETLAND, size = 28.dp)
                    }
                    WingspanPrimaryButton(
                        text = strings.startExpedition,
                        onClick = onStartMatch,
                        modifier = Modifier.fillMaxWidth().testTag("wingspan_start_btn"),
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showRules) {
        WingspanRulesDialog(isPersian = isPersian, onDismiss = { showRules = false })
    }
}

@Composable
private fun HeroTag(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(WingspanArtPalette.C_99101B17)
            .border(0.8.dp, WingspanTokens.GoldBright.copy(alpha = 0.65f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            color = WingspanTokens.GoldPale,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            color = WingspanTokens.uiTextPrimary,
            fontFamily = WingspanTokens.displayFont(),
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
        )
        Text(
            text = subtitle,
            color = WingspanTokens.uiTextMuted,
            fontSize = 11.5.sp,
            lineHeight = 15.sp,
        )
    }
}

@Composable
private fun ExpansionCard(
    info: WingspanExpansionInfo,
    selected: Boolean,
    strings: WingspanStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .height(158.dp)
            .shadow(if (selected) 9.dp else 3.dp, shape)
            .clip(shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) WingspanTokens.GoldBright else WingspanTokens.Gold.copy(alpha = 0.4f),
                shape = shape,
            )
            .clickable(onClick = onClick),
    ) {
        AsyncDrawableImage(
            resId = info.artRes,
            contentDescription = strings.expansion(info.expansion),
            contentScale = ContentScale.Crop,
            placeholderColor = WingspanTokens.ForestDeep,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to WingspanArtPalette.C_22000000,
                        0.45f to WingspanArtPalette.C_44101B17,
                        1.0f to WingspanArtPalette.C_F2101B17,
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(7.dp)
                .size(25.dp)
                .clip(CircleShape)
                .background(if (selected) WingspanTokens.GoldBright else WingspanArtPalette.C_77101B17)
                .border(1.dp, WingspanTokens.GoldPale.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = WingspanArtPalette.C_FF33240A, modifier = Modifier.size(15.dp))
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = strings.expansion(info.expansion),
                color = WingspanArtPalette.C_FFFFF8E8,
                fontFamily = WingspanTokens.displayFont(),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (strings.isPersian) info.taglineFa else info.taglineEn,
                color = WingspanTokens.GoldBright,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = (if (strings.isPersian) info.featuresFa else info.featuresEn).take(2).joinToString(" · "),
                color = WingspanArtPalette.C_FFD9CEBB,
                fontSize = 8.sp,
                lineHeight = 10.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SeatRow(
    index: Int,
    seat: WingspanSeatDraft,
    strings: WingspanStrings,
    onNameChange: (String) -> Unit,
    onToggleBot: () -> Unit,
    onCycleDifficulty: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(seat.colorHex))
                .border(1.5.dp, WingspanTokens.GoldBright.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = seat.name.take(1).uppercase().ifBlank { "?" },
                color = WingspanArtPalette.C_FFFFF7E8,
                fontFamily = WingspanTokens.displayFont(),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            )
        }
        BasicTextField(
            value = seat.name,
            onValueChange = onNameChange,
            singleLine = true,
            textStyle = TextStyle(
                color = WingspanTokens.uiTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            ),
            cursorBrush = SolidColor(WingspanTokens.GoldBright),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(11.dp))
                .background(WingspanTokens.uiSurfaceAlt.copy(alpha = 0.7f))
                .border(0.9.dp, WingspanTokens.uiBorder, RoundedCornerShape(11.dp))
                .padding(horizontal = 10.dp, vertical = 9.dp),
        )
        if (index == 0) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(WingspanTokens.Forest.copy(alpha = 0.16f))
                    .border(1.dp, WingspanTokens.Forest.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Text(
                    text = strings.youLabel,
                    color = WingspanTokens.Forest,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        } else {
            WingspanPillChip(
                text = if (seat.isBot) strings.botLabel else strings.humanLabel,
                selected = seat.isBot,
                onClick = onToggleBot,
                accent = WingspanTokens.Gold,
            )
            if (seat.isBot) {
                WingspanPillChip(
                    text = if (seat.botLevel >= 2) strings.t("Smart · II", "هوشمند · ۲") else strings.t("Smart · I", "هوشمند · ۱"),
                    selected = false,
                    onClick = onCycleDifficulty,
                    accent = WingspanTokens.Teal,
                )
            }
        }
    }
}

@Composable
private fun RoundStepperSmall(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (enabled) WingspanTokens.Forest else WingspanArtPalette.C_33807A70)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) WingspanArtPalette.C_FFFFF8E8 else WingspanArtPalette.C_99FFFFFF,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun CircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(WingspanArtPalette.C_CC12201B)
            .border(1.1.dp, WingspanTokens.GoldBright.copy(alpha = 0.85f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = WingspanTokens.GoldPale,
            modifier = Modifier.size(21.dp),
        )
    }
}

/** Beautiful standalone field-guide / tutorial screen. */
@Composable
fun WingspanTutorialScreen(
    onBack: () -> Unit,
    onStartSetup: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val isPersian = appStrings.isPersian
    val strings = remember(isPersian) { WingspanStrings(isPersian) }
    var showRules by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(WingspanTokens.uiBackground)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp),
            ) {
                AsyncDrawableImage(
                    resId = R.drawable.img_wingspan_hero,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    placeholderColor = WingspanTokens.ForestDeep,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(WingspanArtPalette.C_66000000, WingspanArtPalette.C_33101B17, WingspanTokens.uiBackground)
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.back,
                        onClick = onBack,
                    )
                    Spacer(Modifier.weight(1f))
                    WingspanPillChip(
                        text = strings.fieldGuideTitle,
                        selected = true,
                        onClick = { showRules = true },
                        accent = WingspanTokens.GoldBright,
                        modifier = Modifier
                            .background(WingspanArtPalette.C_99101B17, RoundedCornerShape(999.dp))
                            .height(38.dp),
                    )
                }
                Text(
                    text = strings.tutorialTitle,
                    color = WingspanArtPalette.C_FFFFF8E8,
                    fontFamily = WingspanTokens.displayFont(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 27.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Three habitats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HabitatGuideCard(Habitat.FOREST, R.drawable.img_wingspan_habitat_forest, "Gain Food", "Take food dice from the birdfeeder.", strings, Modifier.weight(1f))
                    HabitatGuideCard(Habitat.GRASSLAND, R.drawable.img_wingspan_habitat_grassland, "Lay Eggs", "Place eggs on your birds (1 VP each).", strings, Modifier.weight(1f))
                    HabitatGuideCard(Habitat.WETLAND, R.drawable.img_wingspan_habitat_wetland, "Draw Cards", "Draw from the tray or the deck.", strings, Modifier.weight(1f))
                }

                GuideStep(
                    number = "1",
                    title = strings.t("Build your engine", "موتور خود را بسازید"),
                    body = strings.t(
                        "Play birds into their matching habitat rows (left to right). A row of 1, 3 or 5 birds raises that habitat's action payout to 2, 3 or 4. Two or four birds unlock an optional +1 bonus.",
                        "پرندگان را در ردیف زیستگاه هماهنگشان (از چپ به راست) بگذارید. داشتن ۱، ۳ یا ۵ پرنده در یک ردیف، کنش آن زیستگاه را به ۲، ۳ یا ۴ افزایش می‌دهد. ۲ یا ۴ پرنده پاداش اختیاری +۱ را باز می‌کند."
                    ),
                )
                GuideStep(
                    number = "2",
                    title = strings.t("Pay the column's eggs", "تخم‌های ستون را بپردازید"),
                    body = strings.t(
                        "Playing a bird into the 1st slot is free; slots 2–5 cost 1–4 eggs from any of your birds. Brown powers on birds in a row activate automatically whenever you take that habitat's action.",
                        "بازی پرنده در جایگاه اول رایگان است؛ جایگاه‌های ۲ تا ۵ هزینه ۱ تا ۴ تخم از پرندگان شما دارند. قدرت‌های قهوه‌ای پرندگان یک ردیف هنگام انجام کنش آن زیستگاه خودکار فعال می‌شوند."
                    ),
                )
                GuideStep(
                    number = "3",
                    title = strings.t("Watch the round goal", "هدف دور را زیر نظر داشته باشید"),
                    body = strings.t(
                        "Each round has a unique goal. Green tiles score 5 / 2 / 1 for the majority (ties split); blue tiles give 1 VP per item up to 5. Rounds last 8, 7, 6 and 5 turns per player.",
                        "هر دور هدفی یکتا دارد. کاشی‌های سبز برای اکثریت ۵ / ۲ / ۱ امتیاز می‌دهند (تساوی تقسیم می‌شود) و کاشی‌های آبی برای هر مورد تا ۵ امتیاز می‌دهند. دورها به‌ترتیب ۸، ۷، ۶ و ۵ نوبت برای هر بازیکن هستند."
                    ),
                )
                GuideStep(
                    number = "4",
                    title = strings.t("Count the dawn flock", "شمارش گله سپیده‌دم"),
                    body = strings.t(
                        "At game end score birds, eggs, cached food, tucked cards, your bonus card, round goals, and expansion bonuses (nectar majorities, Duet charter). Most unused food breaks ties.",
                        "در پایان بازی پرندگان، تخم‌ها، غذای ذخیره‌شده، کارت‌های جاسازی‌شده، کارت امتیاز، اهداف دور و پاداش‌های بسته‌ها (اکثریت شهد، پیمان دوئت) را بشمارید. غذای استفاده‌نشده بیشتر، تساوی را می‌شکند."
                    ),
                )

                // Expansion gallery
                SectionHeader(
                    title = strings.expansionsTitle,
                    subtitle = strings.t("Expand the flock any way you like.", "گله را به هر شکلی که می‌خواهید گسترش دهید."),
                )
                WingspanCatalog.expansionInfos().forEach { info ->
                    val shape = RoundedCornerShape(18.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                            .clip(shape)
                            .border(1.dp, WingspanTokens.Gold.copy(alpha = 0.5f), shape),
                    ) {
                        AsyncDrawableImage(
                            resId = info.artRes,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            placeholderColor = WingspanTokens.ForestDeep,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(WingspanArtPalette.C_F2101B17, WingspanArtPalette.C_B3101B17, WingspanArtPalette.C_55101B17)
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxWidth(0.78f)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = strings.expansion(info.expansion),
                                color = WingspanArtPalette.C_FFFFF8E8,
                                fontFamily = WingspanTokens.displayFont(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                            )
                            Text(
                                text = (if (isPersian) info.featuresFa else info.featuresEn).joinToString(" · "),
                                color = WingspanArtPalette.C_FFE4D8C2,
                                fontSize = 9.5.sp,
                                lineHeight = 13.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                WingspanPrimaryButton(
                    text = strings.tutorialStart,
                    onClick = onStartSetup,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showRules) {
        WingspanRulesDialog(isPersian = isPersian, onDismiss = { showRules = false })
    }
}

@Composable
private fun HabitatGuideCard(
    habitat: Habitat,
    artRes: Int,
    actionTitle: String,
    actionBody: String,
    strings: WingspanStrings,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(WingspanTokens.uiSurface)
            .border(1.dp, WingspanTokens.Gold.copy(alpha = 0.45f), shape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp),
        ) {
            AsyncDrawableImage(
                resId = artRes,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholderColor = WingspanTokens.ForestDeep,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, WingspanArtPalette.C_B3101B17)))
            )
            WingspanHabitatBadge(
                habitat = habitat,
                size = 26.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp),
            )
            Text(
                text = strings.habitat(habitat),
                color = WingspanArtPalette.C_FFFFF8E8,
                fontFamily = WingspanTokens.displayFont(),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 7.dp, vertical = 5.dp),
            )
        }
        Column(
            modifier = Modifier.padding(7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = actionTitle,
                color = WingspanTokens.habitatColor(habitat),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = actionBody,
                color = WingspanTokens.uiTextMuted,
                fontSize = 8.5.sp,
                lineHeight = 11.sp,
                maxLines = 3,
            )
        }
    }
}

@Composable
private fun GuideStep(
    number: String,
    title: String,
    body: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(WingspanTokens.uiSurface.copy(alpha = 0.86f))
            .border(1.dp, WingspanTokens.uiBorder, RoundedCornerShape(16.dp))
            .padding(11.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(WingspanTokens.Forest),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number,
                color = WingspanTokens.GoldPale,
                fontFamily = WingspanTokens.displayFont(),
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = WingspanTokens.uiTextPrimary,
                fontFamily = WingspanTokens.displayFont(),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
            )
            Text(
                text = body,
                color = WingspanTokens.uiTextMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
        }
    }
}
