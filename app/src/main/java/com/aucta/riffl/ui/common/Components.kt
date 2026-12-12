package com.aucta.riffl.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aucta.riffl.R
import com.aucta.riffl.data.ApiException
import com.aucta.riffl.data.StorageException
import com.aucta.riffl.ui.theme.Accent
import com.aucta.riffl.ui.theme.DisplaySerif
import com.aucta.riffl.ui.theme.Hairline
import com.aucta.riffl.ui.theme.Ink
import com.aucta.riffl.ui.theme.InkSoft
import com.aucta.riffl.ui.theme.MonoLabel

val ScreenPadding = 24.dp

@Composable
fun RifflLogo(modifier: Modifier = Modifier) {
    Text(
        text = buildAnnotatedString {
            append("Riff")
            withStyle(SpanStyle(color = Accent)) { append("l") }
            append(".")
        },
        modifier = modifier.semantics { heading() },
        fontFamily = DisplaySerif,
        fontStyle = FontStyle.Italic,
        fontSize = 36.sp,
        color = Ink,
    )
}

/** Logo on the left, one pill action on the right, hairline underneath. */
@Composable
fun RifflHeader(action: @Composable () -> Unit) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RifflLogo()
            action()
        }
        HorizontalDivider(Modifier.padding(horizontal = ScreenPadding), color = Hairline)
    }
}

@Composable
fun PillButton(
    text: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        border = BorderStroke(1.dp, Hairline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink),
        contentPadding = PaddingValues(horizontal = 18.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** "● SESSION DE TRI ........ trailing" caption row. */
@Composable
fun Caption(text: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).background(Accent, CircleShape))
        Spacer(Modifier.width(10.dp))
        Text(text.uppercase(), style = MonoLabel, color = InkSoft, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** User-facing text for a backend failure, keyed on the backend's stable error codes. */
@Composable
fun errorMessage(error: ApiException): String = when (error.code) {
    ApiException.NETWORK_ERROR -> stringResource(R.string.error_network)
    "PATH_NOT_FOUND" -> stringResource(R.string.error_path_not_found)
    "PATH_NOT_ACCESSIBLE" -> stringResource(R.string.error_path_not_accessible)
    "FILE_NOT_FOUND" -> stringResource(R.string.error_file_not_found)
    "NOTHING_TO_UNDO" -> stringResource(R.string.error_nothing_to_undo)
    "TITLE_MISSING", "TITLE_INVALID" -> stringResource(R.string.error_title_invalid)
    "TITLE_TOO_LONG" -> stringResource(R.string.error_title_too_long)
    "NAME_CONFLICT" -> stringResource(R.string.error_name_conflict)
    "TRACK_ALREADY_SORTED" -> stringResource(R.string.error_already_sorted)
    "TAG_WRITE_FAILED" -> stringResource(R.string.error_tag_write)
    else -> error.message.orEmpty()
}

/** User-facing text for a storage failure, keyed on [StorageException.code]. */
@Composable
fun errorMessage(error: StorageException): String = when (error.code) {
    StorageException.PATH_NOT_ACCESSIBLE -> stringResource(R.string.error_path_not_accessible)
    StorageException.FILE_NOT_FOUND -> stringResource(R.string.error_file_not_found)
    StorageException.NAME_CONFLICT -> stringResource(R.string.error_name_conflict)
    StorageException.MOVE_FAILED -> stringResource(R.string.error_move_failed)
    StorageException.TITLE_MISSING, StorageException.TITLE_INVALID -> stringResource(R.string.error_title_invalid)
    StorageException.TITLE_TOO_LONG -> stringResource(R.string.error_title_too_long)
    StorageException.TAG_WRITE_FAILED -> stringResource(R.string.error_tag_write)
    StorageException.RENAME_FAILED -> stringResource(R.string.error_rename_failed)
    else -> error.message.orEmpty()
}
