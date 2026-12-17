package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * The target's side of the formal Request action.
 *
 * A request never names a hidden hand card: the asked player chooses what to give (or declines).
 * Equipped cards are public and are listed with the survivor carrying them. Per the rulebook, the
 * given card is revealed and immediately played by the requester: equip cards attach directly,
 * playable cards resolve right away and go to the waste pile, and it never enters a hand or the
 * active Crisis.
 */
private data class DowCardRequestSelection(
    val itemId: String,
    val fromSurvivorId: String?,
)

@Composable
fun DowCardRequestDialog(
    requesterName: String,
    locationName: String,
    targetPlayer: DowPlayerState,
    strings: DowStrings,
    onGive: (itemId: String, fromSurvivorId: String?) -> Unit,
    onDecline: () -> Unit,
) {
    var selectedChoice by remember(targetPlayer.id, requesterName, locationName) {
        mutableStateOf<DowCardRequestSelection?>(null)
    }
    val equippedEntries = targetPlayer.livingSurvivors().flatMap { survivor ->
        survivor.equippedItemIds.map { survivor.instanceId to it }
    }

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDecline,
        dismissOnBackPress = true,
        dismissOnClickOutside = false,
        applySafeDrawingPadding = false,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.66f))
                .testTag("dow_card_request_overlay"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("dow_card_request_dialog"),
                shape = RoundedCornerShape(20.dp),
                color = DeadOfWinterPalette.SnowdriftPaper,
                border = BorderStroke(2.dp, BurnishedGold),
                shadowElevation = 18.dp,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = strings.t("Card request", "درخواست کارت"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = DeadOfWinterPalette.WeatheredInk,
                    )
                    Text(
                        text = strings.t(
                            "$requesterName has a survivor at $locationName and asks you for a card. Choose one card from your hand or equipped gear, or decline.",
                            "$requesterName در $locationName بازمانده دارد و از شما یک کارت می‌خواهد. یک کارت از دست یا تجهیزات انتخاب کنید یا رد کنید.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = DeadOfWinterPalette.WeatheredInk,
                        modifier = Modifier.testTag("dow_card_request_requester"),
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BurnishedGold.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dow_card_request_rule_notice"),
                    ) {
                        Text(
                            text = strings.t(
                                "Rulebook: the chosen card is revealed and played immediately by the requester. Equip cards attach at once; other cards resolve now and go to the waste pile. It never enters their hand and cannot be added to the Crisis.",
                                "طبق قوانین: کارت انتخابی بلافاصله رو شده و توسط درخواست‌کننده بازی می‌شود. کارت تجهیزات فوراً نصب می‌شود؛ سایر کارت‌ها همان لحظه اجرا و به زباله‌دان می‌روند. کارت وارد دست او نمی‌شود و نمی‌تواند به بحران اضافه شود.",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = DeadOfWinterPalette.WeatheredInk,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 330.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (targetPlayer.hand.isNotEmpty()) {
                            Text(
                                text = strings.t("Your hand", "دست شما"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = DeadOfWinterPalette.WeatheredInkMuted,
                            )
                            targetPlayer.hand.forEach { itemId ->
                                val item = DowContent.itemById(itemId) ?: return@forEach
                                val name = if (strings.isPersian) item.nameFa else item.name
                                val choice = DowCardRequestSelection(itemId = itemId, fromSurvivorId = null)
                                DowCardRequestRow(
                                    name = name,
                                    detail = (if (strings.isPersian) item.textFa else item.text)
                                        .ifBlank { if (strings.isPersian) item.equipTextFa else item.equipText },
                                    selected = selectedChoice == choice,
                                    modifier = Modifier.testTag("dow_request_give_$itemId"),
                                    onClick = {
                                        selectedChoice = if (selectedChoice == choice) null else choice
                                    },
                                )
                            }
                        }
                        if (equippedEntries.isNotEmpty()) {
                            Text(
                                text = strings.t("Equipped gear", "تجهیزات همراه"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = DeadOfWinterPalette.WeatheredInkMuted,
                            )
                            equippedEntries.forEach { (survivorId, itemId) ->
                                val item = DowContent.itemById(itemId) ?: return@forEach
                                val name = if (strings.isPersian) item.nameFa else item.name
                                val holder = targetPlayer.survivorById(survivorId)
                                    ?.let { DowContent.survivorById(it.cardId) }
                                    ?.let { if (strings.isPersian) it.nameFa else it.name }
                                    .orEmpty()
                                val choice = DowCardRequestSelection(itemId = itemId, fromSurvivorId = survivorId)
                                DowCardRequestRow(
                                    name = name,
                                    detail = strings.t(
                                        "Equipped by $holder",
                                        "تجهیز‌شده روی $holder",
                                    ),
                                    selected = selectedChoice == choice,
                                    modifier = Modifier.testTag("dow_request_give_equipped_${survivorId}_$itemId"),
                                    onClick = {
                                        selectedChoice = if (selectedChoice == choice) null else choice
                                    },
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDecline,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("dow_request_decline"),
                        ) {
                            Text(strings.t("Decline", "رد درخواست"))
                        }
                        Button(
                            onClick = { selectedChoice?.let { onGive(it.itemId, it.fromSurvivorId) } },
                            enabled = selectedChoice != null,
                            colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("dow_request_give_confirm"),
                        ) {
                            Text(if (selectedChoice == null) strings.t("Give card", "دادن کارت") else strings.t("Give & play now", "دادن و بازی فوری"), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DowCardRequestRow(
    name: String,
    detail: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (selected) {
            BurnishedGold.copy(alpha = 0.18f)
        } else {
            DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (selected) 1.8.dp else 0.8.dp,
            color = if (selected) BurnishedGold else DeadOfWinterPalette.SnowdriftPaperEdge,
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = DeadOfWinterPalette.WeatheredInk,
            )
            if (detail.isNotBlank()) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = DeadOfWinterPalette.WeatheredInkMuted,
                    maxLines = 2,
                )
            }
        }
    }
}
