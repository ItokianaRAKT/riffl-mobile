package com.aucta.riffl.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.aucta.riffl.R
import com.aucta.riffl.domain.Track
import com.aucta.riffl.ui.common.ScreenPadding
import com.aucta.riffl.ui.common.errorMessage
import com.aucta.riffl.ui.theme.Ink
import com.aucta.riffl.ui.theme.InkSoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTrackSheet(
    track: Track,
    editor: EditorState,
    onSave: (title: String, artist: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by rememberSaveable(track.path) { mutableStateOf(track.title) }
    var artist by rememberSaveable(track.path) { mutableStateOf(track.artist.orEmpty()) }
    val titleError = when {
        editor.titleMissing -> stringResource(R.string.edit_title_required)
        editor.error != null -> errorMessage(editor.error)
        else -> null
    }
    ModalBottomSheet(
        onDismissRequest = { if (!editor.saving) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            Modifier.padding(horizontal = ScreenPadding).padding(bottom = ScreenPadding).imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.edit_title), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.edit_note), color = InkSoft)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.edit_title_label)) },
                singleLine = true,
                isError = titleError != null,
                supportingText = titleError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            )
            OutlinedTextField(
                value = artist,
                onValueChange = { artist = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.edit_artist_label)) },
                singleLine = true,
                supportingText = { Text(stringResource(R.string.edit_artist_hint)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSave(title, artist) }),
            )
            Button(
                onClick = { onSave(title, artist) },
                enabled = !editor.saving,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ink),
            ) {
                if (editor.saving) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.edit_save))
                }
            }
        }
    }
}
