package com.example.core.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.achievements.AchievementId
import com.example.core.achievements.LocalAchievementState
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.CatanPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.MonopolyPalette
import com.example.core.theme.WarmIvoryText
import com.example.core.theme.WarmSepiaSubtext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Heirloom portrait frames unlocked progressively from GuildHall Trophy Hall achievements.
 */
enum class GuildProfileFrame(
    val id: String,
    val nameEn: String,
    val nameFa: String,
    val unlockHintEn: String,
    val unlockHintFa: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val ornamentCount: Int,
) {
    CLASSIC_BRASS(
        id = "classic_brass",
        nameEn = "Classic Brass",
        nameFa = "برنج کلاسیک",
        unlockHintEn = "Starter Guild frame",
        unlockHintFa = "قاب پایه تالار",
        primaryColor = BurnishedGold,
        secondaryColor = BurnishedGoldBright,
        ornamentCount = 0,
    ),
    PARLOR_MAHOGANY(
        id = "parlor_mahogany",
        nameEn = "Heirloom Walnut",
        nameFa = "گردوی اصیل",
        unlockHintEn = "Starter Guild frame",
        unlockHintFa = "قاب پایه تالار",
        primaryColor = MonopolyPalette.BoardWoodBevel,
        secondaryColor = BurnishedGold,
        ornamentCount = 4,
    ),
    IMPERIAL_JADE(
        id = "imperial_jade",
        nameEn = "Imperial Jade",
        nameFa = "یشم سلطنتی",
        unlockHintEn = "Unlock any 1 Trophy",
        unlockHintFa = "کسب ۱ افتخار",
        primaryColor = ImperialJade,
        secondaryColor = BurnishedGoldBright,
        ornamentCount = 4,
    ),
    CRIMSON_LACQUER(
        id = "crimson_lacquer",
        nameEn = "Crimson Lacquer",
        nameFa = "لاک یاقوتی",
        unlockHintEn = "Unlock any 3 Trophies",
        unlockHintFa = "کسب ۳ افتخار",
        primaryColor = LacquerRed,
        secondaryColor = BurnishedGoldBright,
        ornamentCount = 6,
    ),
    ATLANTIC_TYCOON(
        id = "atlantic_tycoon",
        nameEn = "Atlantic Tycoon",
        nameFa = "سلطان آتلانتیک",
        unlockHintEn = "Earn a Monopoly Classic trophy",
        unlockHintFa = "کسب افتخار در مونوپولی",
        primaryColor = MonopolyPalette.BrassMid,
        secondaryColor = MonopolyPalette.BrassHighlight,
        ornamentCount = 8,
    ),
    CATAN_SOVEREIGN(
        id = "catan_sovereign",
        nameEn = "Catan Compass",
        nameFa = "قطب‌نمای کاتان",
        unlockHintEn = "Earn a Catan Classic trophy",
        unlockHintFa = "کسب افتخار در کاتان",
        primaryColor = CatanPalette.OceanShallow,
        secondaryColor = CatanPalette.CompassGold,
        ornamentCount = 8,
    ),
    GRAND_STRATEGIST(
        id = "grand_strategist",
        nameEn = "Royal Sapphire",
        nameFa = "یاقوت کبود",
        unlockHintEn = "Unlock any 6 Trophies",
        unlockHintFa = "کسب ۶ افتخار",
        primaryColor = MonopolyPalette.GroupDarkBlue,
        secondaryColor = BurnishedGoldBright,
        ornamentCount = 10,
    ),
    GUILD_IMMORTAL(
        id = "guild_immortal",
        nameEn = "Guild Immortal",
        nameFa = "جاودانه تالار",
        unlockHintEn = "Unlock 12+ Trophies",
        unlockHintFa = "کسب ۱۲ افتخار",
        primaryColor = CatanPalette.WaxSealGold,
        secondaryColor = CatanPalette.WaxSealCrimson,
        ornamentCount = 12,
    );

    fun title(isPersian: Boolean): String = if (isPersian) nameFa else nameEn
    fun unlockHint(isPersian: Boolean): String = if (isPersian) unlockHintFa else unlockHintEn

    companion object {
        fun fromId(id: String?): GuildProfileFrame =
            entries.firstOrNull { it.id == id } ?: CLASSIC_BRASS
    }
}

