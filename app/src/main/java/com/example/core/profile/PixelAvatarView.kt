package com.example.core.profile

import com.example.core.theme.HubPalette
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.GuildEdgeToEdgeDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.AppThemeMode
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.hub.ThemeModeSelectorRow
import kotlin.math.roundToInt

/**
 * Renders a crisp nearest-neighbor 32x32 pixel-art avatar with zero anti-aliasing blur.
 */
@Composable
fun PixelAvatarImage(
    avatarId: Int,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(avatarId) { PixelAvatarCatalog.imageBitmapFor(avatarId) }
    Canvas(modifier = modifier) {
        drawImage(
            image = bitmap,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
            filterQuality = FilterQuality.None,
        )
    }
}

/**
 * Circular medallion framing a 32x32 pixel-art avatar inside a clan ring,
 * with optional active-turn highlight, phase-done check, or Smart Bot badge.
 */
@Composable
fun PixelAvatarMedallion(
    avatarId: Int,
    ringColor: Color,
    size: Dp = 40.dp,
    isActive: Boolean = false,
    isBot: Boolean = false,
    isPhaseDone: Boolean = false,
    frameId: String? = null,
    modifier: Modifier = Modifier,
) {
    val equippedFrame = frameId?.let { GuildProfileFrame.fromId(it) }
    val borderColor = when {
        equippedFrame != null -> equippedFrame.primaryColor
        isActive -> BurnishedGoldBright
        else -> ringColor
    }
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(PixelAvatarCatalog.backgroundColor(avatarId))
                .border(
                    width = if (isActive) 2.5.dp else 1.8.dp,
                    color = borderColor,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            PixelAvatarImage(
                avatarId = avatarId,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (equippedFrame != null) 4.dp else 2.dp)
                    .clip(CircleShape),
            )
        }

        if (equippedFrame != null) {
            GuildAvatarFrameRingCanvas(
                frame = equippedFrame,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (isBot) {
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = HubPalette.Navy_FF1F3B4D,
                border = BorderStroke(1.dp, BurnishedGoldBright),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Text(
                    text = LocalAppStrings.current.botBadgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 7.sp,
                        lineHeight = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = BurnishedGoldBright,
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp),
                )
            }
        } else if (isPhaseDone) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size * 0.38f).coerceAtLeast(14.dp))
                    .clip(CircleShape)
                    .background(ImperialJade)
                    .border(1.2.dp, IvoryCardSurface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = IvoryCardSurface,
                    modifier = Modifier.size(10.dp),
                )
            }
        }
    }
}

/**
 * Main Menu Profile & 30 Funny Pixel-Art Avatar Studio dialog.
 */
@Composable
fun ProfileAvatarPickerDialog(
    currentName: String,
    currentAvatarId: Int,
    onSave: (name: String, avatarId: Int) -> Unit,
    onDismiss: () -> Unit,
    themeMode: AppThemeMode? = null,
    onSelectThemeMode: ((AppThemeMode) -> Unit)? = null,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    var draftName by remember(currentName) { mutableStateOf(currentName) }
    var draftAvatarId by remember(currentAvatarId) { mutableIntStateOf(currentAvatarId) }
    val selectedSpec = PixelAvatarCatalog.specFor(draftAvatarId)

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, BurnishedGold),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
                .testTag("profile_avatar_picker_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.profileStudioTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.choosePixelAvatarHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = strings.cancelLabel,
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                // Live Preview + Editable Name
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            PixelAvatarMedallion(
                                avatarId = draftAvatarId,
                                ringColor = MaterialTheme.colorScheme.primary,
                                size = 76.dp,
                                isActive = true,
                            )
                            Text(
                                text = if (strings.isPersian) selectedSpec.titleFa else selectedSpec.titleEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        OutlinedTextField(
                            value = draftName,
                            onValueChange = { draftName = it.take(24) },
                            label = { Text(strings.displayNameLabel) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_name_input"),
                        )
                    }
                }

                // Optional Global Appearance Selector (Auto / Light / Dark)
                if (themeMode != null && onSelectThemeMode != null) {
                    ThemeModeSelectorRow(
                        selectedMode = themeMode,
                        onSelectMode = onSelectThemeMode,
                    )
                }

                // 30 Funny 32x32 Pixel-Art Avatar Grid (spacious cards for clear viewing)
                Text(
                    text = "${strings.pixelAvatarGalleryHeader} (${strings.digits(PixelAvatarCatalog.all.size)})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 92.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("avatar_picker_grid"),
                    contentPadding = PaddingValues(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(PixelAvatarCatalog.all, key = { it.id }) { spec ->
                        val selected = spec.id == draftAvatarId
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.tertiaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                )
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable {
                                    haptics.cardTap()
                                    draftAvatarId = spec.id
                                }
                                .padding(6.dp)
                                .testTag("avatar_option_${spec.id}"),
                        ) {
                            PixelAvatarImage(
                                avatarId = spec.id,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (strings.isPersian) spec.titleFa else spec.titleEn,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                // Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.cancelLabel)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            haptics.milestoneConfirm()
                            onSave(draftName, draftAvatarId)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                        modifier = Modifier.testTag("profile_save_button"),
                    ) {
                        Text(strings.saveLabel, color = IvoryCardSurface)
                    }
                }
            }
        }
    }
}

/**
 * Compact Avatar-Only Picker dialog for Pass-and-Play seats.
 */
@Composable
fun SeatAvatarPickerDialog(
    seatName: String,
    currentAvatarId: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, BurnishedGold),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 520.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "$seatName · ${strings.pixelAvatarGalleryHeader}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = strings.cancelLabel,
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 92.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(PixelAvatarCatalog.all, key = { it.id }) { spec ->
                        val selected = spec.id == currentAvatarId
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.tertiaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable {
                                    haptics.cardTap()
                                    onSelect(spec.id)
                                }
                                .padding(6.dp),
                        ) {
                            PixelAvatarImage(
                                avatarId = spec.id,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (strings.isPersian) spec.titleFa else spec.titleEn,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BotChipTag(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = HubPalette.Navy_FF1F3B4D,
        border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.7f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Default.SmartToy,
                contentDescription = null,
                tint = BurnishedGoldBright,
                modifier = Modifier.size(11.dp),
            )
            Text(
                text = LocalAppStrings.current.botBadgeLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = BurnishedGoldBright,
            )
        }
    }
}
