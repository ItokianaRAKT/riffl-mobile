package com.aucta.riffl.ui.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aucta.riffl.R
import com.aucta.riffl.data.Decision
import com.aucta.riffl.domain.ReviewSession
import com.aucta.riffl.ui.common.Caption
import com.aucta.riffl.ui.common.ScreenPadding
import com.aucta.riffl.ui.theme.ArchiveGold
import com.aucta.riffl.ui.theme.DeleteRed
import com.aucta.riffl.ui.theme.Hairline
import com.aucta.riffl.ui.theme.Ink
import com.aucta.riffl.ui.theme.InkSoft
import com.aucta.riffl.ui.theme.KeepGreen
import com.aucta.riffl.ui.theme.Mono

@Composable
fun SummaryContent(session: ReviewSession, busy: Boolean, canUndo: Boolean, actions: SessionActions) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        SessionHeader(actions.onLibrary)
        Column(Modifier.padding(horizontal = ScreenPadding)) {
            Caption(stringResource(R.string.summary_caption))
            Text(stringResource(R.string.summary_title), style = MaterialTheme.typography.displayMedium)
            Text(
                pluralStringResource(R.plurals.summary_total, session.tracks.size, session.tracks.size),
                Modifier.padding(top = 8.dp, bottom = 24.dp),
                color = InkSoft,
            )
            CountRow(stringResource(R.string.summary_kept), session.count(Decision.KEEP), KeepGreen)
            CountRow(stringResource(R.string.summary_archived), session.count(Decision.SKIP), ArchiveGold)
            CountRow(stringResource(R.string.summary_deleted), session.count(Decision.DELETE), DeleteRed)
            Text(stringResource(R.string.summary_note), Modifier.padding(vertical = 24.dp), color = InkSoft)
            Button(
                onClick = actions.onFinish,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ink),
            ) { Text(stringResource(R.string.summary_other_folder).uppercase(), style = MaterialTheme.typography.labelLarge) }
            OutlinedButton(
                onClick = actions.onUndo,
                enabled = !busy && canUndo,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).heightIn(min = 56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink),
            ) {
                Icon(painterResource(R.drawable.ic_undo), null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.session_undo))
            }
        }
    }
}

@Composable
private fun CountRow(label: String, count: Int, color: Color) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Spacer(Modifier.width(14.dp))
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(count.toString(), fontFamily = Mono, fontSize = 22.sp, color = Ink)
    }
    HorizontalDivider(color = Hairline)
}