/**
 * Equippable GuildHall parlor titles unlocked from real achievement milestones.
 */
enum class GuildProfileTitle(
    val id: String,
    val labelEn: String,
    val labelFa: String,
    val unlockHintEn: String,
    val unlockHintFa: String,
    val accentColor: Color,
) {
    GUILD_INITIATE(
        id = "guild_initiate",
        labelEn = "Guild Initiate",
        labelFa = "عضو تالار",
        unlockHintEn = "Starter title",
        unlockHintFa = "عنوان پایه",
        accentColor = BurnishedGold,
    ),
    PARLOR_REGULAR(
        id = "parlor_regular",
        labelEn = "Parlor Regular",
        labelFa = "همنشین سالن",
        unlockHintEn = "Starter title",
        unlockHintFa = "عنوان پایه",
        accentColor = MonopolyPalette.BoardWoodBevel,
    ),
    CROWNED_VICTOR(
        id = "crowned_victor",
        labelEn = "Crowned Victor",
        labelFa = "فاتح تاج‌دار",
        unlockHintEn = "Unlock any 1 Trophy",
        unlockHintFa = "کسب ۱ افتخار",
        accentColor = ImperialJade,
    ),
    ATLANTIC_TYCOON(
        id = "atlantic_tycoon",
        labelEn = "Atlantic City Tycoon",
        labelFa = "سلطان آتلانتیک سیتی",
        unlockHintEn = "Earn a Monopoly trophy",
        unlockHintFa = "کسب افتخار مونوپولی",
        accentColor = MonopolyPalette.BrassMid,
    ),
    GAVEL_MASTER(
        id = "gavel_master",
        labelEn = "Auction Gavel Master",
        labelFa = "استاد مزایده",
        unlockHintEn = "Unlock Monopoly Auctioneer or Railroad Baron",
        unlockHintFa = "افتخار مزایده یا راه‌آهن مونوپولی",
        accentColor = MonopolyPalette.ChanceAmber,
    ),
    SOVEREIGN_OF_CATAN(
        id = "sovereign_of_catan",
        labelEn = "Sovereign of Catan",
        labelFa = "فاتح جزیره کاتان",
        unlockHintEn = "Earn a Catan Classic trophy",
        unlockHintFa = "کسب افتخار کاتان",
        accentColor = CatanPalette.CompassGold,
    ),
    HARBOR_COMMODORE(
        id = "harbor_commodore",
        labelEn = "Harbor Commodore",
        labelFa = "دریادار بنادر",
        unlockHintEn = "Unlock Catan Harbor Merchant or Longest Road",
        unlockHintFa = "افتخار تاجر بندر یا طولانی‌ترین جاده",
        accentColor = CatanPalette.OceanShallow,
    ),
    PARLOR_CARD_SHARK(
        id = "parlor_card_shark",
        labelEn = "Parlor Card Shark",
        labelFa = "استاد ورق",
        unlockHintEn = "Earn any Card Game trophy",
        unlockHintFa = "کسب افتخار در بازی‌های کارتی",
        accentColor = LacquerRed,
    ),
    GUILD_GRANDMASTER(
        id = "guild_grandmaster",
        labelEn = "GuildHall Grandmaster",
        labelFa = "استاد بزرگ گیلدهال",
        unlockHintEn = "Unlock 10+ Trophies",
        unlockHintFa = "کسب ۱۰ افتخار",
        accentColor = CatanPalette.WaxSealCrimson,
    );

    fun label(isPersian: Boolean): String = if (isPersian) labelFa else labelEn
    fun unlockHint(isPersian: Boolean): String = if (isPersian) unlockHintFa else unlockHintEn

    companion object {
        fun fromId(id: String?): GuildProfileTitle =
            entries.firstOrNull { it.id == id } ?: GUILD_INITIATE
    }
}

