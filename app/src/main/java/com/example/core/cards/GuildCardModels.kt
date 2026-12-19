package com.example.core.cards

import androidx.compose.runtime.Immutable

/**
 * Shared playing-card suit, rank, special kind, and immutable card value primitives
 * used across GuildHall's parlor card games (Shelem, Hokm, Hearts, Haft Khabis).
 */
enum class GuildSuit(
    val id: String,
    val symbol: String,
    val nameEn: String,
    val nameFa: String,
) {
    CLUBS("C", "♣", "Clubs", "گشنیز"),
    DIAMONDS("D", "♦", "Diamonds", "خشت"),
    HEARTS("H", "♥", "Hearts", "دل"),
    SPADES("S", "♠", "Spades", "پیک"),
    ;

    val isRed: Boolean
        get() = this == DIAMONDS || this == HEARTS

    companion object {
        fun fromId(id: String?): GuildSuit? = entries.firstOrNull { it.id == id }
    }
}

enum class GuildRank(
    val id: String,
    val label: String,
    val strength: Int,
    val points: Int,
) {
    TWO("2", "2", 2, 0),
    THREE("3", "3", 3, 0),
    FOUR("4", "4", 4, 0),
    FIVE("5", "5", 5, 5),
    SIX("6", "6", 6, 0),
    SEVEN("7", "7", 7, 0),
    EIGHT("8", "8", 8, 0),
    NINE("9", "9", 9, 0),
    TEN("10", "10", 10, 10),
    JACK("J", "J", 11, 0),
    QUEEN("Q", "Q", 12, 0),
    KING("K", "K", 13, 0),
    ACE("A", "A", 14, 10),
    ;

    val nameEn: String
        get() = when (this) {
            JACK -> "Jack"
            QUEEN -> "Queen"
            KING -> "King"
            ACE -> "Ace"
            else -> label
        }

    val nameFa: String
        get() = when (this) {
            JACK -> "سرباز"
            QUEEN -> "بی‌بی"
            KING -> "شاه"
            ACE -> "تک"
            else -> label
        }

    companion object {
        fun fromId(id: String?): GuildRank? = entries.firstOrNull { it.id == id }
    }
}

enum class GuildCardKind {
    STANDARD,
    JOKER_BLACK,
    JOKER_RED,
    BARCODE,
}

@Immutable
data class GuildPlayingCard(
    val id: String,
    val kind: GuildCardKind,
    val suit: GuildSuit? = null,
    val rank: GuildRank? = null,
) {
    val isStandard: Boolean
        get() = kind == GuildCardKind.STANDARD

    val isSpecial: Boolean
        get() = !isStandard

    val points: Int
        get() = when (kind) {
            GuildCardKind.STANDARD -> rank?.points ?: 0
            GuildCardKind.JOKER_BLACK -> BLACK_JOKER_POINTS
            GuildCardKind.JOKER_RED -> RED_JOKER_POINTS
            GuildCardKind.BARCODE -> BARCODE_POINTS
        }

    val specialStrength: Int
        get() = when (kind) {
            GuildCardKind.BARCODE -> 300
            GuildCardKind.JOKER_RED -> 200
            GuildCardKind.JOKER_BLACK -> 100
            GuildCardKind.STANDARD -> 0
        }

    val normalStrength: Int
        get() = rank?.strength ?: 0

    val sortKey: Int
        get() = when (kind) {
            GuildCardKind.BARCODE -> 10_000
            GuildCardKind.JOKER_RED -> 9_000
            GuildCardKind.JOKER_BLACK -> 8_000
            GuildCardKind.STANDARD -> (suit?.ordinal ?: 0) * 1_000 + normalStrength * 10
        }

    val displayRankEn: String
        get() = when (kind) {
            GuildCardKind.BARCODE -> "BARCODE"
            GuildCardKind.JOKER_RED -> "JOKER"
            GuildCardKind.JOKER_BLACK -> "JOKER"
            GuildCardKind.STANDARD -> rank?.label ?: ""
        }

    val displayRankFa: String
        get() = when (kind) {
            GuildCardKind.BARCODE -> "بارکد"
            GuildCardKind.JOKER_RED -> "جوکر"
            GuildCardKind.JOKER_BLACK -> "جوکر"
            GuildCardKind.STANDARD -> rank?.nameFa ?: ""
        }

    val accessibilityLabelEn: String
        get() = when (kind) {
            GuildCardKind.BARCODE -> "Barcode, 25 points"
            GuildCardKind.JOKER_RED -> "Red joker, 20 points"
            GuildCardKind.JOKER_BLACK -> "Black joker, 15 points"
            GuildCardKind.STANDARD -> "${rank?.nameEn.orEmpty()} of ${suit?.nameEn.orEmpty()}"
        }

    val accessibilityLabelFa: String
        get() = when (kind) {
            GuildCardKind.BARCODE -> "بارکد، ۲۵ امتیاز"
            GuildCardKind.JOKER_RED -> "جوکر قرمز، ۲۰ امتیاز"
            GuildCardKind.JOKER_BLACK -> "جوکر سیاه، ۱۵ امتیاز"
            GuildCardKind.STANDARD -> "${rank?.nameFa.orEmpty()} ${suit?.nameFa.orEmpty()}"
        }

    companion object {
        const val BLACK_JOKER_POINTS = 15
        const val RED_JOKER_POINTS = 20
        const val BARCODE_POINTS = 25

        fun standard(suit: GuildSuit, rank: GuildRank): GuildPlayingCard =
            GuildPlayingCard(
                id = "${suit.id}${rank.id}",
                kind = GuildCardKind.STANDARD,
                suit = suit,
                rank = rank,
            )

        val JOKER_BLACK = GuildPlayingCard("JOKER_BLACK", GuildCardKind.JOKER_BLACK)
        val JOKER_RED = GuildPlayingCard("JOKER_RED", GuildCardKind.JOKER_RED)
        val BARCODE = GuildPlayingCard("BARCODE", GuildCardKind.BARCODE)

        fun fromId(id: String?): GuildPlayingCard? {
            if (id.isNullOrBlank()) return null
            when (id) {
                JOKER_BLACK.id -> return JOKER_BLACK
                JOKER_RED.id -> return JOKER_RED
                BARCODE.id -> return BARCODE
            }
            if (id.length < 2) return null
            val suit = GuildSuit.fromId(id.take(1)) ?: return null
            val rank = GuildRank.fromId(id.drop(1)) ?: return null
            return standard(suit, rank)
        }
    }
}
