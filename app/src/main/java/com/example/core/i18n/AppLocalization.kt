package com.example.core.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.core.registry.GameCatalog
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GamePhase

enum class AppLanguage(val storageKey: String) {
    SYSTEM("SYSTEM"),
    ENGLISH("EN"),
    PERSIAN("FA");

    companion object {
        fun fromKey(raw: String?): AppLanguage =
            entries.firstOrNull { it.storageKey == raw } ?: SYSTEM
    }
}

/**
 * Bilingual string contract implemented by [EnglishStrings] and [PersianStrings].
 * Defined as an interface (instead of a single large data-class constructor) so it
 * never hits the DEX/ART 255-argument-register method signature limit as strings grow.
 */
@Immutable
interface AppStrings {
    val isPersian: Boolean
    val appTitle: String
    val heroRibbon: String
    val heroSubtitle: String
    val yourTraderName: String
    val rulesButton: String
    val chooseYourTable: String
    val modeNearbyBadge: String
    val modeNearbyTitle: String
    val modeNearbySubtitle: String
    val modePassBadge: String
    val modePassTitle: String
    val modePassSubtitle: String
    val modeOnlineBadge: String
    val modeOnlineTitle: String
    val modeOnlineSubtitle: String
    val editTraderNameTitle: String
    val displayNameLabel: String
    val saveLabel: String
    val cancelLabel: String
    val backLabel: String
    val languageLabel: String
    val languageSystem: String
    val languageEnglish: String
    val languagePersian: String
    val soundOnLabel: String
    val soundOffLabel: String

    // Lobbies
    val passLobbyHint: String
    val familyPrefix: String
    val addPlayerLabel: String
    val dealYear1Label: String
    val playersUnit: String
    val devicesUnit: String
    val nearbyZeroInternetTitle: String
    val nearbyZeroInternetBody: String
    val nearbyPermsDenied: String
    val hostTableButton: String
    val scanTablesButton: String
    val nearbyTablesFound: String
    val listeningNearbyHint: String
    val tapToTakeSeat: String
    val joinCaps: String
    val seatedFamilies: String
    val waitingMorePlayers: String
    val hostBadge: String
    val clanSuffix: String
    val readyCaps: String

    // Online
    val signInOnlineTitle: String
    val signInOnlineBody: String
    val signInWithGoogle: String
    val signedInAs: String
    val roomInviteCode: String
    val shareCodeHint: String
    val waitingHostStart: String
    val closeLobby: String
    val leaveLobby: String
    val createPrivateRoom: String
    val sixCharRoomCode: String
    val joinButton: String
    val tabMyRooms: String
    val tabCareerLedger: String
    val noActiveRooms: String
    val noHistoryYet: String
    val openCaps: String
    val winnerLabel: String
    val completedShopsUnit: String

    // Board & Zoom
    val fullMapButton: String
    val tapBlockToZoomHint: String
    val blockPrefix: String
    val unclaimedPlot: String
    val ownedVacantBy: String
    val perYearSuffix: String
    val columbusPark: String
    val chathamSquare: String
    val streetCanal: String
    val streetBowery: String
    val streetMott: String
    val streetElizabeth: String
    val streetBayard: String
    val streetPell: String
    val streetDoyers: String
    val streetMulberry: String
    val yearTrackTitle: String

    // Match HUD & Console
    val tabHand: String
    val tabTradeDesk: String
    val tabLedger: String
    val actingLabel: String
    val plotsClaimedTitle: String
    val plotsClaimedWaiting: String
    val selectDealtCardsPrompt: String
    val tapGlowingLotsHint: String
    val claimPlotsButton: String
    val shopsDrawnTitle: String
    val shopsDrawnWaiting: String
    val yearShopDrawTitle: String
    val drawShopsHint: String
    val drawShopsButton: String
    val buildOnVacantTitle: String
    val tapGreenVacantHint: String
    val tapShopThenPlotHint: String
    val waitingBuildResume: String
    val finishBuildingCollect: String
    val yourShopTilesHeader: String
    val noUnplacedShops: String
    val familiesOnMottHeader: String
    val plotsUnit: String
    val noLedgerEntries: String
    val leaveTableTitle: String
    val leaveTableBody: String
    val leaveButton: String
    val stayButton: String
    val activeTurnBadge: String
    val yourSeatBadge: String
    val projectedIncomeLabel: String
    val shopTilesUnit: String
    val tapToActHint: String

    // Trade Desk
    val tradeClosedNotice: String
    val tradingRoundHeader: String
    val readyCountSuffix: String
    val waitingOthersTrade: String
    val negotiateOrReady: String
    val reopenTradeButton: String
    val doneTradingButton: String
    val incomingOffersHeader: String
    val outgoingOffersHeader: String
    val draftCounterOffer: String
    val proposeNewDeal: String
    val tradingPartnerLabel: String
    val youGiveHeader: String
    val youReceiveHeader: String
    val cashLabel: String
    val availableLabel: String
    val yourPlotsLabel: String
    val yourShopTilesLabel: String
    val partnerPlotsSuffix: String
    val partnerShopsSuffix: String
    val sendCounterTo: String
    val sendOfferTo: String
    val offersYouSuffix: String
    val offerSentToPrefix: String
    val givesLabel: String
    val requestsLabel: String
    val acceptButton: String
    val counterButton: String
    val withdrawOfferButton: String
    val nothingLabel: String
    val openTradeDeskModal: String
    val tradeDeskModalTitle: String
    val dragDropHint: String
    val dropHereToGive: String
    val dropHereToReceive: String
    val yourAssetsTab: String
    val partnerAssetsTab: String
    val cashBillsLabel: String
    val clearLabel: String
    val sealAndSendOffer: String
    val sealAndSendCounter: String
    val closeLabel: String

    // Privacy Curtain, Income & Podium
    val handDeviceTo: String
    val keepHiddenHint: String
    val revealHandButton: String
    val yearIncomeLedgerTitle: String
    val allBusinessesPaidOut: String
    val noOperatingBusinesses: String
    val completeStar: String
    val newFortuneLabel: String
    val viewFinalStandings: String
    val advanceToYear: String
    val year6Complete: String
    val rulesChinatownSuffix: String
    val winningFortuneLabel: String
    val dealsUnit: String
    val playAnother6Years: String
    val returnToHomeHub: String

    // Rules Reference
    val playerAidTitle: String
    val playerAidIntro: String
    val sixAnnualPhasesHeader: String
    val annualPayoutsHeader: String
    val sizeColHeader: String
    val incompleteColHeader: String
    val completeColHeader: String
    val twelveBusinessTypesHeader: String
    val phaseRules: List<Pair<String, String>>

    // Interactive Onboarding Tutorial
    val tutorialButtonLabel: String
    val tutorialCardBadge: String
    val tutorialCardTitle: String
    val tutorialCardSubtitle: String
    val riskTutorialCardBadge: String
    val riskTutorialCardTitle: String
    val riskTutorialCardSubtitle: String
    val tutorialTopTitle: String
    val tutorialSkipButton: String
    val tutorialNextButton: String
    val tutorialBackButton: String
    val tutorialStartPlayingButton: String
    val tutorialStepCounter: String
    val tutStep1Title: String
    val tutStep1Body: String
    val tutStep1Task: String
    val tutStep1Done: String
    val tutYearQuotaFormat: String
    val tutYearFinaleNote: String
    val tutAdvanceYearBtn: String
    val tutStep2Title: String
    val tutStep2Body: String
    val tutStep2TaskSelect: String
    val tutStep2TaskPlace: String
    val tutStep2WrongTileHint: String
    val tutStep2Done: String
    val tutAnnualPayoutLabel: String
    val tutVacantPlotHint: String
    val tutStep3Title: String
    val tutStep3Body: String
    val tutStep3TaskCash: String
    val tutStep3TaskPlot: String
    val tutStep3TaskSeal: String
    val tutStep3Done: String
    val tutPartnerVaultTitle: String
    val tutDealAcceptedStamp: String
    val tutStep4Title: String
    val tutStep4Body: String
    val tutSummaryRule1: String
    val tutSummaryRule2: String
    val tutSummaryRule3: String

    // Profile Avatar Studio, Full-Screen Console & Smart Bot
    val profileStudioTitle: String
    val choosePixelAvatarHint: String
    val pixelAvatarGalleryHeader: String
    val fullScreenConsoleLabel: String
    val defaultSplitConsoleLabel: String
    val botBadgeLabel: String
    val replaceWithBotButton: String
    val botTakeoverNotice: String
    val botSeatLabel: String
    val humanSeatLabel: String
    val tapAvatarToCustomize: String
    val fullScreenTradeBanner: String
    val noPlotsOwnedLabel: String
    val noShopsInHandLabel: String
    val stepCueWaitOthers: String
    val stepCueBotThinking: String

    // Local Achievement Tracker & End-of-Game Badges
    val achievementsButtonLabel: String
    val achievementsTrophyTitle: String
    val achievementsProgressSubtitle: String
    val achievementNewBadgeRibbon: String
    val achievementMilestoneRibbon: String
    val achievementEarnedByPrefix: String
    val achievementCollectButton: String
    val achievementNextBadgeButton: String
    val achievementLockedLabel: String
    val achievementUnlockedLabel: String
    val matchMilestonesHeader: String
    val viewAwardCeremonyButton: String
    val statsMatchesLabel: String
    val statsWinsLabel: String
    val statsMonopoliesLabel: String
    val statsDealsLabel: String
    val statsBadgesLabel: String
    val statsCompletionLabel: String

    // End-of-Game Celebratory Victory Overlay
    val victoryChampionRibbon: String
    val victoryFinalScoreLabel: String
    val victoryLeadFormat: String
    val victoryTieBreakerLabel: String
    val victoryWinnerStatsHeader: String
    val victoryStatMonopolies: String
    val victoryStatPlots: String
    val victoryStatDeals: String
    val victoryStatYear6Income: String
    val victoryCrownJewelLabel: String
    val victoryTradeSpentFormat: String
    val victoryStandingsHeader: String
    val victoryTableHighlights: String
    val victoryInspectBoardButton: String
    val victoryShowOverlayButton: String
    val victoryCelebrateAgainButton: String
    val victoryBlocksFormat: String

    // GuildHall Bundle Hub, Categories, Game Launcher & Global Online Lounge
    val guildHallTitle: String
    val guildHallRibbon: String
    val guildHallHeroSubtitle: String
    val globalProfileLabel: String
    val globalTrophyHallButton: String
    val globalOnlineLoungeButton: String
    val globalTrophyHallTitle: String
    val allGamesFilterLabel: String
    val gameCountSingularFormat: String
    val gameCountPluralFormat: String
    val playersRangeFormat: String
    val durationMinutesFormat: String
    val openGameButton: String
    val choosePlayModeHeader: String
    val modeChipNearby: String
    val modeChipPass: String
    val modeChipOnline: String
    val selectGameForRoomLabel: String
    val onlineLoungeTitle: String
    val onlineLoungeSubtitle: String
    val returnToGuildHall: String
    val gameTagLabel: String

    // Daily Missions & Guild Coins
    val dailyMissionsTitle: String
    val dailyMissionsSubtitle: String
    val guildCoinsLabel: String
    val coinsUnit: String
    val resetsInFormat: String
    val shuffleMissionsButton: String
    val shuffleUsedLabel: String
    val claimCoinsFormat: String
    val missionClaimedLabel: String
    val playToCompleteLabel: String
    val dailyChestTitle: String
    val dailyChestClaimedLabel: String
    val dailyChestProgressFormat: String
    val dailyStreakFormat: String
    val difficultyEasy: String
    val difficultyMedium: String
    val difficultyEpic: String
    val missionCompleteBannerFormat: String
    val coinsEarnedBannerFormat: String
    val allGuildHallGamesLabel: String
    val missionsCloudSyncedLabel: String
    val missionsLocalOnlyLabel: String
    val rewardHistoryButton: String
    val rewardHistoryTitle: String
    val rewardHistorySubtitle: String
    val rewardHistoryEmpty: String
    val rewardSignInHint: String
    val navTabMissions: String
    val missionsTodaySectionTitle: String
    val missionsSyncBannerTitle: String
    val missionsSyncBannerBody: String
    val missionsRefreshingLabel: String
    val missionsRefreshButton: String
    val missionsCompletedCountFormat: String
    val missionsReadyBadgeFormat: String
    val quickDockTrophies: String
    val quickDockOnline: String
    val quickDockHistory: String
    val soundShortOnLabel: String
    val soundShortOffLabel: String
    val missionCompletedRibbon: String
    val dailyChestUnlockedRibbon: String
    val rewardAddedToProfileLabel: String
    val collectToProfileButtonFormat: String
    val claimLaterButton: String
    val celebrationAwesomeButton: String
    val profilePurseLabel: String
    val dailyStreakTitle: String
    val streakBadgeShortFormat: String
    val streakSecuredTodayLabel: String
    val streakKeepAliveTodayLabel: String
    val streakStartTodayLabel: String
    val streakSecuredBody: String
    val streakAtRiskBodyFormat: String
    val streakStartBody: String
    val streakWeekTrackLabel: String
    val streakOpenMissionsButton: String

