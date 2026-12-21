package com.example.games.shelem.ui.theme

import androidx.compose.runtime.Immutable
import com.example.core.cards.GuildCardCosmetics
import com.example.core.cards.GuildDeckSkin
import com.example.core.cards.GuildTableTheme

typealias ShelemDeckSkin = GuildDeckSkin
typealias ShelemTableTheme = GuildTableTheme
typealias ShelemCosmetics = GuildCardCosmetics

@Immutable
data class ShelemDealEvent(
    val token: String,
    val seatCount: Int,
    val dealerSeat: Int,
    val startSeat: Int,
    val cardsPerPlayer: Int,
    val widowSize: Int,
)
