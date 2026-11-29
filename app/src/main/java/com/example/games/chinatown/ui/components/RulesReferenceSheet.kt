package com.example.games.chinatown.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldContainer
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.ParchmentSurface
import com.example.games.chinatown.model.BusinessType

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RulesReferenceBottomSheet(
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = IvoryCardSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = strings.playerAidTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = LacquerRed,
            )
            Text(
                text = strings.playerAidIntro,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // 6 Phases
            Text(strings.sixAnnualPhasesHeader, style = MaterialTheme.typography.titleMedium)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ParchmentSurface,
                border = BorderStroke(1.dp, HairlineSepia),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    strings.phaseRules.forEach { (title, desc) ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(title, style = MaterialTheme.typography.labelLarge, color = LacquerRed)
                            Text("— $desc", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Official Payout Table
            Text(strings.annualPayoutsHeader, style = MaterialTheme.typography.titleMedium)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BurnishedGoldContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, BurnishedGold),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PayoutRow(
                        size = strings.sizeColHeader,
                        incomplete = strings.incompleteColHeader,
                        complete = strings.completeColHeader,
                        isHeader = true,
                    )
                    HorizontalDivider(color = BurnishedGold.copy(alpha = 0.4f))
                    PayoutRow(
                        size = "${strings.digits(1)} ${strings.plotsUnit}",
                        incomplete = strings.formatUsd(10_000),
                        complete = "—",
                    )
                    PayoutRow(
                        size = "${strings.digits(2)} ${strings.plotsUnit}",
                        incomplete = strings.formatUsd(20_000),
                        complete = "—",
                    )
                    PayoutRow(
                        size = "${strings.digits(3)} ${strings.plotsUnit}",
                        incomplete = strings.formatUsd(40_000),
                        complete = "${strings.formatUsd(50_000)} ★",
                    )
                    PayoutRow(
                        size = "${strings.digits(4)} ${strings.plotsUnit}",
                        incomplete = strings.formatUsd(60_000),
                        complete = "${strings.formatUsd(80_000)} ★",
                    )
                    PayoutRow(
                        size = "${strings.digits(5)} ${strings.plotsUnit}",
                        incomplete = strings.formatUsd(80_000),
                        complete = "${strings.formatUsd(110_000)} ★",
                    )
                    PayoutRow(
                        size = "${strings.digits(6)} ${strings.plotsUnit}",
                        incomplete = "—",
                        complete = "${strings.formatUsd(140_000)} ★",
                    )
                }
            }

            // 12 Business Types with bespoke emblems
            Text(strings.twelveBusinessTypesHeader, style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BusinessType.entries.forEach { biz ->
                    val bizColor = Color(biz.colorHex)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ParchmentSurface,
                        border = BorderStroke(1.dp, bizColor.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(bizColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                BusinessEmblemIcon(
                                    businessType = biz,
                                    tint = bizColor,
                                    size = 15.dp,
                                )
                            }
                            Text(
                                text = "${strings.businessName(biz)} (${strings.digits(biz.maxSize)})",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PayoutRow(size: String, incomplete: String, complete: String, isHeader: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = size,
            style = if (isHeader) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
            modifier = Modifier.weight(0.85f),
        )
        Text(
            text = incomplete,
            style = if (isHeader) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = complete,
            style = if (isHeader) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
            color = if (isHeader) MaterialTheme.colorScheme.onSurface else ImperialJade,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1.15f),
        )
    }
}