object GuildProfileCosmetics {

    private val monopolyIds = setOf(
        AchievementId.MONOPOLY_FIRST_VICTORY,
        AchievementId.MONOPOLY_AUCTIONEER,
        AchievementId.MONOPOLY_HOTEL_MAGNATE,
        AchievementId.MONOPOLY_DEBT_FREE_VICTOR,
        AchievementId.MONOPOLY_RAILROAD_BARON,
    )

    private val catanIds = setOf(
        AchievementId.CATAN_FIRST_VICTORY,
        AchievementId.CATAN_LONGEST_ROAD,
        AchievementId.CATAN_LARGEST_ARMY,
        AchievementId.CATAN_METROPOLIS_BUILDER,
        AchievementId.CATAN_HARBOR_MERCHANT,
    )

    private val cardGameIds = setOf(
        AchievementId.SHELEM_FIRST_VICTORY,
        AchievementId.SHELEM_GRAND_SLAM,
        AchievementId.SHELEM_TRIPLE_THREAT,
        AchievementId.SHELEM_BARCODE_BARON,
        AchievementId.SHELEM_SHARK_DEFENDER,
        AchievementId.HOKM_FIRST_VICTORY,
        AchievementId.HOKM_KOT_MASTER,
        AchievementId.HOKM_HAKEM_KOTI_LEGEND,
        AchievementId.HOKM_BAAM_GRAND_SLAM,
        AchievementId.HOKM_NO_TRUMP_TACTICIAN,
        AchievementId.HEARTS_FIRST_VICTORY,
        AchievementId.HEARTS_CLEAN_SLATE,
        AchievementId.HEARTS_QUEEN_DODGER,
        AchievementId.HEARTS_SHOOT_THE_MOON,
        AchievementId.HEARTS_DIAMOND_OMNIBUS,
        AchievementId.HAFT_KHABIS_FIRST_VICTORY,
        AchievementId.HAFT_KHABIS_EVIL_SEVEN_CHAIN,
        AchievementId.HAFT_KHABIS_TAK_KART_HUNTER,
        AchievementId.HAFT_KHABIS_SURVIVOR,
        AchievementId.HAFT_KHABIS_ROYAL_FINISHER,
    )

    fun isFrameUnlocked(frame: GuildProfileFrame, achievements: LocalAchievementState): Boolean = when (frame) {
        GuildProfileFrame.CLASSIC_BRASS,
        GuildProfileFrame.PARLOR_MAHOGANY,
        -> true
        GuildProfileFrame.IMPERIAL_JADE -> achievements.unlockedCount >= 1
        GuildProfileFrame.CRIMSON_LACQUER -> achievements.unlockedCount >= 3
        GuildProfileFrame.ATLANTIC_TYCOON -> monopolyIds.any { achievements.isUnlocked(it) }
        GuildProfileFrame.CATAN_SOVEREIGN -> catanIds.any { achievements.isUnlocked(it) }
        GuildProfileFrame.GRAND_STRATEGIST -> achievements.unlockedCount >= 6
        GuildProfileFrame.GUILD_IMMORTAL -> achievements.unlockedCount >= 12
    }

    fun isTitleUnlocked(title: GuildProfileTitle, achievements: LocalAchievementState): Boolean = when (title) {
        GuildProfileTitle.GUILD_INITIATE,
        GuildProfileTitle.PARLOR_REGULAR,
        -> true
        GuildProfileTitle.CROWNED_VICTOR -> achievements.unlockedCount >= 1
        GuildProfileTitle.ATLANTIC_TYCOON -> monopolyIds.any { achievements.isUnlocked(it) }
        GuildProfileTitle.GAVEL_MASTER ->
            achievements.isUnlocked(AchievementId.MONOPOLY_AUCTIONEER) ||
                achievements.isUnlocked(AchievementId.MONOPOLY_RAILROAD_BARON)
        GuildProfileTitle.SOVEREIGN_OF_CATAN -> catanIds.any { achievements.isUnlocked(it) }
        GuildProfileTitle.HARBOR_COMMODORE ->
            achievements.isUnlocked(AchievementId.CATAN_HARBOR_MERCHANT) ||
                achievements.isUnlocked(AchievementId.CATAN_LONGEST_ROAD)
        GuildProfileTitle.PARLOR_CARD_SHARK -> cardGameIds.any { achievements.isUnlocked(it) }
        GuildProfileTitle.GUILD_GRANDMASTER -> achievements.unlockedCount >= 10
    }

