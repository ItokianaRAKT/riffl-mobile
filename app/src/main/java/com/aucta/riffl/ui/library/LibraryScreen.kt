package com.aucta.riffl.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aucta.riffl.R
import com.aucta.riffl.data.DirectoryEntry
import com.aucta.riffl.ui.common.Caption
import com.aucta.riffl.ui.common.PillButton
import com.aucta.riffl.ui.common.RifflHeader
import com.aucta.riffl.ui.common.ScreenPadding
import com.aucta.riffl.ui.common.errorMessage
import com.aucta.riffl.ui.theme.Accent
import com.aucta.riffl.ui.theme.Dock
import com.aucta.riffl.ui.theme.DockSurface
import com.aucta.riffl.ui.theme.DockText
import com.aucta.riffl.ui.theme.Hairline
import com.aucta.riffl.ui.theme.Ink
import com.aucta.riffl.ui.theme.InkSoft
import com.aucta.riffl.ui.theme.Mono

@Composable
fun LibraryScreen(
    state: LibraryUiState,
    onOpen: (String?) -> Unit,
    onRetry: () -> Unit,
    onEditServer: () -> Unit,
    onDismissServer: () -> Unit,
    onConnect: (String) -> Unit,
    onStart: (String) -> Unit,
) {
    val listing = state.listing
    BackHandler(enabled = listing?.parent != null) { onOpen(listing?.parent) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.weight(1f).statusBarsPadding()) {
            RifflHeader {
                PillButton(state.serverUrl, R.drawable.ic_edit, onEditServer, Modifier.padding(start = 16.dp))
            }
            Column(Modifier.padding(horizontal = ScreenPadding)) {
                Caption(stringResource(R.string.library_caption))
                Text(stringResource(R.string.library_title), style = MaterialTheme.typography.headlineMedium)
                PathRow(listing?.path, canGoUp = listing?.parent != null) { onOpen(listing?.parent) }
            }
            HorizontalDivider(color = Hairline)
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    state.loading -> CircularProgressIndicator(color = Accent)
                    state.error != null -> ErrorPane(errorMessage(state.error), onRetry, onEditServer)
                    listing != null && listing.directories.isEmpty() -> Text(
                        stringResource(R.string.library_empty),
                        color = InkSoft,
                    )
                    listing != null -> LazyColumn(Modifier.fillMaxSize()) {
                        items(listing.directories, key = { it.path }) { FolderRow(it) { onOpen(it.path) } }
                    }
                }
            }
        }
        StartDock(enabled = listing != null && !state.loading) { listing?.let { onStart(it.path) } }
    }

    if (state.server != null) {
        ServerSheet(state, onDismissServer, onConnect)
    }
}

@Composable
private fun PathRow(path: String?, canGoUp: Boolean, onUp: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            path.orEmpty(),
            Modifier.weight(1f),
            fontFamily = Mono,
            color = InkSoft,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.StartEllipsis,
        )
        IconButton(onClick = onUp, enabled = canGoUp) {
            Icon(painterResource(R.drawable.ic_arrow_upward), stringResource(R.string.library_up))
        }
    }
}

@Composable
private fun FolderRow(entry: DirectoryEntry, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = ScreenPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_folder), contentDescription = null, tint = Accent)
        Spacer(Modifier.width(16.dp))
        Text(entry.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    HorizontalDivider(Modifier.padding(start = ScreenPadding + 40.dp), color = Hairline)
}

@Composable
private fun ErrorPane(message: String, onRetry: () -> Unit, onEditServer: () -> Unit) {
    Column(
        Modifier.padding(ScreenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(message, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.error)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onEditServer,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink),
            ) { Text(stringResource(R.string.server_label)) }
            Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = Ink)) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}

@Composable
private fun StartDock(enabled: Boolean, onStart: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Dock)
            .navigationBarsPadding()
            .padding(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Button(
            onClick = onStart,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Accent,
                contentColor = Dock,
                disabledContainerColor = DockSurface,
                disabledContentColor = DockText.copy(alpha = 0.6f),
            ),
        ) {
            Text(stringResource(R.string.library_start).uppercase(), style = MaterialTheme.typography.labelLarge)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_info), null, Modifier.size(16.dp), tint = DockText)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.library_note), color = DockText, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServerSheet(state: LibraryUiState, onDismiss: () -> Unit, onConnect: (String) -> Unit) {
    val server = state.server ?: return
    var input by rememberSaveable { mutableStateOf(state.serverUrl) }
    val error = when {
        server.invalid -> stringResource(R.string.server_invalid)
        server.error != null -> errorMessage(server.error)
        else -> null
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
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
                keyboardActions = KeyboardActions(onGo = { onConnect(input) }),
            )
            Button(
                onClick = { onConnect(input) },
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
