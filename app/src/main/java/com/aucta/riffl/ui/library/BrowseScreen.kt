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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import com.aucta.riffl.ui.theme.Hairline
import com.aucta.riffl.ui.theme.Ink
import com.aucta.riffl.ui.theme.InkSoft
import com.aucta.riffl.ui.theme.Mono

@Composable
fun BrowseScreen(
    state: BrowseUiState,
    onOpen: (String?) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onChoose: (String) -> Unit,
) {
    val listing = state.listing
    // System back walks up the folder tree before leaving the screen.
    BackHandler(enabled = listing?.parent != null) { onOpen(listing?.parent) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.weight(1f).statusBarsPadding()) {
            RifflHeader { PillButton(stringResource(R.string.back), R.drawable.ic_arrow_back, onBack) }
            Column(Modifier.padding(horizontal = ScreenPadding)) {
                Caption(stringResource(R.string.browse_caption))
                Text(stringResource(R.string.browse_title), style = MaterialTheme.typography.headlineMedium)
                PathRow(listing?.path, canGoUp = listing?.parent != null) { onOpen(listing?.parent) }
            }
            HorizontalDivider(color = Hairline)
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    state.loading -> CircularProgressIndicator(color = Accent)
                    state.error != null -> ErrorPane(errorMessage(state.error), onRetry)
                    listing != null && listing.directories.isEmpty() -> Text(stringResource(R.string.browse_empty), color = InkSoft)
                    listing != null -> LazyColumn(Modifier.fillMaxSize()) {
                        items(listing.directories, key = { it.path }) { FolderRow(it) { onOpen(it.path) } }
                    }
                }
            }
        }
        LibraryDock(stringResource(R.string.browse_choose), enabled = listing != null && !state.loading) {
            listing?.let { onChoose(it.path) }
        }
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
            Icon(painterResource(R.drawable.ic_arrow_upward), stringResource(R.string.browse_up))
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
        Icon(painterResource(R.drawable.ic_folder), contentDescription = null, tint = Ink)
        Spacer(Modifier.width(16.dp))
        Text(entry.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    HorizontalDivider(Modifier.padding(start = ScreenPadding + 40.dp), color = Hairline)
}

@Composable
private fun ErrorPane(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.padding(ScreenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(message, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.error)
        Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = Ink)) {
            Text(stringResource(R.string.retry))
        }
    }
}
