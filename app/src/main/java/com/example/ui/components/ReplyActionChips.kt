package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalNexColors

private data class QuickAction(val label: String, val prompt: String)

private val FOLLOW_UPS_AR = listOf(
    QuickAction("اشرح أكثر", "اشرح لي ذلك بتفصيل أكثر."),
    QuickAction("أعطني مثالاً", "أعطني مثالاً عملياً يوضح ذلك."),
    QuickAction("اختصر", "اختصر ما سبق في نقاط قليلة ومركزة."),
    QuickAction("ما الخطوة التالية؟", "ما الخطوة التالية التي تنصحني بها؟")
)

private val REWRITES_AR = listOf(
    QuickAction("أقصر", "أعد صياغة ردك السابق بشكل أقصر مع الإبقاء على الفكرة الأساسية."),
    QuickAction("أبسط", "أعد شرح ردك السابق بلغة أبسط كأنك تشرحه لمبتدئ."),
    QuickAction("أعمق", "أعد ردك السابق بتحليل أعمق وتفصيل أكثر."),
    QuickAction("بالفصحى", "أعد كتابة ردك السابق بالعربية الفصحى الرصينة."),
    QuickAction("كجدول", "حوّل ردك السابق إلى جدول منظم إن كان ذلك مناسباً."),
    QuickAction("كخطوات", "حوّل ردك السابق إلى خطوات مرقمة وواضحة.")
)

private val FOLLOW_UPS_EN = listOf(
    QuickAction("Explain more", "Explain that in more detail."),
    QuickAction("Give an example", "Give me a practical example that illustrates this."),
    QuickAction("Summarize", "Summarize the above in a few focused points."),
    QuickAction("Next step?", "What is the next step you would recommend?")
)

private val REWRITES_EN = listOf(
    QuickAction("Shorter", "Rewrite your previous answer to be shorter while keeping the core idea."),
    QuickAction("Simpler", "Explain your previous answer in simpler language, as if for a beginner."),
    QuickAction("Deeper", "Redo your previous answer with deeper analysis and more detail."),
    QuickAction("As a table", "Turn your previous answer into a well-organized table if appropriate."),
    QuickAction("As steps", "Turn your previous answer into clear numbered steps.")
)

/**
 * One-tap follow-up and rewrite actions shown under the latest assistant reply.
 * Labels follow the language of the reply (Arabic vs. everything else).
 */
@Composable
fun ReplyActionChips(
    replyText: String,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val nexColors = LocalNexColors.current
    val arabic = remember(replyText) { replyText.any { it in '\u0600'..'\u06FF' } }
    val followUps = if (arabic) FOLLOW_UPS_AR else FOLLOW_UPS_EN
    val rewrites = if (arabic) REWRITES_AR else REWRITES_EN
    val followScroll = rememberScrollState()
    val rewriteScroll = rememberScrollState()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (arabic) "تابع الحديث" else "Continue",
            style = MaterialTheme.typography.labelSmall,
            color = nexColors.textSecondary
        )
        Row(
            modifier = Modifier.horizontalScroll(followScroll),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            followUps.forEach { action ->
                ActionChip(label = action.label, onClick = { onPick(action.prompt) })
            }
        }
        Text(
            text = if (arabic) "أعد صياغة الرد" else "Rewrite the reply",
            style = MaterialTheme.typography.labelSmall,
            color = nexColors.textSecondary
        )
        Row(
            modifier = Modifier.horizontalScroll(rewriteScroll),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rewrites.forEach { action ->
                ActionChip(label = action.label, onClick = { onPick(action.prompt) })
            }
        }
    }
}

@Composable
private fun ActionChip(label: String, onClick: () -> Unit) {
    val nexColors = LocalNexColors.current
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = nexColors.textPrimary,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, nexColors.glassBorderSubtle, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    )
}
