package com.aucta.riffl.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aucta.riffl.R
import com.aucta.riffl.data.RecentFolder
import com.aucta.riffl.ui.common.Caption
import com.aucta.riffl.ui.common.PillButton
import com.aucta.riffl.ui.common.RifflHeader
import com.aucta.riffl.ui.common.ScreenPadding
import com.aucta.riffl.ui.theme.DisplaySerif
import com.aucta.riffl.ui.theme.Hairline
import com.aucta.riffl.ui.theme.Ink
import com.aucta.riffl.ui.theme.InkSoft
import com.aucta.riffl.ui.theme.KeepGreen
import com.aucta.riffl.ui.theme.Mono

data class SourcesActions(
    /** Null when there is nothing to go back to (first screen). */
    val onBack: (() -> Unit)? = null,
    val onSelect: (String) -> Unit = {},
    val onBrowse: () -> Unit = {},
    val onStart: (String) -> Unit = {},
)

@Composable
fun SourcesScreen(state: SourcesUiState, actions: SourcesActions) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.weight(1f).statusBarsPadding()) {
            RifflHeader {
                actions.onBack?.let { PillButton(stringResource(R.string.back), R.drawable.ic_arrow_back, it) }
            }
            LazyColumn(
                contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Caption(stringResource(R.string.sources_caption))
                    Text(stringResource(R.string.sources_title), style = MaterialTheme.typography.headlineMedium)
                    Text(stringResource(R.string.sources_subtitle), Modifier.padding(top = 6.dp, bottom = 12.dp), color = InkSoft)
                }
                items(state.folders, key = { it.path }) { folder ->
                    SourceCard(folder, folder.path == state.selected) { actions.onSelect(folder.path) }
                }
                item { BrowseCard(actions.onBrowse) }
            }
        }
        LibraryDock(stringResource(R.string.sources_start), enabled = state.selected != null) {
            state.selected?.let(actions.onStart)
        }
    }
}

@Composable
private fun SourceCard(folder: RecentFolder, selected: Boolean, onSelect: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) KeepGreen.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, if (selected) KeepGreen else Hairline),
    ) {
        Row(Modifier.padding(18.dp)) {
            Icon(painterResource(R.drawable.ic_folder), null, Modifier.size(24.dp), tint = Ink)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(folder.name, fontFamily = DisplaySerif, fontSize = 20.sp, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row {
                    Text(
                        folder.location,
                        Modifier.weight(1f, fill = false),
                        fontFamily = Mono,
                        fontSize = 13.sp,
                        color = InkSoft,
                        maxLines = 1,
                        overflow = TextOverflow.StartEllipsis,
                    )
                    folder.trackCount?.let {
                        Text(" — " + pluralStringResource(R.plurals.sources_track_count, it, it), fontSize = 13.sp, color = InkSoft, maxLines = 1)
                    }
                }
                if (selected) SelectedChip()
            }
        }
    }
}

@Composable
private fun SelectedChip() {
    Row(
        Modifier
            .padding(top = 12.dp)
            .background(KeepGreen.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_check), null, Modifier.size(14.dp), tint = Ink)
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.sources_selected), style = MaterialTheme.typography.bodySmall, color = Ink)
    }
}

@Composable
private fun BrowseCard(onBrowse: () -> Unit) {
    Surface(
        onClick = onBrowse,
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(
                    color = InkSoft.copy(alpha = 0.5f),
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))),
                    cornerRadius = CornerRadius(16.dp.toPx()),
                )
            },
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_add), null, Modifier.size(24.dp), tint = Ink)
            Spacer(Modifier.width(14.dp))
            Text(stringResource(R.string.sources_browse), fontFamily = DisplaySerif, fontSize = 20.sp, color = Ink)
        }
    }
}