    // Main Hub Navigation & Friends Tab
    val navTabHub: String
    val navTabFriends: String
    val friendsHubTitle: String
    val friendsHubSubtitle: String
    val signInFriendsTitle: String
    val signInFriendsBody: String
    val yourGuildCodeLabel: String
    val copyCodeButton: String
    val codeCopiedNotice: String
    val addFriendHeader: String
    val friendCodePlaceholder: String
    val addFriendButton: String
    val incomingInvitesHeader: String
    val invitedYouToRoomFormat: String
    val joinRoomButton: String
    val declineButton: String
    val friendRequestsHeader: String
    val sentRequestsHeader: String
    val acceptFriendButton: String
    val pendingBadgeLabel: String
    val cancelRequestButton: String
    val friendsListHeader: String
    val statusOnlineLabel: String
    val statusOfflineLabel: String
    val inviteToRoomButton: String
    val inviteDialogTitleFormat: String
    val inviteDialogBody: String
    val inviteCreateAndSendButton: String
    val inviteSentToActiveRoomFormat: String
    val inviteToActiveRoomButton: String
    val inviteFriendsFromLobbyHeader: String
    val advanceCreateRoomTitle: String
    val advanceCreateRoomSubtitle: String
    val advanceStepGameTypeHeader: String
    val advanceStepInviteFriendsHeader: String
    val advanceSelectGameFirstHint: String
    val advanceCreateRoomOnlyButton: String
    val advanceCreateRoomAndInviteCountFormat: String
    val createRoomAndInviteFriendsButton: String
    val invitedBadgeLabel: String
    val inRoomBadgeLabel: String
    val enteringMatchTitleFormat: String
    val enteringMatchSubtitleFormat: String
    val enterMatchNowButton: String
    val noFriendsYetTitle: String
    val noFriendsYetBody: String
    val removeFriendLabel: String
    val onlineCountFormat: String

    // Real-Time Room Chat
    val roomChatTitle: String
    val roomChatSubtitleFormat: String
    val roomChatPlaceholder: String
    val roomChatSendLabel: String
    val roomChatEmptyTitle: String
    val roomChatEmptyBody: String
    val roomChatButtonLabel: String
    val roomChatQuickReady: String
    val roomChatQuickDeal: String
    val roomChatQuickStart: String
    val roomChatQuickGoodGame: String
    val activeRoomBannerFormat: String
    val openRoomAndChatButton: String

    // Theme Mode (Auto / Light / Dark) & Offline Local History (Room)
    val themeAutoLabel: String
    val themeLightLabel: String
    val themeDarkLabel: String
    val themeModeLabel: String
    val themeToggleContentDescription: String
    val recentMatchesButtonLabel: String
    val recentMatchesTitle: String
    val recentMatchesSubtitle: String
    val offlineSavedBadge: String
    val cachedCloudBadge: String
    val localTableBadge: String
    val noRecentMatchesTitle: String
    val noRecentMatchesBody: String
    val clearHistoryButton: String
    val careerBestCashLabel: String
    val matchHistoryCountFormat: String
    val viewAllMatchesButton: String
    val modeLabelPassAndPlay: String
    val modeLabelNearbyLocal: String
    val modeLabelOnline: String
    val nearbyLostConnectionTitle: String
    val nearbyReconnectingLabel: String
    val nearbyReconnectBtn: String
    val signOutLabel: String
    val guildPlayerFallback: String
    val googleVerifiedLabel: String
    val newBadgeLabel: String
    val utcBadgeLabel: String
    val ptsUnit: String
    val rankOfFormat: String
    val pickRankFormat: String
    val tiedRankFormat: String
    val botContentDesc: String
    val removePlayerContentDesc: String
    val expandToolsDrawerLabel: String
    val showToolsLabel: String
    val focusMapLabel: String
    val clansSummaryLabel: String
    val tapTileToBuildHint: String
    val tapToLocateOnMapHint: String
    val resetAllLabel: String
    val addFriendShortLabel: String
    val addFriendContentDesc: String
    val pendingShortLabel: String
    val viewProfileContentDesc: String
    val bluetoothSettingsLabel: String
    val wifiSettingsLabel: String
    val openAppPermissionsLabel: String
    val nearbyMatchInProgressReconnect: String
    val nearbyReconnectCapsLabel: String
    val smartBotControlLabel: String
    val restartMatchLabel: String
    val undoCountFormat: String
    val leaveTableLocalResumableBody: String
    val botPilotingFamilyBody: String
    val reclaimSeatLabel: String
    val tapRejoinSeatHint: String
    val searchingHostHint: String
    val matchMetricTerritoriesSuffix: String
    val matchMetricVpSuffix: String

    fun matchHistorySubtext(gameId: String, completedBusinesses: Int): String = when (gameId) {
        GameCatalog.RISK_ID -> "${digits(completedBusinesses)} $matchMetricTerritoriesSuffix"
        GameCatalog.MARS_ID -> "TR ${digits(completedBusinesses)}"
        GameCatalog.DEAD_OF_WINTER_ID -> if (isPersian) {
            "${digits(completedBusinesses)} زامبی"
        } else {
            "${digits(completedBusinesses)} zombies"
        }
        GameCatalog.SHELEM_ID -> if (isPersian) "میز شلم" else "Shelem Table"
        GameCatalog.HOKM_ID -> if (isPersian) "میز حکم" else "Hokm Table"
        GameCatalog.HEARTS_ID -> if (isPersian) "میز هارتس" else "Hearts Table"
        GameCatalog.HAFT_KHABIS_ID -> if (isPersian) "میز هفت خبیث" else "Haft Khabis"
        GameCatalog.MONOPOLY_ID -> if (isPersian) "تخته آتلانتیک سیتی" else "Atlantic City Board"
        GameCatalog.CATAN_ID -> if (isPersian) "جزیره کاتان · ${digits(completedBusinesses)} شهر" else "Catan Island · ${digits(completedBusinesses)} cities"
        GameCatalog.WINGSPAN_ID -> if (isPersian) "سفر وینگ‌اسپن · ${digits(completedBusinesses)} پرنده" else "Wingspan Expedition · ${digits(completedBusinesses)} birds"
        GameCatalog.POWERGRID_ID -> if (isPersian) "شبکه برق · ${digits(completedBusinesses)} شهر" else "Power Grid · ${digits(completedBusinesses)} cities"
        else -> "${digits(completedBusinesses)} $completedShopsUnit"
    }

    fun matchHistoryScoreHeadline(gameId: String, completedBusinesses: Int, finalCash: Int): String = when (gameId) {
        GameCatalog.RISK_ID -> "${digits(completedBusinesses)} $matchMetricTerritoriesSuffix"
        GameCatalog.MARS_ID -> "${digits(finalCash / 1000)} $matchMetricVpSuffix"
        GameCatalog.DEAD_OF_WINTER_ID,
        GameCatalog.SHELEM_ID,
        GameCatalog.HOKM_ID,
        GameCatalog.HEARTS_ID,
        GameCatalog.HAFT_KHABIS_ID -> if (isPersian) {
            "${digits(finalCash)} امتیاز"
        } else {
            "${digits(finalCash)} pts"
        }
        GameCatalog.CATAN_ID -> "${digits(finalCash)} $matchMetricVpSuffix"
        GameCatalog.WINGSPAN_ID -> "${digits(finalCash)} $matchMetricVpSuffix"
        GameCatalog.POWERGRID_ID -> if (isPersian) "${digits(finalCash)} شهر برق‌دار" else "${digits(finalCash)} powered"
        GameCatalog.MONOPOLY_ID -> formatUsd(finalCash)
        else -> formatUsd(finalCash)
    }