    fun unlockedFrameCount(achievements: LocalAchievementState): Int =
        GuildProfileFrame.entries.count { isFrameUnlocked(it, achievements) }

    fun unlockedTitleCount(achievements: LocalAchievementState): Int =
        GuildProfileTitle.entries.count { isTitleUnlocked(it, achievements) }
}

/**
 * Ornate gilded title ribbon pill rendered under the player's name on Profile & Launcher screens.
 */
@Composable
fun GuildTitlePill(
    titleId: String?,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
) {
    val title = GuildProfileTitle.fromId(titleId)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = title.accentColor.copy(alpha = 0.20f),
        border = BorderStroke(1.dp, title.accentColor.copy(alpha = 0.78f)),
        modifier = modifier.testTag("guild_equipped_title_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = title.accentColor,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = title.label(isPersian),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = title.accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Interactive Trophy Frames & Titles customization showcase card mounted inside PlayerProfileScreen.
 */
@Composable
fun GuildCosmeticsStudioCard(
    avatarId: Int,
    selectedFrameId: String,
    selectedTitleId: String,
    achievements: LocalAchievementState,
    isPersian: Boolean,
    onSelectFrame: (String) -> Unit,
    onSelectTitle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val unlockedFrames = GuildProfileCosmetics.unlockedFrameCount(achievements)
    val unlockedTitles = GuildProfileCosmetics.unlockedTitleCount(achievements)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.4.dp, BurnishedGold.copy(alpha = 0.85f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_trophy_cosmetics_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = BurnishedGold,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = if (isPersian) "قاب‌ها و عناوین افتخاری" else "Trophy Frames & Titles",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isPersian) {
                                "با کسب افتخارات تالار گیلدهال آزاد می‌شوند (${achievements.unlockedCount} افتخار)"
                            } else {
                                "Unlocked by earning GuildHall trophies (${achievements.unlockedCount} earned)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Portrait Frames Carousel
            Text(
                text = if (isPersian) {
                    "قاب‌های پرتره ($unlockedFrames/${GuildProfileFrame.entries.size})"
                } else {
                    "Portrait Frames ($unlockedFrames/${GuildProfileFrame.entries.size})"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GuildProfileFrame.entries.forEach { frame ->
                    val unlocked = GuildProfileCosmetics.isFrameUnlocked(frame, achievements)
                    val equipped = frame.id == selectedFrameId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (equipped) {
                            frame.primaryColor.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        },
                        border = BorderStroke(
                            width = if (equipped) 2.dp else 1.dp,
                            color = when {
                                equipped -> BurnishedGoldBright
                                unlocked -> frame.primaryColor.copy(alpha = 0.55f)
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            },
                        ),
                        modifier = Modifier
                            .width(108.dp)
                            .heightIn(min = 122.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = unlocked) {
                                haptics.milestoneConfirm()
                                onSelectFrame(frame.id)
                            }
                            .testTag("profile_frame_option_${frame.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                PixelAvatarMedallion(
                                    avatarId = avatarId,
                                    ringColor = frame.primaryColor,
                                    size = 50.dp,
                                    isActive = equipped,
                                    frameId = frame.id,
                                )
                                if (!unlocked) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(MahoganyInk.copy(alpha = 0.85f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = BurnishedGoldBright,
                                            modifier = Modifier.size(12.dp),
                                        )
                                    }
                                } else if (equipped) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = ImperialJade,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(16.dp),
                                    )
                                }
                            }
                            Text(
                                text = frame.title(isPersian),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = if (unlocked) {
                                    if (equipped) {
                                        if (isPersian) "فعال" else "Equipped"
                                    } else {
                                        if (isPersian) "انتخاب" else "Tap to equip"
                                    }
                                } else {
                                    frame.unlockHint(isPersian)
                                },
                                fontSize = 9.sp,
                                lineHeight = 11.sp,
                                color = if (equipped) ImperialJade else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            // Equippable Guild Titles
            Text(
                text = if (isPersian) {
                    "عناوین تالار ($unlockedTitles/${GuildProfileTitle.entries.size})"
                } else {
                    "Guild Titles ($unlockedTitles/${GuildProfileTitle.entries.size})"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GuildProfileTitle.entries.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { title ->
                            val unlocked = GuildProfileCosmetics.isTitleUnlocked(title, achievements)
                            val equipped = title.id == selectedTitleId
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (equipped) {
                                    title.accentColor.copy(alpha = 0.20f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                border = BorderStroke(
                                    width = if (equipped) 1.6.dp else 1.dp,
                                    color = when {
                                        equipped -> title.accentColor
                                        unlocked -> title.accentColor.copy(alpha = 0.45f)
                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                                    },
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = unlocked) {
                                        haptics.cardTap()
                                        onSelectTitle(title.id)
                                    }
                                    .testTag("profile_title_option_${title.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = when {
                                            equipped -> Icons.Default.CheckCircle
                                            unlocked -> Icons.Default.AutoAwesome
                                            else -> Icons.Default.Lock
                                        },
                                        contentDescription = null,
                                        tint = if (unlocked) title.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = title.label(isPersian),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (unlocked) {
                                                if (equipped) {
                                                    if (isPersian) "عنوان فعال" else "Active Title"
                                                } else {
                                                    if (isPersian) "قابل انتخاب" else "Unlocked"
                                                }
                                            } else {
                                                title.unlockHint(isPersian)
                                            },
                                            fontSize = 9.sp,
                                            color = if (equipped) title.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Procedural antique portrait frame ring drawn over [PixelAvatarMedallion] when a trophy frame is equipped.
 */
@Composable
internal fun GuildAvatarFrameRingCanvas(
    frame: GuildProfileFrame,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val strokeW = (size.minDimension * 0.085f).coerceIn(2.dp.toPx(), 5.dp.toPx())

        // Outer metallic gradient bezel
        drawCircle(
            brush = Brush.sweepGradient(
                listOf(
                    frame.primaryColor,
                    frame.secondaryColor,
                    frame.primaryColor,
                    frame.secondaryColor,
                    frame.primaryColor,
                ),
            ),
            radius = radius - strokeW * 0.5f,
            center = center,
            style = Stroke(width = strokeW),
        )

        // Inner hairline accent
        drawCircle(
            color = frame.secondaryColor.copy(alpha = 0.72f),
            radius = radius - strokeW * 1.15f,
            center = center,
            style = Stroke(width = 0.9.dp.toPx()),
        )

        // Embossed jewel / compass pips around rim for unlocked trophy frames
        val pips = frame.ornamentCount
        if (pips > 0) {
            val pipR = (strokeW * 0.55f).coerceAtLeast(1.6.dp.toPx())
            val orbitR = radius - strokeW * 0.45f
            for (i in 0 until pips) {
                val angle = -PI / 2.0 + i * (2.0 * PI / pips)
                val px = center.x + (cos(angle) * orbitR).toFloat()
                val py = center.y + (sin(angle) * orbitR).toFloat()
                drawCircle(
                    color = if (i % 2 == 0) frame.secondaryColor else IvoryCardSurface,
                    radius = if (i == 0 && pips >= 8) pipR * 1.35f else pipR,
                    center = Offset(px, py),
                )
            }
        }
    }
}
