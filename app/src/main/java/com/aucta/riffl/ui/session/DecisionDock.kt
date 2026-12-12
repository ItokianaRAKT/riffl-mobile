package com.aucta.riffl.ui.session

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aucta.riffl.R
import com.aucta.riffl.data.Decision
import com.aucta.riffl.ui.common.ScreenPadding
import com.aucta.riffl.ui.theme.ArchiveGold
import com.aucta.riffl.ui.theme.DeleteRed
import com.aucta.riffl.ui.theme.Dock
import com.aucta.riffl.ui.theme.DockSurface
import com.aucta.riffl.ui.theme.DockText
import com.aucta.riffl.ui.theme.KeepGreen

/** How each decision looks; the arrow is also its swipe direction on the cover. */
enum class DecisionStyle(
    val decision: Decision,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    @param:DrawableRes val arrow: Int,
    val color: Color,
) {
    DELETE(Decision.DELETE, R.string.decision_delete, R.drawable.ic_delete, R.drawable.ic_arrow_back, DeleteRed),
    ARCHIVE(Decision.SKIP, R.string.decision_archive, R.drawable.ic_archive, R.drawable.ic_arrow_downward, ArchiveGold),
    KEEP(Decision.KEEP, R.string.decision_keep, R.drawable.ic_check, R.drawable.ic_arrow_forward, KeepGreen),
}

@Composable
fun DecisionDock(enabled: Boolean, onDecide: (Decision) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Dock)
            .navigationBarsPadding()
            .padding(horizontal = ScreenPadding, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DecisionStyle.entries.forEach { style ->
                DecisionButton(style, enabled, Modifier.weight(1f)) { onDecide(style.decision) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_info), null, Modifier.size(16.dp), tint = DockText)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.decision_note), color = DockText, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun DecisionButton(style: DecisionStyle, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    // Archive is the "set aside" choice: outlined like in the design, the two others filled.
    val outlined = style == DecisionStyle.ARCHIVE
    val content = if (outlined) style.color else Dock
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 76.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (outlined) DockSurface else style.color,
        contentColor = content,
        border = if (outlined) BorderStroke(1.dp, style.color.copy(alpha = 0.8f)) else null,
    ) {
        Column(Modifier.padding(14.dp)) {
            Row {
                Icon(painterResource(style.icon), null, Modifier.size(18.dp))
                Spacer(Modifier.weight(1f))
                Icon(painterResource(style.arrow), null, Modifier.size(18.dp))
            }
            Spacer(Modifier.size(12.dp))
            BasicText(
                stringResource(style.label).uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(color = content),
                maxLines = 1,
                // "ARCHIVE" must fit a third of a 360dp-wide phone.
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 14.sp),
            )
        }
    }
}
