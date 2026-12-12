package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.games.deadofwinter.model.DowColonyReport
import com.example.games.deadofwinter.ui.DowStrings

/** An acknowledgement per resolved colony step keeps the next round behind the ledger. */
@Composable
fun DowColonyWalkthrough(report: DowColonyReport, strings: DowStrings, step: Int, onStepChanged: (Int) -> Unit, onDismiss: () -> Unit) {
    val titles = listOf(
        strings.t("Food", "غذا"), strings.t("Waste", "زباله"),
        strings.t("Crisis", "بحران"), strings.t("Zombie arrivals", "ورود زامبی‌ها"),
        strings.t("Main objective", "هدف اصلی"), strings.t("Round tracker", "نشانگر دور"),
    )
    val details = listOf(
        if (report.starved) strings.t(
            "Needed ${strings.number(report.foodRequired)}, available ${strings.number(report.foodAvailableBefore)}. Starvation: −${strings.number(report.starvationMoraleLost)} morale.",
            "نیاز ${strings.number(report.foodRequired)}، موجودی ${strings.number(report.foodAvailableBefore)}. گرسنگی: −${strings.number(report.starvationMoraleLost)} روحیه.",
        ) else strings.t("Paid ${strings.number(report.foodPaid)} food for ${strings.number(report.mouthsToFeed)} survivors.", "${strings.number(report.foodPaid)} غذا برای ${strings.number(report.mouthsToFeed)} بازمانده مصرف شد."),
        strings.t("Waste penalty: −${strings.number(report.wasteMoraleLost)} morale.", "جریمه زباله: −${strings.number(report.wasteMoraleLost)} روحیه."),
        if (report.frames.firstOrNull()?.currentCrisisId == null) strings.t("No active crisis to resolve.", "بحران فعالی برای حل وجود ندارد.")
        else strings.t("${if (report.crisisPrevented) "Prevented" else "Failed"} · ${strings.number(report.crisisPoints)} points · Morale ${strings.number(report.crisisMoraleDelta)}",
            "${if (report.crisisPrevented) "مهار شد" else "شکست خورد"} · ${strings.number(report.crisisPoints)} امتیاز · روحیه ${strings.number(report.crisisMoraleDelta)}"),
        strings.t("${strings.number(report.zombiesAdded)} zombies added. ${strings.number(report.survivorsLost)} survivors lost during the colony phase.",
            "${strings.number(report.zombiesAdded)} زامبی اضافه شد. ${strings.number(report.survivorsLost)} بازمانده در مرحله کلنی از دست رفت."),
        if (report.objectiveCompleted) strings.t("Main objective completed.", "هدف اصلی کامل شد.")
        else strings.t("Main objective remains incomplete.", "هدف اصلی هنوز کامل نشده است."),
        if (report.roundAdvanced) strings.t("Round advanced. Pass the first-player token and reveal the next crisis.", "دور پیش رفت. نشان بازیکن اول منتقل و بحران بعدی آشکار می‌شود.")
        else strings.t("The colony phase has ended. Review the final results.", "مرحله کلنی پایان یافت. نتیجه نهایی را بررسی کنید."),
    )
    val last = (report.completedSteps - 1).coerceIn(0, titles.lastIndex)
    AlertDialog(
        onDismissRequest = {},
        title = { Text(strings.t("Colony phase · ${strings.digit(step + 1)}/${strings.digit(last + 1)}", "مرحله کلنی · ${strings.digit(step + 1)}/${strings.digit(last + 1)}")) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState()).testTag("dow_colony_walkthrough"), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                LinearProgressIndicator(progress = { (step + 1f) / (last + 1f) }, modifier = Modifier.fillMaxWidth())
                AnimatedContent(targetState = step, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "colony_step") { shown ->
                    Column(Modifier.heightIn(min = 128.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(titles[shown], style = MaterialTheme.typography.titleLarge)
                        Text(details[shown], style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (step < last) onStepChanged(step + 1) else onDismiss() }, modifier = Modifier.heightIn(min = 48.dp).testTag("dow_colony_next_step")) {
                Text(if (step < last) strings.t("Next step", "مرحله بعد") else strings.t("Continue", "ادامه"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp).testTag("dow_colony_skip")) {
                Text(strings.t("Skip report", "رد کردن گزارش"))
            }
        },
    )
}