    fun digits(raw: Any): String {
        val str = raw.toString()
        if (!isPersian) return str
        val sb = StringBuilder(str.length)
        for (ch in str) {
            sb.append(
                when (ch) {
                    '0' -> '۰'
                    '1' -> '۱'
                    '2' -> '۲'
                    '3' -> '۳'
                    '4' -> '۴'
                    '5' -> '۵'
                    '6' -> '۶'
                    '7' -> '۷'
                    '8' -> '۸'
                    '9' -> '۹'
                    ',' -> '٬'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    fun formatUsd(amount: Int): String {
        val absStr = kotlin.math.abs(amount).toString()
            .reversed()
            .chunked(3)
            .joinToString(",")
            .reversed()
        return if (isPersian) {
            val sign = if (amount < 0) "−" else ""
            "$sign${digits(absStr)} دلار"
        } else {
            val sign = if (amount < 0) "-" else ""
            "$sign$$absStr"
        }
    }

    fun formatShortUsd(amount: Int): String {
        val k = amount / 1000
        return if (isPersian) "${digits(k)}هزار" else "$${k}k"
    }

    fun plotNumber(lotId: Int): String = if (isPersian) "قطعه ${digits(lotId)}" else "Plot #$lotId"

    fun yearBadge(year: Int): String = if (isPersian) "سال ${digits(year)} از ۶" else "YR $year/6"

    fun calendarYear(year: Int): String = digits(1964 + year)

    fun clanName(colorIndex: Int): String {
        val idx = colorIndex.coerceIn(0, 4)
        return if (isPersian) {
            listOf("سرخ لاکی", "یشم سلطنتی", "لاجوردی", "طلای کهن", "ارغوانی")[idx]
        } else {
            listOf("Crimson", "Jade", "Cobalt", "Gold", "Plum")[idx]
        }
    }

    fun phaseTitle(phase: GamePhase): String = if (!isPersian) phase.displayTitle else when (phase) {
        GamePhase.DEAL_LOTS -> "انتخاب زمین‌های سال"
        GamePhase.DRAW_SHOPS -> "برداشتن کاشی مغازه"
        GamePhase.TRADE -> "میز مذاکره و معامله"
        GamePhase.BUILD -> "ساخت و چیدمان مغازه"
        GamePhase.INCOME -> "دفتر درآمد پایان سال"
        GamePhase.GAME_OVER -> "رده‌بندی نهایی"
    }

    fun tutorialCardCopyFor(gameId: String): Triple<String, String, String> = when (gameId) {
        com.example.core.registry.GameCatalog.RISK_ID -> Triple(
            riskTutorialCardBadge,
            riskTutorialCardTitle,
            riskTutorialCardSubtitle,
        )
        com.example.core.registry.GameCatalog.MARS_ID -> if (isPersian) {
            Triple(
                "آکادمی زمینی‌سازی · ۵ گام",
                "آموزش تعاملی زمینی‌سازی مریخ",
                "شاخص‌های جهانی، تولید ۶گانه، ۲۰۸ کارت پروژه، نقشه ۶۱خانه‌ای تارسیس و حالت تک‌نفره ۱۴ نسلی.",
            )
        } else {
            Triple(
                "THARSIS ACADEMY · 5 STEPS",
                "Interactive Terraforming Mars Guide",
                "Learn global tracks, 6-resource production, 208 project cards, Tharsis hexes, and 14-Gen Solo.",
            )
        }
        com.example.core.registry.GameCatalog.DEAD_OF_WINTER_ID -> if (isPersian) {
            Triple(
                "آکادمی بقا · ۵ گام",
                "آموزش تعاملی مردگان زمستان",
                "کلنی، تاس‌های اقدام، تاس مواجهه ۱۲وجهی، جست‌وجو، بحران، چهارراه و خیانتکار پنهان را بیاموزید.",
            )
        } else {
            Triple(
                "SURVIVAL ACADEMY · 5 STEPS",
                "Interactive Dead of Winter Guide",
                "Learn the Colony, Action Dice, 12-sided Exposure Die, searching, crises, Crossroads, and the hidden betrayer.",
            )
        }
        com.example.core.registry.GameCatalog.SHELEM_ID -> if (isPersian) {
            Triple(
                "آکادمی شلم · ۳ تا ۵ نفر",
                "آموزش تعاملی بازی شلم",
                "حراج، انتخاب شریک ۵نفره، دفن زمین، جوکرها، بارکد ۲۵ امتیازی، منفی دوبرابر و قرارداد شلم را بیاموزید.",
            )
        } else {
            Triple(
                "SHELEM ACADEMY · 3–5P",
                "Interactive Shelem Parlor Guide",
                "Master bidding, 5-player partner calls, widow burial, Jokers, the 25-point Barcode, double-negative, and Slam.",
            )
        }
        com.example.core.registry.GameCatalog.HOKM_ID -> if (isPersian) {
            Triple(
                "آکادمی حُکم · ۴ نفره",
                "آموزش تعاملی حُکم",
                "قرعه تک حاکم، پخش ۵+۸، کُت (+۲)، حاکم کُتی (+۳)، انتخاب ریسکی بام ۱۳–۰ و سرس و نرس را بیاموزید.",
            )
        } else {
            Triple(
                "HOKM ACADEMY · 4P",
                "Interactive Persian Hokm Guide",
                "Master the Ace draw, 5+8 deal, Kot (+2), Hakem Koti (+3), the 7–0 Baam push (13–0), and optional Saras & Naras.",
            )
        }
        com.example.core.registry.GameCatalog.HEARTS_ID -> if (isPersian) {
            Triple(
                "آکادمی هارتس · ۲ تا ۵ نفر",
                "آموزش تعاملی دل (هارتس)",
                "پخش ۲ تا ۵ نفره (از جمله بانک ۲۶ کارتی دونفره)، شکستن دل، بی‌بی پیک (۱۳+)، سرباز خشت (۱۰−) و تسخیر ماه را بیاموزید.",
            )
        } else {
            Triple(
                "HEARTS ACADEMY · 2–5P",
                "Interactive Hearts Guide",
                "Master 2–5P rules (including 2P 26-card stock), breaking Hearts, dodging Q♠ (+13), J♦ (-10), and Shooting the Moon.",
            )
        }
        com.example.core.registry.GameCatalog.HAFT_KHABIS_ID -> if (isPersian) {
            Triple(
                "آکادمی هفت خبیث · ۲ تا ۵ نفر",
                "آموزش تعاملی هفت خبیث",
                "قدرت کارت‌های ۷ (+۲ پیاپی)، ۲ (انتخاب هدف)، ۸ (بازی اضافه)، ۱۰ (برعکس)، آس (نوبت‌سوز)، سرباز و تک‌کارت را بیاموزید.",
            )
        } else {
            Triple(
                "HAFT KHABIS ACADEMY · 2–5P",
                "Interactive Haft Khabis Guide",
                "Master Evil 7 (+2 stack), 2 (Pick Target), 8 (Bonus Play), 10 (Reverse), Ace (Skip), Wild Jack, and Tak-Kart calls.",
            )
        }
        com.example.core.registry.GameCatalog.WINGSPAN_ID -> if (isPersian) {
            Triple(
                "راهنمای میدانی · ۴ دور",
                "آموزش بازی وینگ‌اسپن",
                "سه زیستگاه جنگل، چمنزار و تالاب، ۷۲ پرنده واقعی، اهداف دور و بسته‌های اروپا، اقیانوسیه، آسیا و آمریکا را بیاموزید.",
            )
        } else {
            Triple(
                "FIELD GUIDE · 4 ROUNDS",
                "How to Play Wingspan",
                "Learn the forest, grassland, and wetland actions, 72 real birds, round goals, and the European, Oceania, Asia & Americas expansions.",
            )
        }
        com.example.core.registry.GameCatalog.POWERGRID_ID -> if (isPersian) {
            Triple(
                "آکادمی شبکه · ۲۰ نقشه · ۱۰ ماژول",
                "آموزش شبکه برق",
                "مزایده نیروگاه، بازار سوخت، ساخت شبکه، بوروکراسی، مراحل ۱ تا ۳، ۱۷ شهر پایان بازی و همه نقشه‌ها و بسته‌های رسمی را بیاموزید.",
            )
        } else {
            Triple(
                "GRID ACADEMY · 20 MAPS · 10 MODULES",
                "How to Play Power Grid",
                "Learn plant auctions, fuel markets, network building, bureaucracy, Steps 1–3, the 17-city end trigger, and every official map and module.",
            )
        }
        com.example.core.registry.GameCatalog.MONOPOLY_ID -> if (isPersian) {
            Triple(
                "آکادمی مونوپولی · ۲ تا ۶ نفر",
                "آموزش مونوپولی کلاسیک آتلانتیک سیتی",
                "مزایده زنده املاک، ساخت خانه و هتل یکنواخت، معامله مستقیم روی نقشه، رهن و قوانین زندان را بیاموزید.",
            )
        } else {
            Triple(
                "MONOPOLY ACADEMY · 2–6P",
                "Interactive Monopoly Classic Guide",
                "Master live property auctions, even house & hotel building, tap-on-board trading, mortgages, and Jail rules.",
            )
        }
        com.example.core.registry.GameCatalog.CATAN_ID -> if (isPersian) {
            Triple(
                "آکادمی کاتان · ۳ تا ۴ نفر",
                "آموزش کاتان کلاسیک جزیره ۱۹خانه‌ای",
                "چیدمان مارپیچی آبادی‌ها، برداشت منابع، بنادر ۲:۱ و ۳:۱، کارت‌های توسعه، راهزن، بلندترین جاده و بزرگ‌ترین ارتش را بیاموزید.",
            )
        } else {
            Triple(
                "CATAN ACADEMY · 3–4P",
                "Interactive Catan Classic Guide",
                "Master snake setup, resource harvests, 2:1 & 3:1 harbors, Development Cards, the Robber, Longest Road & Largest Army.",
            )
        }
        else -> Triple(tutorialCardBadge, tutorialCardTitle, tutorialCardSubtitle)
    }

    fun phaseHint(phase: GamePhase): String = if (!isPersian) phase.shortHint else when (phase) {
        GamePhase.DEAL_LOTS -> "سندهای زمین دلخواه را برای تصاحب انتخاب کنید"
        GamePhase.DRAW_SHOPS -> "کاشی‌های کسب‌وکار را از کیسه پارچه‌ای بردارید"
        GamePhase.TRADE -> "پول، زمین و کاشی مغازه را آزادانه معامله کنید"
        GamePhase.BUILD -> "کاشی مغازه را روی زمین‌های خالی خود بچینید"
        GamePhase.INCOME -> "درآمد سالانه زنجیره‌های کسب‌وکار را دریافت کنید"
        GamePhase.GAME_OVER -> "پایان سال ششم — ثروتمندترین خانواده برنده است"
    }

    fun businessName(type: BusinessType): String = if (!isPersian) type.displayName else when (type) {
        BusinessType.PHOTO_STUDIO -> "آتلیه عکاسی"
        BusinessType.TEA_HOUSE -> "چایخانه"
        BusinessType.JEWELLERY -> "جواهرفروشی"
        BusinessType.FLORIST -> "گلفروشی"
        BusinessType.TAKE_OUT -> "غذای بیرون‌بر"
        BusinessType.TROPICAL_FISH -> "ماهی زینتی"
        BusinessType.LAUNDRY -> "خشکشویی"
        BusinessType.SEAFOOD -> "غذای دریایی"
        BusinessType.DIM_SUM -> "دیم سام"
        BusinessType.ANTIQUES -> "عتیقه‌فروشی"
        BusinessType.FACTORY -> "کارخانه"
        BusinessType.RESTAURANT -> "رستوران"
    }

    fun businessShort(type: BusinessType): String = if (!isPersian) type.shortCode else when (type) {
        BusinessType.PHOTO_STUDIO -> "عکس"
        BusinessType.TEA_HOUSE -> "چای"
        BusinessType.JEWELLERY -> "جواهر"
        BusinessType.FLORIST -> "گل"
        BusinessType.TAKE_OUT -> "سریع"
        BusinessType.TROPICAL_FISH -> "ماهی"
        BusinessType.LAUNDRY -> "شستشو"
        BusinessType.SEAFOOD -> "دریایی"
        BusinessType.DIM_SUM -> "دیم‌سام"
        BusinessType.ANTIQUES -> "عتیقه"
        BusinessType.FACTORY -> "کارخانه"
        BusinessType.RESTAURANT -> "رستوران"
    }

    fun blockLetter(blockId: Int): String {
        val idx = (blockId - 1).coerceIn(0, 5)
        return if (isPersian) listOf("الف", "ب", "پ", "ت", "ث", "ج")[idx]
        else listOf("A", "B", "C", "D", "E", "F")[idx]
    }

    fun blockName(blockId: Int): String {
        val idx = (blockId - 1).coerceIn(0, 5)
        return if (isPersian) {
            listOf(
                "مالبری شمالی",
                "کانال و مات",
                "باوری شمالی",
                "ردیف بایار",
                "پِل و دویرز",
                "میدان چَتِم",
            )[idx]
        } else {
            listOf(
                "Mulberry North",
                "Canal & Mott",
                "Bowery North",
                "Bayard Row",
                "Pell & Doyers",
                "Chatham Square",
            )[idx]
        }
    }
}

object EnglishStrings : AppStrings {
    override val isPersian = false
    override val appTitle = "Chinatown 1965"
    override val heroRibbon = "MOTT STREET · 1965 · 3–5 PLAYERS"
    override val heroSubtitle = "Six years of deals, plots, and neighborhood empires."
    override val yourTraderName = "YOUR TRADER NAME"
    override val rulesButton = "Rules"
    override val chooseYourTable = "CHOOSE YOUR TABLE"
    override val modeNearbyBadge = "OFFLINE MULTI-DEVICE"
    override val modeNearbyTitle = "Local Wi-Fi & Bluetooth"
    override val modeNearbySubtitle = "Connect nearby phones around the table offline via Bluetooth & local Wi-Fi."
    override val modePassBadge = "INSTANT START"
    override val modePassTitle = "Pass-and-Play Table"
    override val modePassSubtitle = "Play on one shared device with private turn hand-off curtains."
    override val modeOnlineBadge = "CLOUD MULTIPLAYER"
    override val modeOnlineTitle = "Live Online Rooms"
    override val modeOnlineSubtitle = "Create or join a 6-letter cloud room with Google Sign-In & live sync."
    override val editTraderNameTitle = "Trader Name"
    override val displayNameLabel = "Display Name"
    override val saveLabel = "Save"
    override val cancelLabel = "Cancel"
    override val backLabel = "Back"
    override val languageLabel = "Language"
    override val languageSystem = "Auto"
    override val languageEnglish = "EN"
    override val languagePersian = "فارسی"
    override val soundOnLabel = "Sound On"
    override val soundOffLabel = "Sound Off"
    override val passLobbyHint = "Classic Chinatown is played by 3 to 5 families over 6 years. Tap any clan seal to change color."
    override val familyPrefix = "Family"
    override val addPlayerLabel = "Add Player"
    override val dealYear1Label = "Deal Year 1"
    override val playersUnit = "Players"
    override val devicesUnit = "Devices"
    override val nearbyZeroInternetTitle = "Zero-Internet Nearby Table"
    override val nearbyZeroInternetBody = "One player taps Host Table; 2–4 nearby friends tap Scan Tables. Powered automatically by Bluetooth & Wi-Fi Direct."
    override val nearbyPermsDenied = "Bluetooth & Nearby Wi-Fi permissions are required to discover players around you. Grant them and try again."
    override val hostTableButton = "Host Table"
    override val scanTablesButton = "Scan Tables"
    override val nearbyTablesFound = "NEARBY TABLES FOUND"
    override val listeningNearbyHint = "Listening on Bluetooth & Wi-Fi... Make sure the Host tapped Host Table nearby."
    override val tapToTakeSeat = "Tap to take a seat"
    override val joinCaps = "JOIN"
    override val seatedFamilies = "SEATED FAMILIES"
    override val waitingMorePlayers = "Waiting for more players"
    override val hostBadge = "Host"
    override val clanSuffix = "Clan"
    override val readyCaps = "READY"
    override val signInOnlineTitle = "Sign In for Live Online Play"
    override val signInOnlineBody = "Host private 6-letter rooms across cities, sync turns in real time, and archive your match history."
    override val signInWithGoogle = "Sign in with Google"
    override val signedInAs = "Signed in as"
    override val roomInviteCode = "ROOM INVITE CODE"
    override val shareCodeHint = "Share this 6-character code with friends to join your table."
    override val waitingHostStart = "Waiting for the room host to start the match..."
    override val closeLobby = "Close Lobby"
    override val leaveLobby = "Leave Lobby"
    override val createPrivateRoom = "Create Private Room"
    override val sixCharRoomCode = "6-Char Room Code"
    override val joinButton = "Join"
    override val tabMyRooms = "My Rooms"
    override val tabCareerLedger = "Career Ledger"
    override val noActiveRooms = "No active online tables yet. Create a room or enter a friend's 6-character code above."
    override val noHistoryYet = "Finish an online match to record your results in your career ledger."
    override val openCaps = "OPEN"
    override val winnerLabel = "Winner"
    override val completedShopsUnit = "completed shops"
    override val fullMapButton = "Full Map"
    override val tapBlockToZoomHint = "Tap any block to zoom in"
    override val blockPrefix = "Block"
    override val unclaimedPlot = "Unclaimed plot"
    override val ownedVacantBy = "Vacant · Owned by"
    override val perYearSuffix = "/yr"
    override val columbusPark = "COLUMBUS PARK"
    override val chathamSquare = "CHATHAM SQ"
    override val streetCanal = "CANAL ST"
    override val streetBowery = "BOWERY"
    override val streetMott = "MOTT ST"
    override val streetElizabeth = "ELIZABETH ST"
    override val streetBayard = "BAYARD ST"
    override val streetPell = "PELL ST"
    override val streetDoyers = "DOYERS ST"
    override val streetMulberry = "MULBERRY ST"
    override val yearTrackTitle = "YEARS"
    override val tabHand = "Hand"
    override val tabTradeDesk = "Trade Desk"
    override val tabLedger = "Ledger"
    override val actingLabel = "Acting:"
    override val plotsClaimedTitle = "Plots Claimed"
    override val plotsClaimedWaiting = "Waiting for the remaining families to pick their building plots."
    override val selectDealtCardsPrompt = "Keep %1\$s of %2\$s Building Deeds"
    override val tapGlowingLotsHint = "Tap a deed card to zoom to its block, or tap glowing plots directly on the board."
    override val claimPlotsButton = "Claim %1\$s/%2\$s Plots"
    override val shopsDrawnTitle = "Shop Tiles Drawn"
    override val shopsDrawnWaiting = "Waiting for the remaining families to draw from the linen bag."
    override val yearShopDrawTitle = "Year %1\$s Shop Draw"
    override val drawShopsHint = "Draw %1\$s business tiles from the linen bag (%2\$s left)."
    override val drawShopsButton = "Draw %1\$s Shop Tiles"
    override val buildOnVacantTitle = "Build on Vacant Plots (%1\$s open)"
    override val tapGreenVacantHint = "Zoom into a block and tap any glowing emerald plot you own to place %1\$s."
    override val tapShopThenPlotHint = "Select a shop tile below, then tap one of your vacant plots on the board."
    override val waitingBuildResume = "Waiting (%1\$s/%2\$s) · Tap to Resume"
    override val finishBuildingCollect = "Finish Building · Collect Year %1\$s Income"
    override val yourShopTilesHeader = "YOUR SHOP TILES"
    override val noUnplacedShops = "No unplaced shop tiles in hand."
    override val familiesOnMottHeader = "FAMILIES ON MOTT STREET"
    override val plotsUnit = "plots"
    override val noLedgerEntries = "No ledger entries yet."
    override val leaveTableTitle = "Leave Table?"
    override val leaveTableBody = "Return to GuildHall? Local session state will close."
    override val leaveButton = "Leave"
    override val stayButton = "Stay"
    override val activeTurnBadge = "ACTIVE"
    override val yourSeatBadge = "YOU"
    override val projectedIncomeLabel = "Est. Income"
    override val shopTilesUnit = "tiles"
    override val tapToActHint = "Tap a family to switch active seat"
    override val tradeClosedNotice = "The Trade Desk opens during Phase 3 (Trade Desk) each year."
    override val tradingRoundHeader = "Trading Round"
    override val readyCountSuffix = "Ready"
    override val waitingOthersTrade = "Waiting for other families to finish dealing."
    override val negotiateOrReady = "Negotiate deals below or tap Done Trading."
    override val reopenTradeButton = "Re-open"
    override val doneTradingButton = "Done Trading"
    override val incomingOffersHeader = "INCOMING OFFERS"
    override val outgoingOffersHeader = "YOUR PENDING OFFERS"
    override val draftCounterOffer = "Draft Counter-Offer"
    override val proposeNewDeal = "Propose New Deal"
    override val tradingPartnerLabel = "Trading Partner"
    override val youGiveHeader = "YOU GIVE"
    override val youReceiveHeader = "YOU RECEIVE"
    override val cashLabel = "Cash"
    override val availableLabel = "Available"
    override val yourPlotsLabel = "Your Plots"
    override val yourShopTilesLabel = "Your Shop Tiles"
    override val partnerPlotsSuffix = "'s Plots"
    override val partnerShopsSuffix = "'s Shop Tiles"
    override val sendCounterTo = "Send Counter-Offer to"
    override val sendOfferTo = "Send Offer to"
    override val offersYouSuffix = "offers you:"
    override val offerSentToPrefix = "Offer sent to"
    override val givesLabel = "Gives"
    override val requestsLabel = "Requests"
    override val acceptButton = "Accept"
    override val counterButton = "Counter"
    override val withdrawOfferButton = "Withdraw Offer"
    override val nothingLabel = "Nothing"
    override val openTradeDeskModal = "Open Parchment Trade Desk"
    override val tradeDeskModalTitle = "Mott Street Trade Desk"
    override val dragDropHint = "Drag banknotes, shop tiles, or deeds onto the ledger trays — or tap any piece."
    override val dropHereToGive = "Drop your cash, tiles, or deeds here"
    override val dropHereToReceive = "Drop partner's cash, tiles, or deeds here"
    override val yourAssetsTab = "Your Vault"
    override val partnerAssetsTab = "Partner's Vault"
    override val cashBillsLabel = "Banknotes"
    override val clearLabel = "Clear"
    override val sealAndSendOffer = "Seal & Send Offer"
    override val sealAndSendCounter = "Seal & Send Counter-Offer"
    override val closeLabel = "Close"
    override val handDeviceTo = "Hand Device to"
    override val keepHiddenHint = "Keep your private property deeds and shop tiles hidden from rival families."
    override val revealHandButton = "I am %1\$s — Reveal Hand"
    override val yearIncomeLedgerTitle = "Year %1\$s Income Ledger"
    override val allBusinessesPaidOut = "All operating Chinatown businesses have paid out."
    override val noOperatingBusinesses = "No operating businesses yet."
    override val completeStar = "COMPLETE ★"
    override val newFortuneLabel = "New Fortune"
    override val viewFinalStandings = "View Final Standings"
    override val advanceToYear = "Advance to Year %1\$s"
    override val year6Complete = "YEAR 6 COMPLETE"
    override val rulesChinatownSuffix = "Rules Chinatown!"
    override val winningFortuneLabel = "Winning Fortune"
    override val dealsUnit = "deals"
    override val playAnother6Years = "Play Another 6 Years"
    override val returnToHomeHub = "Return to Home Hub"
    override val playerAidTitle = "Chinatown 1965 · Player Aid"
    override val playerAidIntro = "Six years to build New York's greatest Chinatown empire. Start with $50,000, claim plots across 6 city blocks, trade freely, and connect matching shops inside the same block."
    override val sixAnnualPhasesHeader = "The 6 Annual Phases"
    override val annualPayoutsHeader = "Annual Business Payouts"
    override val sizeColHeader = "Size"
    override val incompleteColHeader = "Incomplete"
    override val completeColHeader = "Complete"
    override val twelveBusinessTypesHeader = "12 Business Types (90 Tiles)"
    override val phaseRules = listOf(
        "1. Deal Lots" to "Keep your required quota of dealt numbered plots; discard the rest.",
        "2. Draw Shops" to "Draw random business tiles from the 90-tile linen bag.",
        "3. Trade Desk" to "Propose, counter, and accept deals mixing cash, plots, and shop tiles.",
        "4. Build Shops" to "Place shop tiles on vacant plots you own to grow adjacent chains.",
        "5. Collect Income" to "Every connected business pays out each year — complete chains pay big bonuses!",
        "6. Advance Year" to "Repeat through Year 6. Highest total fortune wins.",
    )
    override val tutorialButtonLabel = "Tutorial"
    override val tutorialCardBadge = "INTERACTIVE GUIDE · 2 MIN"
    override val tutorialCardTitle = "Learn Chinatown Hands-On"
    override val tutorialCardSubtitle = "Practice reading the Year track, placing shop chains, and sealing trades."
    override val riskTutorialCardBadge = "FIELD TRAINING · 2 MIN"
    override val riskTutorialCardTitle = "Learn Risk Tactics Hands-On"
    override val riskTutorialCardSubtitle = "Practice deploying armies, launching dice assaults, trading cards, and fortifying fronts."
    override val tutorialTopTitle = "Mott Street Orientation"
    override val tutorialSkipButton = "Skip"
    override val tutorialNextButton = "Next Step"
    override val tutorialBackButton = "Previous"
    override val tutorialStartPlayingButton = "Enter Chinatown 1965"
    override val tutorialStepCounter = "Step %1\$s of %2\$s"
    override val tutStep1Title = "Read the 6-Year Lantern Track"
    override val tutStep1Body = "Every match spans 6 years (1965–1970). Each year cycles through 5 phases: Deal Lots, Draw Shops, Trade Desk, Build, and Collect Income."
    override val tutStep1Task = "Tap any lantern on the Year 1–6 track below to inspect its annual quota."
    override val tutStep1Done = "Year Track mastered! The glowing red lantern always marks the active year."
    override val tutYearQuotaFormat = "4-Player Quota: Keep %1\$s of %2\$s plots · Draw %3\$s shop tiles"
    override val tutYearFinaleNote = "Final Year! Collect your Year 6 income — the richest family wins Chinatown."
    override val tutAdvanceYearBtn = "Preview Next Year Lantern"
    override val tutStep2Title = "Place Shop Tiles & Build Chains"
    override val tutStep2Body = "Matching shops placed side-by-side inside the same block form a chain. Completing a business's full size unlocks a massive annual bonus!"
    override val tutStep2TaskSelect = "1. Tap the Tea House tile in your hand below."
    override val tutStep2TaskPlace = "2. Now tap glowing vacant Plot #14 next to your two Tea Houses."
    override val tutStep2WrongTileHint = "Try selecting the Tea House tile instead — matching adjacent Tea Houses completes the 3-plot chain for $50,000/yr!"
    override val tutStep2Done = "Chain Completed! Your 3-plot Tea House jumped from $20,000/yr to $50,000/yr!"
    override val tutAnnualPayoutLabel = "Block Annual Payout"
    override val tutVacantPlotHint = "Tap here!"
    override val tutStep3Title = "Seal a Deal at the Trade Desk"
    override val tutStep3Body = "During Phase 3, families trade cash, plots, and shop tiles freely. Raymond owns Plot #27 right beside your district and will sell it for $20,000."
    override val tutStep3TaskCash = "1. Tap the $20k banknote below to add $20,000 to YOU GIVE."
    override val tutStep3TaskPlot = "2. Tap Raymond's Plot #27 deed to add it to YOU RECEIVE."
    override val tutStep3TaskSeal = "3. Tap Seal & Send Offer to close the deal with Raymond!"
    override val tutStep3Done = "Deal Sealed! You paid $20,000 and claimed Plot #27 to expand your empire."
    override val tutPartnerVaultTitle = "Raymond's Vault (Jade Clan)"
    override val tutDealAcceptedStamp = "DEAL ACCEPTED"
    override val tutStep4Title = "You're Ready for Mott Street!"
    override val tutStep4Body = "You've practiced every core skill needed to out-negotiate rival families from 1965 to 1970."
    override val tutSummaryRule1 = "Track the Year 1–6 lantern rail to pace your investments before the Year 6 finale."
    override val tutSummaryRule2 = "Connect matching shops side-by-side in the same block to unlock gold-sealed completion bonuses."
    override val tutSummaryRule3 = "Use the Parchment Trade Desk to swap cash, deeds, and shop tiles into win-win deals."
    override val profileStudioTitle = "Guild Profile & Avatar"
    override val choosePixelAvatarHint = "Pick your pixel portrait and global display name used across all GuildHall games."
    override val pixelAvatarGalleryHeader = "30 GuildHall Pixel Avatars"
    override val fullScreenConsoleLabel = "Full Screen"
    override val defaultSplitConsoleLabel = "Split View"
    override val botBadgeLabel = "SMART BOT"
    override val replaceWithBotButton = "Hand Off to Bot"
    override val botTakeoverNotice = "%1\$s left — Smart Bot took over!"
    override val botSeatLabel = "Smart Bot"
    override val humanSeatLabel = "Human"
    override val tapAvatarToCustomize = "Tap portrait to pick from 30 global pixel avatars"
    override val fullScreenTradeBanner = "Full-Screen Card Desk · Tap plot deeds & shop tiles to build your deal"
    override val noPlotsOwnedLabel = "No plots owned yet."
    override val noShopsInHandLabel = "No shop tiles in hand."
    override val stepCueWaitOthers = "Done! Waiting for other families..."
    override val stepCueBotThinking = "Smart Bot is making a move..."
    override val achievementsButtonLabel = "Trophies"
    override val achievementsTrophyTitle = "Mott Street Hall of Fame"
    override val achievementsProgressSubtitle = "%1\$s of %2\$s milestones unlocked on this device"
    override val achievementNewBadgeRibbon = "NEW BADGE UNLOCKED!"
    override val achievementMilestoneRibbon = "MATCH MILESTONE"
    override val achievementEarnedByPrefix = "Earned by"
    override val achievementCollectButton = "Collect & Continue"
    override val achievementNextBadgeButton = "Next Badge"
    override val achievementLockedLabel = "Locked"
    override val achievementUnlockedLabel = "Unlocked"
    override val matchMilestonesHeader = "Match Milestones Earned"
    override val viewAwardCeremonyButton = "Replay Badges"
    override val statsMatchesLabel = "Matches"
    override val statsWinsLabel = "Wins"
    override val statsMonopoliesLabel = "Monopolies"
    override val statsDealsLabel = "Deals"
    override val statsBadgesLabel = "Badges"
    override val statsCompletionLabel = "Completion"
    override val victoryChampionRibbon = "CHINATOWN CHAMPION"
    override val victoryFinalScoreLabel = "FINAL FORTUNE"
    override val victoryLeadFormat = "+%1\$s ahead of #2"
    override val victoryTieBreakerLabel = "Won on Tie-Breaker!"
    override val victoryWinnerStatsHeader = "CHAMPION STATISTICS"
    override val victoryStatMonopolies = "Monopolies"
    override val victoryStatPlots = "Plots Held"
    override val victoryStatDeals = "Deals Closed"
    override val victoryStatYear6Income = "Year 6 Income"
    override val victoryCrownJewelLabel = "CROWN JEWEL BUSINESS"
    override val victoryTradeSpentFormat = "%1\$s spent trading"
    override val victoryStandingsHeader = "FINAL STANDINGS"
    override val victoryTableHighlights = "TABLE HIGHLIGHTS"
    override val victoryInspectBoardButton = "Inspect Board"
    override val victoryShowOverlayButton = "Show Victory Summary"
    override val victoryCelebrateAgainButton = "Launch Fireworks"
    override val victoryBlocksFormat = "%1\$s blocks"
    override val guildHallTitle = "GuildHall"
    override val guildHallRibbon = "MULTI-GAME TABLETOP GUILD"
    override val guildHallHeroSubtitle = "One profile, three ways to play — nearby offline, pass-and-play, or live online."
    override val globalProfileLabel = "GUILD PROFILE"
    override val globalTrophyHallButton = "Trophy Hall"
    override val globalOnlineLoungeButton = "Online Lounge"
    override val globalTrophyHallTitle = "GuildHall Trophy Hall"
    override val allGamesFilterLabel = "All Games"
    override val gameCountSingularFormat = "%1\$s Game"
    override val gameCountPluralFormat = "%1\$s Games"
    override val playersRangeFormat = "%1\$s–%2\$s Players"
    override val durationMinutesFormat = "~%1\$s min"
    override val openGameButton = "Play"
    override val choosePlayModeHeader = "CHOOSE YOUR PLAY MODE"
    override val modeChipNearby = "Nearby"
    override val modeChipPass = "Pass & Play"
    override val modeChipOnline = "Online"
    override val selectGameForRoomLabel = "GAME FOR THIS ROOM"
    override val onlineLoungeTitle = "GuildHall Online Lounge"
    override val onlineLoungeSubtitle = "Create or join game-tagged 6-character rooms across all GuildHall titles."
    override val returnToGuildHall = "Return to GuildHall"
    override val gameTagLabel = "Game"
    override val dailyMissionsTitle = "Daily Missions"
    override val dailyMissionsSubtitle = "Complete fresh tabletop challenges to earn Guild Coins."
    override val guildCoinsLabel = "Guild Coins"
    override val coinsUnit = "Coins"
    override val resetsInFormat = "Resets in %1\$sh %2\$sm"
    override val shuffleMissionsButton = "Shuffle"
    override val shuffleUsedLabel = "Shuffled"
    override val claimCoinsFormat = "Claim +%1\$s"
    override val missionClaimedLabel = "Claimed"
    override val playToCompleteLabel = "Play"
    override val dailyChestTitle = "Daily Chest Bonus"
    override val dailyChestClaimedLabel = "Chest Collected!"
    override val dailyChestProgressFormat = "Claim all %1\$s/%2\$s missions for +%3\$s bonus coins"
    override val dailyStreakFormat = "%1\$s-Day Streak"
    override val difficultyEasy = "Easy"
    override val difficultyMedium = "Medium"
    override val difficultyEpic = "Epic"
    override val missionCompleteBannerFormat = "Daily Mission Ready: %1\$s (+%2\$s Coins)"
    override val coinsEarnedBannerFormat = "+%1\$s Guild Coins added to your purse!"
    override val allGuildHallGamesLabel = "All GuildHall Games"
    override val missionsCloudSyncedLabel = "Cloud Synced"
    override val missionsLocalOnlyLabel = "Local Mode"
    override val rewardHistoryButton = "Rewards"
    override val rewardHistoryTitle = "Cloud Reward Ledger"
    override val rewardHistorySubtitle = "Recent Guild Coins earned across every game in GuildHall."
    override val rewardHistoryEmpty = "Claim a daily mission or chest while signed in to record rewards in the cloud."
    override val rewardSignInHint = "Sign in with Google on the Friends or Online tab to sync missions & coins across devices."
    override val navTabMissions = "Missions"
    override val missionsTodaySectionTitle = "TODAY'S OBJECTIVES"
    override val missionsSyncBannerTitle = "Sync Missions with Cloud"
    override val missionsSyncBannerBody = "Sign in with Google to fetch and sync your Daily Missions, Guild Coins, and reward ledger across devices."
    override val missionsRefreshingLabel = "Syncing with Firestore…"
    override val missionsRefreshButton = "Sync"
    override val missionsCompletedCountFormat = "%1\$s/%2\$s Claimed"
    override val missionsReadyBadgeFormat = "%1\$s Ready!"
    override val quickDockTrophies = "Trophies"
    override val quickDockOnline = "Online"
    override val quickDockHistory = "History"
    override val soundShortOnLabel = "SFX"
    override val soundShortOffLabel = "Mute"
    override val missionCompletedRibbon = "DAILY MISSION COMPLETE"
    override val dailyChestUnlockedRibbon = "DAILY CHEST UNLOCKED"
    override val rewardAddedToProfileLabel = "Added to Guild Profile"
    override val collectToProfileButtonFormat = "Collect +%1\$s to Profile"
    override val claimLaterButton = "Later"
    override val celebrationAwesomeButton = "Awesome!"
    override val profilePurseLabel = "GUILD PROFILE PURSE"
    override val dailyStreakTitle = "Daily Streak"
    override val streakBadgeShortFormat = "%1\$sd"
    override val streakSecuredTodayLabel = "Active Today"
    override val streakKeepAliveTodayLabel = "Keep Alive"
    override val streakStartTodayLabel = "Start"
    override val streakSecuredBody = "You completed a mission today — your consecutive streak is locked in!"
    override val streakAtRiskBodyFormat = "Complete at least 1 mission before midnight to reach a %1\$s-day streak."
    override val streakStartBody = "Complete at least 1 daily mission today to ignite your consecutive-day streak."
    override val streakWeekTrackLabel = "7-DAY FLAME TRACK"
    override val streakOpenMissionsButton = "Go to Daily Missions"
    override val navTabHub = "GuildHall"
    override val navTabFriends = "Friends"
    override val friendsHubTitle = "Guild Friends"
    override val friendsHubSubtitle = "See who is online right now and invite friends straight into a live table."
    override val signInFriendsTitle = "Sign In to Connect with Friends"
    override val signInFriendsBody = "Add friends by their 6-character Guild Code, see live online status, and send direct game room invites."
    override val yourGuildCodeLabel = "YOUR GUILD CODE"
    override val copyCodeButton = "Copy"
    override val codeCopiedNotice = "Guild Code copied to clipboard!"
    override val addFriendHeader = "ADD A FRIEND"
    override val friendCodePlaceholder = "6-Char Guild Code"
    override val addFriendButton = "Add"
    override val incomingInvitesHeader = "GAME ROOM INVITES"
    override val invitedYouToRoomFormat = "Invited you to %1\$s · Room %2\$s"
    override val joinRoomButton = "Join Room"
    override val declineButton = "Decline"
    override val friendRequestsHeader = "FRIEND REQUESTS"
    override val sentRequestsHeader = "SENT REQUESTS"
    override val acceptFriendButton = "Accept"
    override val pendingBadgeLabel = "Pending"
    override val cancelRequestButton = "Cancel"
    override val friendsListHeader = "YOUR FRIENDS"
    override val statusOnlineLabel = "Online"
    override val statusOfflineLabel = "Offline"
    override val inviteToRoomButton = "Invite"
    override val inviteDialogTitleFormat = "Invite %1\$s to Play"
    override val inviteDialogBody = "Choose a game below to open a private room and send a direct invite."
    override val inviteCreateAndSendButton = "Create Room & Invite"
    override val inviteSentToActiveRoomFormat = "Room %1\$s invite sent to %2\$s!"
    override val inviteToActiveRoomButton = "Invite to Room %1\$s"
    override val inviteFriendsFromLobbyHeader = "INVITE FRIENDS TO THIS ROOM"
    override val advanceCreateRoomTitle = "Advance Room Setup"
    override val advanceCreateRoomSubtitle = "Choose the game type first, adjust room options, and pick friends to invite."
    override val advanceStepGameTypeHeader = "1. CHOOSE GAME TYPE"
    override val advanceStepInviteFriendsHeader = "2. INVITE FRIENDS (OPTIONAL)"
    override val advanceSelectGameFirstHint = "Select a game type above before creating the room."
    override val advanceCreateRoomOnlyButton = "Create Room"
    override val advanceCreateRoomAndInviteCountFormat = "Create Room & Invite (%1\$s)"
    override val createRoomAndInviteFriendsButton = "Create Room & Invite Friends"
    override val invitedBadgeLabel = "Invited"
    override val inRoomBadgeLabel = "In Room"
    override val enteringMatchTitleFormat = "Entering %1\$s..."
    override val enteringMatchSubtitleFormat = "Syncing live board state for Room %1\$s"
    override val enterMatchNowButton = "Open Match Table"
    override val noFriendsYetTitle = "Your Guild Circle Awaits"
    override val noFriendsYetBody = "Share your 6-character Guild Code above or enter a friend's code to track their online status and invite them in one tap."
    override val removeFriendLabel = "Remove friend"
    override val onlineCountFormat = "%1\$s online"
    override val roomChatTitle = "Room Chat"
    override val roomChatSubtitleFormat = "Room %1\$s · Live table chat"
    override val roomChatPlaceholder = "Message the room..."
    override val roomChatSendLabel = "Send message"
    override val roomChatEmptyTitle = "Say Hello to the Table"
    override val roomChatEmptyBody = "Coordinate with your friends before dealing Year 1 or negotiate deals live."
    override val roomChatButtonLabel = "Room Chat"
    override val roomChatQuickReady = "Ready!"
    override val roomChatQuickDeal = "Let's deal!"
    override val roomChatQuickStart = "Start when ready"
    override val roomChatQuickGoodGame = "Good game!"
    override val activeRoomBannerFormat = "Active Room %1\$s (%2\$s/5)"
    override val openRoomAndChatButton = "Open Room & Chat"
    override val themeAutoLabel = "Auto"
    override val themeLightLabel = "Light"
    override val themeDarkLabel = "Dark"
    override val themeModeLabel = "Appearance"
    override val themeToggleContentDescription = "Switch theme mode"
    override val recentMatchesButtonLabel = "Match History"
    override val recentMatchesTitle = "Recent Match History"
    override val recentMatchesSubtitle = "Saved locally on this device — available anytime, even offline."
    override val offlineSavedBadge = "Saved Offline"
    override val cachedCloudBadge = "Cloud Cached"
    override val localTableBadge = "Local Table"
    override val noRecentMatchesTitle = "No Matches Recorded Yet"
    override val noRecentMatchesBody = "Finish a Pass-and-Play, Nearby Local, or Online match to archive your standings here for offline viewing."
    override val clearHistoryButton = "Clear"
    override val careerBestCashLabel = "Best Fortune"
    override val matchHistoryCountFormat = "%1\$s saved"
    override val viewAllMatchesButton = "View All"
    override val modeLabelPassAndPlay = "Pass & Play"
    override val modeLabelNearbyLocal = "Nearby"
    override val modeLabelOnline = "Online"
    override val nearbyLostConnectionTitle = "Host connection lost"
    override val nearbyReconnectingLabel = "Reconnecting to table..."
    override val nearbyReconnectBtn = "Reconnect"
    override val signOutLabel = "Sign Out"
    override val guildPlayerFallback = "Guild Player"
    override val googleVerifiedLabel = "Google Verified"
    override val newBadgeLabel = "NEW"
    override val utcBadgeLabel = "UTC"
    override val ptsUnit = "pts"
    override val rankOfFormat = "#%1\$s of %2\$s"
    override val pickRankFormat = "Pick #%1\$s"
    override val tiedRankFormat = "Tied %1\$s"
    override val botContentDesc = "Smart Bot"
    override val removePlayerContentDesc = "Remove player"
    override val expandToolsDrawerLabel = "Expand tools drawer"
    override val showToolsLabel = "Show tools"
    override val focusMapLabel = "Focus map"
    override val clansSummaryLabel = "Clans"
    override val tapTileToBuildHint = "Tap tile to build"
    override val tapToLocateOnMapHint = "Tap to locate on map"
    override val resetAllLabel = "Reset All"
    override val addFriendShortLabel = "Add"
    override val addFriendContentDesc = "Add Friend"
    override val pendingShortLabel = "Pending"
    override val viewProfileContentDesc = "View Profile"
    override val bluetoothSettingsLabel = "Bluetooth"
    override val wifiSettingsLabel = "Wi-Fi"
    override val openAppPermissionsLabel = "Open App Permissions"
    override val nearbyMatchInProgressReconnect = "Match in progress · Tap to reconnect"
    override val nearbyReconnectCapsLabel = "RECONNECT"
    override val smartBotControlLabel = "Smart Bot Control"
    override val restartMatchLabel = "Restart Match"
    override val undoCountFormat = "Undo (%1\$s/%2\$s)"
    override val leaveTableLocalResumableBody = "Your current local match progress is saved automatically so you can resume anytime."
    override val botPilotingFamilyBody = "Smart Bot is temporarily piloting your family"
    override val reclaimSeatLabel = "Reclaim Seat"
    override val tapRejoinSeatHint = "Tap to rejoin your exact seat"
    override val searchingHostHint = "Searching for host..."
    override val matchMetricTerritoriesSuffix = "Territories"
    override val matchMetricVpSuffix = "VP"
}

object PersianStrings : AppStrings {
    override val isPersian = true
    override val appTitle = "محله چینی‌ها ۱۹۶۵"
    override val heroRibbon = "خیابان مات · ۱۹۶۵ · ۳ تا ۵ نفره"
    override val heroSubtitle = "شش سال معامله، ملک‌داری و ساخت امپراتوری محلی."
    override val yourTraderName = "نام تاجر شما"
    override val rulesButton = "قوانین"
    override val chooseYourTable = "میز بازی را انتخاب کنید"
    override val modeNearbyBadge = "چندنفره آفلاین نزدیک"
    override val modeNearbyTitle = "وای‌فای محلی و بلوتوث"
    override val modeNearbySubtitle = "گوشی‌های نزدیک را بدون اینترنت با بلوتوث و وای‌فای محلی دور میز متصل کنید."
    override val modePassBadge = "شروع فوری"
    override val modePassTitle = "بازی نوبتی روی یک گوشی"
    override val modePassSubtitle = "روی یک دستگاه مشترک با پرده حفظ حریم نوبت‌ها بازی کنید."
    override val modeOnlineBadge = "چندنفره آنلاین ابری"
    override val modeOnlineTitle = "اتاق‌های زنده آنلاین"
    override val modeOnlineSubtitle = "با ورود گوگل اتاق ۶ حرفی بسازید یا وارد شوید و به‌صورت زنده بازی کنید."
    override val editTraderNameTitle = "نام تاجر"
    override val displayNameLabel = "نام نمایشی"
    override val saveLabel = "ذخیره"
    override val cancelLabel = "انصراف"
    override val backLabel = "بازگشت"
    override val languageLabel = "زبان"
    override val languageSystem = "خودکار"
    override val languageEnglish = "EN"
    override val languagePersian = "فارسی"
    override val soundOnLabel = "صدا روشن"
    override val soundOffLabel = "صدا خاموش"
    override val passLobbyHint = "بازی کلاسیک محله چینی‌ها با ۳ تا ۵ خانواده در ۶ سال انجام می‌شود. برای تغییر رنگ روی نشان هر خانواده بزنید."
    override val familyPrefix = "خانواده"
    override val addPlayerLabel = "افزودن بازیکن"
    override val dealYear1Label = "شروع سال ۱"
    override val playersUnit = "نفر"
    override val devicesUnit = "دستگاه"
    override val nearbyZeroInternetTitle = "میز محلی بدون نیاز به اینترنت"
    override val nearbyZeroInternetBody = "یک نفر میزبان می‌شود و ۲ تا ۴ دوست اطراف روی جستجوی میز می‌زنند. اتصال خودکار از طریق بلوتوث و وای‌فای محلی."
    override val nearbyPermsDenied = "برای یافتن بازیکنان اطراف به مجوز بلوتوث و وای‌فای نزدیک نیاز است. مجوزها را تایید و دوباره تلاش کنید."
    override val hostTableButton = "میزبانی میز"
    override val scanTablesButton = "جستجوی میز"
    override val nearbyTablesFound = "میزهای یافت‌شده اطراف"
    override val listeningNearbyHint = "در حال جستجو در بلوتوث و وای‌فای... مطمئن شوید میزبان گزینه «میزبانی میز» را زده است."
    override val tapToTakeSeat = "برای نشستن سر میز لمس کنید"
    override val joinCaps = "ورود"
    override val seatedFamilies = "خانواده‌های حاضر سر میز"
    override val waitingMorePlayers = "در انتظار پیوستن بازیکنان بیشتر"
    override val hostBadge = "میزبان"
    override val clanSuffix = "خاندان"
    override val readyCaps = "آماده"
    override val signInOnlineTitle = "ورود برای بازی آنلاین زنده"
    override val signInOnlineBody = "اتاق خصوصی ۶ حرفی بسازید، نوبت‌ها را هم‌زمان هماهنگ کنید و کارنامه مسابقات خود را ذخیره کنید."
    override val signInWithGoogle = "ورود با حساب گوگل"
    override val signedInAs = "وارد شده با نام"
    override val roomInviteCode = "کد دعوت اتاق"
    override val shareCodeHint = "این کد ۶ کاراکتری را برای دوستانتان بفرستید تا به میز بپیوندند."
    override val waitingHostStart = "در انتظار شروع مسابقه توسط میزبان اتاق..."
    override val closeLobby = "بستن اتاق"
    override val leaveLobby = "خروج از اتاق"
    override val createPrivateRoom = "ساخت اتاق خصوصی"
    override val sixCharRoomCode = "کد ۶ حرفی اتاق"
    override val joinButton = "ورود"
    override val tabMyRooms = "اتاق‌های من"
    override val tabCareerLedger = "کارنامه بازی‌ها"
    override val noActiveRooms = "هنوز اتاق فعالی ندارید. بالا اتاق بسازید یا کد ۶ حرفی دوستتان را وارد کنید."
    override val noHistoryYet = "یک مسابقه آنلاین را به پایان برسانید تا نتیجه آن در کارنامه شما ثبت شود."
    override val openCaps = "ورود"
    override val winnerLabel = "برنده"
    override val completedShopsUnit = "کسب‌وکار تکمیل‌شده"
    override val fullMapButton = "نقشه کل"
    override val tapBlockToZoomHint = "برای جزئیات بیشتر روی هر بلوک بزنید"
    override val blockPrefix = "بلوک"
    override val unclaimedPlot = "زمین بدون مالک"
    override val ownedVacantBy = "خالی · مالک:"
    override val perYearSuffix = " در سال"
    override val columbusPark = "پارک کلمبوس"
    override val chathamSquare = "میدان چتم"
    override val streetCanal = "خیابان کانال"
    override val streetBowery = "بلوار باوری"
    override val streetMott = "خیابان مات"
    override val streetElizabeth = "خیابان الیزابت"
    override val streetBayard = "خیابان بایار"
    override val streetPell = "خیابان پِل"
    override val streetDoyers = "کوچه دویرز"
    override val streetMulberry = "خیابان مالبری"
    override val yearTrackTitle = "سال‌ها"
    override val tabHand = "دست من"
    override val tabTradeDesk = "میز معامله"
    override val tabLedger = "دفتر کل"
    override val actingLabel = "نوبت:"
    override val plotsClaimedTitle = "زمین‌ها ثبت شد"
    override val plotsClaimedWaiting = "در انتظار انتخاب سندهای زمین توسط سایر خانواده‌ها."
    override val selectDealtCardsPrompt = "%1\$s سند از %2\$s زمین را نگه دارید"
    override val tapGlowingLotsHint = "روی هر سند بزنید تا بلوک آن بزرگنمایی شود، یا مستقیم زمین‌های طلایی روی نقشه را لمس کنید."
    override val claimPlotsButton = "ثبت %1\$s از %2\$s زمین"
    override val shopsDrawnTitle = "کاشی‌ها برداشته شد"
    override val shopsDrawnWaiting = "در انتظار برداشتن کاشی مغازه توسط سایر خانواده‌ها."
    override val yearShopDrawTitle = "برداشت مغازه‌های سال %1\$s"
    override val drawShopsHint = "%1\$s کاشی کسب‌وکار از کیسه بردارید (%2\$s کاشی باقی مانده)."
    override val drawShopsButton = "برداشتن %1\$s کاشی مغازه"
    override val buildOnVacantTitle = "ساخت روی زمین‌های خالی (%1\$s خالی)"
    override val tapGreenVacantHint = "روی یک بلوک زوم کنید و یکی از زمین‌های سبز خود را برای ساخت «%1\$s» لمس کنید."
    override val tapShopThenPlotHint = "ابتدا یک کاشی مغازه از پایین انتخاب کنید، سپس زمین خالی خود روی نقشه را لمس کنید."
    override val waitingBuildResume = "در انتظار (%1\$s از %2\$s) · لمس برای ادامه ساخت"
    override val finishBuildingCollect = "پایان ساخت · دریافت درآمد سال %1\$s"
    override val yourShopTilesHeader = "کاشی‌های مغازه شما"
    override val noUnplacedShops = "کاشی مغازه‌ای در دست ندارید."
    override val familiesOnMottHeader = "خانواده‌های محله چینی‌ها"
    override val plotsUnit = "زمین"
    override val noLedgerEntries = "هنوز رویدادی ثبت نشده است."
    override val leaveTableTitle = "خروج از میز بازی؟"
    override val leaveTableBody = "به تالار صنف بازگردید؟ وضعیت بازی محلی بسته می‌شود."
    override val leaveButton = "خروج"
    override val stayButton = "ادامه بازی"
    override val activeTurnBadge = "نوبت فعلی"
    override val yourSeatBadge = "شما"
    override val projectedIncomeLabel = "درآمد سالانه"
    override val shopTilesUnit = "کاشی"
    override val tapToActHint = "برای تغییر خانواده فعال روی آواتار بزنید"
    override val tradeClosedNotice = "میز معامله در مرحله ۳ هر سال (مذاکره و معامله) باز می‌شود."
    override val tradingRoundHeader = "مرحله معامله"
    override val readyCountSuffix = "آماده"
    override val waitingOthersTrade = "در انتظار اتمام معاملات سایر خانواده‌ها."
    override val negotiateOrReady = "پیشنهاد معامله بفرستید یا «پایان معامله» را بزنید."
    override val reopenTradeButton = "بازگشایی"
    override val doneTradingButton = "پایان معامله"
    override val incomingOffersHeader = "پیشنهادهای دریافتی"
    override val outgoingOffersHeader = "پیشنهادهای ارسالی شما"
    override val draftCounterOffer = "تنظیم پیشنهاد متقابل"
    override val proposeNewDeal = "پیشنهاد معامله جدید"
    override val tradingPartnerLabel = "طرف معامله"
    override val youGiveHeader = "شما می‌دهید"
    override val youReceiveHeader = "شما دریافت می‌کنید"
    override val cashLabel = "پول نقد"
    override val availableLabel = "موجودی"
    override val yourPlotsLabel = "زمین‌های شما"
    override val yourShopTilesLabel = "کاشی‌های مغازه شما"
    override val partnerPlotsSuffix = " (زمین‌ها)"
    override val partnerShopsSuffix = " (کاشی‌ها)"
    override val sendCounterTo = "ارسال پیشنهاد متقابل به"
    override val sendOfferTo = "ارسال پیشنهاد به"
    override val offersYouSuffix = "به شما پیشنهاد داد:"
    override val offerSentToPrefix = "ارسال شده به"
    override val givesLabel = "می‌دهد"
    override val requestsLabel = "می‌خواهد"
    override val acceptButton = "قبول"
    override val counterButton = "پیشنهاد متقابل"
    override val withdrawOfferButton = "لغو پیشنهاد"
    override val nothingLabel = "هیچ‌چیز"
    override val openTradeDeskModal = "باز کردن میز معامله پوست‌نوشته"
    override val tradeDeskModalTitle = "میز مذاکره خیابان مات"
    override val dragDropHint = "اسکناس‌ها، کاشی‌های مغازه یا سندهای زمین را روی سینی معامله بکشید و رها کنید — یا لمس کنید."
    override val dropHereToGive = "اسکناس، کاشی یا سند خود را اینجا رها کنید"
    override val dropHereToReceive = "دارایی درخواستی از رقیب را اینجا رها کنید"
    override val yourAssetsTab = "صندوق شما"
    override val partnerAssetsTab = "صندوق رقیب"
    override val cashBillsLabel = "اسکناس‌ها"
    override val clearLabel = "پاک کردن"
    override val sealAndSendOffer = "مهر و ارسال پیشنهاد"
    override val sealAndSendCounter = "مهر و ارسال پیشنهاد متقابل"
    override val closeLabel = "بستن"
    override val handDeviceTo = "گوشی را بدهید به"
    override val keepHiddenHint = "سند زمین‌ها و کاشی‌های مغازه خود را از چشم خانواده‌های رقیب پنهان نگه دارید."
    override val revealHandButton = "من %1\$s هستم — نمایش دست"
    override val yearIncomeLedgerTitle = "دفتر درآمد سال %1\$s"
    override val allBusinessesPaidOut = "درآمد تمام کسب‌وکارهای فعال محاسبه و واریز شد."
    override val noOperatingBusinesses = "هنوز کسب‌وکار فعالی ندارید."
    override val completeStar = "تکمیل ★"
    override val newFortuneLabel = "دارایی جدید"
    override val viewFinalStandings = "مشاهده رده‌بندی نهایی"
    override val advanceToYear = "ورود به سال %1\$s"
    override val year6Complete = "پایان سال ششم"
    override val rulesChinatownSuffix = "پادشاه محله چینی‌ها شد!"
    override val winningFortuneLabel = "ثروت نهایی برنده"
    override val dealsUnit = "معامله"
    override val playAnother6Years = "شروع یک دوره ۶ ساله جدید"
    override val returnToHomeHub = "بازگشت به صفحه اصلی"
    override val playerAidTitle = "راهنمای بازی محله چینی‌ها ۱۹۶۵"
    override val playerAidIntro = "شش سال فرصت دارید بزرگ‌ترین امپراتوری تجاری محله چینی‌های نیویورک را بسازید. با ۵۰٬۰۰۰ دلار شروع کنید، در ۶ بلوک زمین بگیرید، آزادانه معامله کنید و مغازه‌های هم‌نوع را در یک بلوک به هم متصل کنید."
    override val sixAnnualPhasesHeader = "۶ مرحله هر سال"
    override val annualPayoutsHeader = "جدول درآمد سالانه کسب‌وکارها"
    override val sizeColHeader = "اندازه"
    override val incompleteColHeader = "ناتمام"
    override val completeColHeader = "تکمیل‌شده"
    override val twelveBusinessTypesHeader = "۱۲ نوع کسب‌وکار (۹۰ کاشی)"
    override val phaseRules = listOf(
        "۱. انتخاب زمین" to "تعداد مجاز از سند زمین‌های پخش‌شده را نگه دارید و بقیه را برگردانید.",
        "۲. برداشت مغازه" to "کاشی‌های کسب‌وکار تصادفی را از کیسه ۹۰ تایی بردارید.",
        "۳. میز معامله" to "پیشنهاد معامله نقدی، زمین و کاشی بفرستید، رد کنید یا پیشنهاد متقابل بدهید.",
        "۴. ساخت مغازه" to "کاشی‌ها را روی زمین‌های خالی خود بگذارید تا زنجیره‌های همجوار بسازید.",
        "۵. دریافت درآمد" to "هر زنجیره متصل سالانه سود می‌دهد — کسب‌وکارهای تکمیل‌شده پاداش بزرگی دارند!",
        "۶. سال بعدی" to "تا پایان سال ۶ ادامه دهید؛ بیشترین ثروت برنده است.",
    )
    override val tutorialButtonLabel = "آموزش"
    override val tutorialCardBadge = "آموزش تعاملی · ۲ دقیقه"
    override val tutorialCardTitle = "یادگیری عملی محله چینی‌ها"
    override val tutorialCardSubtitle = "خواندن ریل سال‌ها، چیدن زنجیره مغازه و انجام معامله را عملاً تمرین کنید."
    override val riskTutorialCardBadge = "آموزش فرماندهی · ۲ دقیقه"
    override val riskTutorialCardTitle = "یادگیری عملی تاکتیک‌های ریسک"
    override val riskTutorialCardSubtitle = "اعزام نیرو، حمله با تاس، تعویض کارت‌ها و تقویت مرزها را عملاً تمرین کنید."
    override val tutorialTopTitle = "آموزش گام‌به‌گام خیابان مات"
    override val tutorialSkipButton = "رد کردن"
    override val tutorialNextButton = "مرحله بعد"
    override val tutorialBackButton = "مرحله قبل"
    override val tutorialStartPlayingButton = "ورود به محله چینی‌ها ۱۹۶۵"
    override val tutorialStepCounter = "گام %1\$s از %2\$s"
    override val tutStep1Title = "خواندن ریل فانوس‌های ۶ ساله"
    override val tutStep1Body = "هر بازی ۶ سال (۱۹۶۵ تا ۱۹۷۰) طول می‌کشد. هر سال ۵ مرحله دارد: انتخاب زمین، برداشت مغازه، میز معامله، ساخت مغازه و دریافت درآمد."
    override val tutStep1Task = "روی یکی از فانوس‌های ریل سال ۱ تا ۶ لمس کنید تا سهمیه آن سال را ببینید."
    override val tutStep1Done = "عالی! فانوس سرخِ درخشان همیشه نشانگر سال جاری بازی است."
    override val tutYearQuotaFormat = "سهمیه ۴ نفره: نگه داشتن %1\$s از %2\$s زمین · برداشت %3\$s کاشی مغازه"
    override val tutYearFinaleNote = "سال پایانی! پس از دریافت درآمد سال ۶، ثروتمندترین خانواده برنده می‌شود."
    override val tutAdvanceYearBtn = "مشاهده فانوس سال بعد"
    override val tutStep2Title = "چیدن کاشی مغازه و تکمیل زنجیره"
    override val tutStep2Body = "مغازه‌های هم‌نوع کنار هم در یک بلوک تشکیل زنجیره می‌دهند. تکمیل اندازه کامل یک کسب‌وکار پاداش سالانه بزرگی آزاد می‌کند!"
    override val tutStep2TaskSelect = "۱. ابتدا کاشی «چایخانه» را از دست خود در پایین لمس کنید."
    override val tutStep2TaskPlace = "۲. حالا قطعه خالی و درخشان ۱۴ کنار دو چایخانه خود را لمس کنید."
    override val tutStep2WrongTileHint = "به‌جای آن کاشی «چایخانه» را انتخاب کنید — کنار هم قرار گرفتن ۳ چایخانه، زنجیره را برای ۵۰٬۰۰۰ دلار در سال تکمیل می‌کند!"
    override val tutStep2Done = "زنجیره تکمیل شد! درآمد چایخانه ۳ قطعه‌ای شما از ۲۰٬۰۰۰ به ۵۰٬۰۰۰ دلار در سال رسید!"
    override val tutAnnualPayoutLabel = "درآمد سالانه بلوک"
    override val tutVacantPlotHint = "اینجا بزنید!"
    override val tutStep3Title = "بستن معامله روی میز پوست‌نوشته"
    override val tutStep3Body = "در مرحله ۳، خانواده‌ها پول نقد، زمین و کاشی مغازه را آزادانه معامله می‌کنند. ریموند قطعه ۲۷ را کنار بلوک شما دارد و به قیمت ۲۰٬۰۰۰ دلار می‌فروشد."
    override val tutStep3TaskCash = "۱. اسکناس ۲۰هزار دلاری را لمس کنید تا به سینی «شما می‌دهید» اضافه شود."
    override val tutStep3TaskPlot = "۲. سند قطعه ۲۷ ریموند را لمس کنید تا به «شما دریافت می‌کنید» اضافه شود."
    override val tutStep3TaskSeal = "۳. دکمه «مهر و ارسال پیشنهاد» را بزنید تا معامله نهایی شود!"
    override val tutStep3Done = "معامله جوش خورد! ۲۰٬۰۰۰ دلار پرداختید و مالک قطعه ۲۷ شدید."
    override val tutPartnerVaultTitle = "صندوق ریموند (خاندان یشم)"
    override val tutDealAcceptedStamp = "معامله تایید شد"
    override val tutStep4Title = "آماده فتح خیابان مات هستید!"
    override val tutStep4Body = "همه مهارت‌های اصلی برای مذاکره و ساخت امپراتوری تجاری از ۱۹۶۵ تا ۱۹۷۰ را تمرین کردید."
    override val tutSummaryRule1 = "ریل فانوس‌های سال ۱ تا ۶ را دنبال کنید تا سرمایه‌گذاری‌های خود را پیش از سال پایانی تنظیم کنید."
    override val tutSummaryRule2 = "مغازه‌های هم‌نوع را در یک بلوک به هم متصل کنید تا مهر طلایی پاداش تکمیل را بگیرید."
    override val tutSummaryRule3 = "در میز معامله پوست‌نوشته، پول نقد، زمین و کاشی را هوشمندانه مبادله کنید."
    override val profileStudioTitle = "پروفایل و آواتار جهانی صنف"
    override val choosePixelAvatarHint = "پرتره پیکسلی و نام نمایشی مشترک خود را برای همه بازی‌های تالار صنف انتخاب کنید."
    override val pixelAvatarGalleryHeader = "۳۰ آواتار پیکسلی تالار صنف"
    override val fullScreenConsoleLabel = "تمام‌صفحه"
    override val defaultSplitConsoleLabel = "حالت عادی"
    override val botBadgeLabel = "ربات هوشمند"
    override val replaceWithBotButton = "واگذاری به ربات"
    override val botTakeoverNotice = "%1\$s خارج شد — ربات هوشمند جایگزین شد!"
    override val botSeatLabel = "ربات هوشمند"
    override val humanSeatLabel = "بازیکن"
    override val tapAvatarToCustomize = "برای انتخاب از ۳۰ آواتار پیکسلی مشترک لمس کنید"
    override val fullScreenTradeBanner = "میز کارت تمام‌صفحه · روی سند زمین و کاشی مغازه بزنید"
    override val noPlotsOwnedLabel = "هنوز زمینی ندارید."
    override val noShopsInHandLabel = "کاشی مغازه‌ای در دست نیست."
    override val stepCueWaitOthers = "انجام شد! در انتظار سایر خانواده‌ها..."
    override val stepCueBotThinking = "ربات هوشمند در حال تصمیم‌گیری است..."
    override val achievementsButtonLabel = "افتخارات"
    override val achievementsTrophyTitle = "تالار افتخارات خیابان مات"
    override val achievementsProgressSubtitle = "%1\$s از %2\$s نشان روی این دستگاه باز شده است"
    override val achievementNewBadgeRibbon = "نشان جدید باز شد!"
    override val achievementMilestoneRibbon = "افتخار این بازی"
    override val achievementEarnedByPrefix = "کسب شده توسط"
    override val achievementCollectButton = "دریافت و ادامه"
    override val achievementNextBadgeButton = "نشان بعدی"
    override val achievementLockedLabel = "قفل"
    override val achievementUnlockedLabel = "باز شده"
    override val matchMilestonesHeader = "افتخارات کسب‌شده در این بازی"
    override val viewAwardCeremonyButton = "نمایش نشان‌ها"
    override val statsMatchesLabel = "بازی‌ها"
    override val statsWinsLabel = "بردها"
    override val statsMonopoliesLabel = "انحصارها"
    override val statsDealsLabel = "معاملات"
    override val statsBadgesLabel = "نشان‌ها"
    override val statsCompletionLabel = "تکمیل"
    override val victoryChampionRibbon = "قهرمان محله چینی‌ها"
    override val victoryFinalScoreLabel = "ثروت و امتیاز نهایی"
    override val victoryLeadFormat = "+%1\$s پیش از نفر دوم"
    override val victoryTieBreakerLabel = "برنده در امتیاز برابر!"
    override val victoryWinnerStatsHeader = "آمار قهرمان بازی"
    override val victoryStatMonopolies = "انحصارها"
    override val victoryStatPlots = "زمین‌ها"
    override val victoryStatDeals = "معاملات"
    override val victoryStatYear6Income = "درآمد سال ۶"
    override val victoryCrownJewelLabel = "نگین امپراتوری"
    override val victoryTradeSpentFormat = "%1\$s خرج در معامله"
    override val victoryStandingsHeader = "رده‌بندی نهایی خانواده‌ها"
    override val victoryTableHighlights = "آمار کل میز"
    override val victoryInspectBoardButton = "مشاهده نقشه"
    override val victoryShowOverlayButton = "نمایش خلاصه پیروزی"
    override val victoryCelebrateAgainButton = "آتش‌بازی دوباره"
    override val victoryBlocksFormat = "در %1\$s بلوک"
    override val guildHallTitle = "تالار صنف"
    override val guildHallRibbon = "مجموعه بازی‌های دورهمی و رومیزی"
    override val guildHallHeroSubtitle = "یک پروفایل مشترک، سه روش بازی — محلی آفلاین، نوبتی روی یک گوشی یا آنلاین زنده."
    override val globalProfileLabel = "پروفایل صنف"
    override val globalTrophyHallButton = "تالار افتخارات"
    override val globalOnlineLoungeButton = "سالن آنلاین"
    override val globalTrophyHallTitle = "تالار افتخارات صنف"
    override val allGamesFilterLabel = "همه بازی‌ها"
    override val gameCountSingularFormat = "%1\$s بازی"
    override val gameCountPluralFormat = "%1\$s بازی"
    override val playersRangeFormat = "%1\$s تا %2\$s نفر"
    override val durationMinutesFormat = "حدود %1\$s دقیقه"
    override val openGameButton = "بازی"
    override val choosePlayModeHeader = "انتخاب روش بازی"
    override val modeChipNearby = "نزدیک"
    override val modeChipPass = "نوبتی"
    override val modeChipOnline = "آنلاین"
    override val selectGameForRoomLabel = "بازی این اتاق"
    override val onlineLoungeTitle = "سالن آنلاین تالار صنف"
    override val onlineLoungeSubtitle = "اتاق‌های ۶ حرفی با برچسب بازی را برای تمام بازی‌های مجموعه بسازید یا وارد شوید."
    override val returnToGuildHall = "بازگشت به تالار صنف"
    override val gameTagLabel = "بازی"
    override val dailyMissionsTitle = "مأموریت‌های روزانه"
    override val dailyMissionsSubtitle = "چالش‌های تازه روزانه را کامل کنید و سکه صنف جایزه بگیرید."
    override val guildCoinsLabel = "سکه‌های صنف"
    override val coinsUnit = "سکه"
    override val resetsInFormat = "تمدید تا %1\$s ساعت و %2\$s دقیقه"
    override val shuffleMissionsButton = "تعویض"
    override val shuffleUsedLabel = "تعویض شد"
    override val claimCoinsFormat = "دریافت +%1\$s"
    override val missionClaimedLabel = "دریافت شد"
    override val playToCompleteLabel = "شروع"
    override val dailyChestTitle = "صندوقچه جایزه روزانه"
    override val dailyChestClaimedLabel = "صندوقچه دریافت شد!"
    override val dailyChestProgressFormat = "با دریافت %1\$s از %2\$s مأموریت، +%3\$s سکه هدیه بگیرید"
    override val dailyStreakFormat = "رکورد %1\$s روزه"
    override val difficultyEasy = "آسان"
    override val difficultyMedium = "متوسط"
    override val difficultyEpic = "حماسی"
    override val missionCompleteBannerFormat = "مأموریت روزانه آماده دریافت: %1\$s (+%2\$s سکه)"
    override val coinsEarnedBannerFormat = "+%1\$s سکه صنف به کیف پول شما اضافه شد!"
    override val allGuildHallGamesLabel = "همه بازی‌های تالار صنف"
    override val missionsCloudSyncedLabel = "همگام با ابر"
    override val missionsLocalOnlyLabel = "حالت محلی"
    override val rewardHistoryButton = "جوایز"
    override val rewardHistoryTitle = "دفترچه جوایز ابری"
    override val rewardHistorySubtitle = "سکه‌های صنف دریافت‌شده در سراسر بازی‌های تالار صنف."
    override val rewardHistoryEmpty = "برای ثبت جوایز در ابر، پس از ورود با حساب گوگل یک مأموریت روزانه یا صندوقچه را دریافت کنید."
    override val rewardSignInHint = "برای همگام‌سازی مأموریت‌ها و سکه‌ها بین دستگاه‌ها، از بخش دوستان یا آنلاین با گوگل وارد شوید."
    override val navTabMissions = "مأموریت‌ها"
    override val missionsTodaySectionTitle = "اهداف امروز"
    override val missionsSyncBannerTitle = "همگام‌سازی ابری مأموریت‌ها"
    override val missionsSyncBannerBody = "با گوگل وارد شوید تا مأموریت‌های روزانه، سکه‌های صنف و تاریخچه جوایز بین دستگاه‌ها همگام شوند."
    override val missionsRefreshingLabel = "در حال همگام‌سازی…"
    override val missionsRefreshButton = "همگام"
    override val missionsCompletedCountFormat = "%1\$s از %2\$s دریافت‌شده"
    override val missionsReadyBadgeFormat = "%1\$s آماده!"
    override val quickDockTrophies = "جام‌ها"
    override val quickDockOnline = "آنلاین"
    override val quickDockHistory = "تاریخچه"
    override val soundShortOnLabel = "صدا"
    override val soundShortOffLabel = "بی‌صدا"
    override val missionCompletedRibbon = "مأموریت روزانه تکمیل شد"
    override val dailyChestUnlockedRibbon = "صندوقچه روزانه باز شد"
    override val rewardAddedToProfileLabel = "به پروفایل صنف اضافه شد"
    override val collectToProfileButtonFormat = "افزودن +%1\$s به پروفایل"
    override val claimLaterButton = "بعداً"
    override val celebrationAwesomeButton = "عالیه!"
    override val profilePurseLabel = "کیف پول پروفایل صنف"
    override val dailyStreakTitle = "زنجیره روزانه"
    override val streakBadgeShortFormat = "%1\$s روز"
    override val streakSecuredTodayLabel = "امروز ثبت شد"
    override val streakKeepAliveTodayLabel = "ادامه بده"
    override val streakStartTodayLabel = "شروع"
    override val streakSecuredBody = "امروز حداقل یک مأموریت کامل کردید — زنجیره متوالی شما حفظ شد!"
    override val streakAtRiskBodyFormat = "پیش از نیمه‌شب حداقل ۱ مأموریت کامل کنید تا به زنجیره %1\$s روزه برسید."
    override val streakStartBody = "امروز حداقل ۱ مأموریت روزانه کامل کنید تا زنجیره روزانه شما آغاز شود."
    override val streakWeekTrackLabel = "مسیر شعله ۷ روزه"
    override val streakOpenMissionsButton = "رفتن به مأموریت‌های روزانه"
    override val navTabHub = "تالار صنف"
    override val navTabFriends = "دوستان"
    override val friendsHubTitle = "دوستان صنف"
    override val friendsHubSubtitle = "وضعیت آنلاین دوستانتان را ببینید و آن‌ها را مستقیم به اتاق بازی دعوت کنید."
    override val signInFriendsTitle = "ورود برای بخش دوستان"
    override val signInFriendsBody = "با کد ۶ کاراکتری دوستانتان را اضافه کنید، وضعیت آنلاین آن‌ها را ببینید و مستقیم به اتاق بازی دعوتشان کنید."
    override val yourGuildCodeLabel = "کد دوستی شما"
    override val copyCodeButton = "کپی"
    override val codeCopiedNotice = "کد دوستی کپی شد!"
    override val addFriendHeader = "افزودن دوست"
    override val friendCodePlaceholder = "کد ۶ حرفی دوست"
    override val addFriendButton = "افزودن"
    override val incomingInvitesHeader = "دعوت‌نامه‌های اتاق بازی"
    override val invitedYouToRoomFormat = "دعوت به %1\$s · اتاق %2\$s"
    override val joinRoomButton = "ورود به اتاق"
    override val declineButton = "رد کردن"
    override val friendRequestsHeader = "درخواست‌های دوستی"
    override val sentRequestsHeader = "درخواست‌های ارسالی"
    override val acceptFriendButton = "پذیرش"
    override val pendingBadgeLabel = "در انتظار"
    override val cancelRequestButton = "لغو"
    override val friendsListHeader = "لیست دوستان شما"
    override val statusOnlineLabel = "آنلاین"
    override val statusOfflineLabel = "آفلاین"
    override val inviteToRoomButton = "دعوت"
    override val inviteDialogTitleFormat = "دعوت از %1\$s برای بازی"
    override val inviteDialogBody = "بازی مورد نظر را انتخاب کنید تا اتاق خصوصی ساخته شده و دعوت‌نامه مستقیم ارسال شود."
    override val inviteCreateAndSendButton = "ساخت اتاق و دعوت"
    override val inviteSentToActiveRoomFormat = "دعوت‌نامه اتاق %1\$s برای %2\$s ارسال شد!"
    override val inviteToActiveRoomButton = "دعوت به اتاق %1\$s"
    override val inviteFriendsFromLobbyHeader = "دعوت از دوستان به این اتاق"
    override val advanceCreateRoomTitle = "تنظیمات پیشرفته ساخت اتاق"
    override val advanceCreateRoomSubtitle = "ابتدا نوع بازی را انتخاب کنید، قوانین اتاق را تنظیم کرده و دوستانتان را دعوت کنید."
    override val advanceStepGameTypeHeader = "۱. انتخاب نوع بازی"
    override val advanceStepInviteFriendsHeader = "۲. دعوت از دوستان (اختیاری)"
    override val advanceSelectGameFirstHint = "پیش از ساخت اتاق، نوع بازی را از بالا انتخاب کنید."
    override val advanceCreateRoomOnlyButton = "ساخت اتاق"
    override val advanceCreateRoomAndInviteCountFormat = "ساخت اتاق و دعوت (%1\$s)"
    override val createRoomAndInviteFriendsButton = "ساخت اتاق و دعوت دوستان"
    override val invitedBadgeLabel = "دعوت شد"
    override val inRoomBadgeLabel = "در اتاق"
    override val enteringMatchTitleFormat = "در حال ورود به %1\$s..."
    override val enteringMatchSubtitleFormat = "همگام‌سازی وضعیت زنده میز برای اتاق %1\$s"
    override val enterMatchNowButton = "ورود به میز بازی"
    override val noFriendsYetTitle = "حلقه دوستان شما خالی است"
    override val noFriendsYetBody = "کد ۶ حرفی بالا را برای دوستانتان بفرستید یا کد آن‌ها را وارد کنید تا وضعیت آنلاینشان را ببینید و مستقیم به بازی دعوتشان کنید."
    override val removeFriendLabel = "حذف دوست"
    override val onlineCountFormat = "%1\$s آنلاین"
    override val roomChatTitle = "گفت‌وگوی اتاق"
    override val roomChatSubtitleFormat = "اتاق %1\$s · گفت‌وگوی زنده میز"
    override val roomChatPlaceholder = "پیامی برای اتاق بنویسید..."
    override val roomChatSendLabel = "ارسال پیام"
    override val roomChatEmptyTitle = "به میز سلام کنید"
    override val roomChatEmptyBody = "قبل از شروع سال ۱ با دوستانتان هماهنگ کنید یا هنگام معامله گفت‌وگو کنید."
    override val roomChatButtonLabel = "گفت‌وگو"
    override val roomChatQuickReady = "آماده‌ام!"
    override val roomChatQuickDeal = "معامله کنیم!"
    override val roomChatQuickStart = "آماده شروع"
    override val roomChatQuickGoodGame = "بازی عالی بود!"
    override val activeRoomBannerFormat = "اتاق فعال %1\$s (%2\$s/۵)"
    override val openRoomAndChatButton = "ورود به اتاق و چت"
    override val themeAutoLabel = "خودکار"
    override val themeLightLabel = "روشن"
    override val themeDarkLabel = "تیره"
    override val themeModeLabel = "ظاهر برنامه"
    override val themeToggleContentDescription = "تغییر حالت پوسته"
    override val recentMatchesButtonLabel = "تاریخچه بازی‌ها"
    override val recentMatchesTitle = "تاریخچه بازی‌های اخیر"
    override val recentMatchesSubtitle = "ذخیره‌شده روی این دستگاه — همیشه در دسترس حتی بدون اینترنت."
    override val offlineSavedBadge = "ذخیره آفلاین"
    override val cachedCloudBadge = "کش ابری"
    override val localTableBadge = "میز محلی"
    override val noRecentMatchesTitle = "هنوز بازی ثبت نشده است"
    override val noRecentMatchesBody = "یک بازی نوبتی، محلی نزدیک یا آنلاین را به پایان برسانید تا نتایج آن برای مشاهده آفلاین اینجا ذخیره شود."
    override val clearHistoryButton = "پاک کردن"
    override val careerBestCashLabel = "بهترین ثروت"
    override val matchHistoryCountFormat = "%1\$s ثبت‌شده"
    override val viewAllMatchesButton = "مشاهده همه"
    override val modeLabelPassAndPlay = "نوبتی"
    override val modeLabelNearbyLocal = "محلی نزدیک"
    override val modeLabelOnline = "آنلاین"
    override val nearbyLostConnectionTitle = "اتصال به میزبان قطع شد"
    override val nearbyReconnectingLabel = "در حال اتصال مجدد به میز..."
    override val nearbyReconnectBtn = "اتصال مجدد"
    override val signOutLabel = "خروج از حساب"
    override val guildPlayerFallback = "بازیکن گیلدهال"
    override val googleVerifiedLabel = "تأییدشده با گوگل"
    override val newBadgeLabel = "جدید"
    override val utcBadgeLabel = "جهانی"
    override val ptsUnit = "امتیاز"
    override val rankOfFormat = "#%1\$s از %2\$s"
    override val pickRankFormat = "انتخاب #%1\$s"
    override val tiedRankFormat = "مساوی %1\$s"
    override val botContentDesc = "ربات هوشمند"
    override val removePlayerContentDesc = "حذف بازیکن"
    override val expandToolsDrawerLabel = "باز کردن پنل ابزارها"
    override val showToolsLabel = "نمایش ابزارها"
    override val focusMapLabel = "تمرکز روی نقشه"
    override val clansSummaryLabel = "خاندان"
    override val tapTileToBuildHint = "برای ساخت لمس کنید"
    override val tapToLocateOnMapHint = "لمس برای نمایش روی نقشه"
    override val resetAllLabel = "برگشت همه"
    override val addFriendShortLabel = "دوست"
    override val addFriendContentDesc = "افزودن دوست"
    override val pendingShortLabel = "ارسال شد"
    override val viewProfileContentDesc = "مشاهده پروفایل"
    override val bluetoothSettingsLabel = "تنظیمات بلوتوث"
    override val wifiSettingsLabel = "تنظیمات وای‌فای"
    override val openAppPermissionsLabel = "باز کردن تنظیمات برنامه"
    override val nearbyMatchInProgressReconnect = "بازی در جریان است · لمس برای اتصال مجدد"
    override val nearbyReconnectCapsLabel = "اتصال مجدد"
    override val smartBotControlLabel = "کنترل ربات"
    override val restartMatchLabel = "شروع مجدد بازی"
    override val undoCountFormat = "برگشت (%1\$s/%2\$s)"
    override val leaveTableLocalResumableBody = "پیشرفت فعلی شما به‌صورت خودکار ذخیره می‌شود تا بعداً بتوانید بازی را ادامه دهید."
    override val botPilotingFamilyBody = "ربات هوشمند موقتاً جای شما بازی می‌کند"
    override val reclaimSeatLabel = "بازپس‌گیری"
    override val tapRejoinSeatHint = "برای بازپس‌گیری صندلی خود دوباره متصل شوید"
    override val searchingHostHint = "در حال یافتن میزبان..."
    override val matchMetricTerritoriesSuffix = "سرزمین"
    override val matchMetricVpSuffix = "امتیاز"
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }
