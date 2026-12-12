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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aucta.riffl.R
import com.aucta.riffl.data.RecentFolder
import com.aucta.riffl.ui.common.Caption
import com.aucta.riffl.ui.common.PillButton
import com.aucta.riffl.ui.common.RifflHeader
import com.aucta.riffl.ui.common.ScreenPadding
import com.aucta.riffl.ui.common.errorMessage
import com.aucta.riffl.ui.theme.DisplaySerif
import com.aucta.riffl.ui.theme.Hairline
import com.aucta.riffl.ui.theme.Ink
import com.aucta.riffl.ui.theme.InkSoft
import com.aucta.riffl.ui.theme.KeepGreen
import com.aucta.riffl.ui.theme.Mono
import com.aucta.riffl.ui.theme.MonoLabel

data class SourcesActions(
    /** Null when there is nothing to go back to (first screen). */
    val onBack: (() -> Unit)? = null,
    val onSelect: (String) -> Unit = {},
    val onBrowse: () -> Unit = {},
    val onStart: (String) -> Unit = {},
    val onEditServer: () -> Unit = {},
    val onDismissServer: () -> Unit = {},
    val onConnect: (String) -> Unit = {},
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
                item { ServerRow(state.serverUrl, actions.onEditServer) }
            }
        }
        LibraryDock(stringResource(R.string.sources_start), enabled = state.selected != null) {
            state.selected?.let(actions.onStart)
        }
    }
    if (state.server != null) ServerSheet(state, actions)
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
                        folder.path,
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

@Composable
private fun ServerRow(serverUrl: String, onEdit: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.server_label).uppercase(), style = MonoLabel, color = InkSoft)
        Spacer(Modifier.width(10.dp))
        Text(serverUrl, Modifier.weight(1f), fontFamily = Mono, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        TextButton(onClick = onEdit) { Text(stringResource(R.string.server_change), color = Ink) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServerSheet(state: SourcesUiState, actions: SourcesActions) {
    val server = state.server ?: return
    var input by rememberSaveable { mutableStateOf(state.serverUrl) }
    val error = when {
        server.invalid -> stringResource(R.string.server_invalid)
        server.error != null -> errorMessage(server.error)
        else -> null
    }
    ModalBottomSheet(onDismissRequest = actions.onDismissServer, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.padding(horizontal = ScreenPadding).padding(bottom = ScreenPadding).imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.server_title), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.server_hint), color = InkSoft)
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.server_label)) },
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { actions.onConnect(input) }),
            )
            Button(
                onClick = { actions.onConnect(input) },
                enabled = !server.connecting,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ink),
            ) {
                if (server.connecting) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.server_connect))
                }
            }
        }
    }
}
