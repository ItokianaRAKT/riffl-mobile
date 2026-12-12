package com.aucta.riffl.ui.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.aucta.riffl.R
import com.aucta.riffl.domain.Track
import com.aucta.riffl.ui.common.ScreenPadding
import com.aucta.riffl.ui.theme.Accent
import com.aucta.riffl.ui.theme.Hairline
import com.aucta.riffl.ui.theme.Ink
import com.aucta.riffl.ui.theme.InkSoft
import com.aucta.riffl.ui.theme.Mono
import com.aucta.riffl.ui.theme.MonoLabel
import com.aucta.riffl.ui.theme.TrackInactive

private const val SEEK_STEP_MS = 15_000L
const val COVER_TAG = "cover"

/** Cover, track info and transport. [compact] trades the flexible cover height for a fixed one (scrolling parent). */
@Composable
fun ColumnScope.NowPlaying(
    track: Track,
    coverUrl: String?,
    playback: PlaybackState,
    actions: SessionActions,
    compact: Boolean,
    busy: Boolean,
) {
    BoxWithConstraints(
        (if (compact) Modifier.padding(vertical = 8.dp) else Modifier.weight(1f)).fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        // A square of ~2/3 of the width as in the design, shrinking when height runs out.
        val side = if (compact) 200.dp else minOf(maxWidth * 0.72f, maxHeight)
        SwipeToDecide(
            track.path,
            enabled = !busy,
            onDecide = { actions.onDecide(it.decision) },
            modifier = Modifier.testTag(COVER_TAG),
        ) {
            Cover(coverUrl, Modifier.size(side))
        }
    }
    Column(Modifier.padding(horizontal = ScreenPadding).padding(top = 16.dp, bottom = 12.dp)) {
        TrackInfo(track, actions.onEdit)
        Spacer(Modifier.height(8.dp))
        Progress(playback, actions.onSeekTo)
        Transport(playback, actions)
    }
}

@Composable
private fun Cover(url: String?, modifier: Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(6.dp)).background(TrackInactive),
        contentAlignment = Alignment.Center,
    ) {
        // Placeholder shows through while loading and when the file has no embedded art (404 NO_COVER).
        Icon(painterResource(R.drawable.ic_music_note), null, Modifier.size(56.dp), tint = Ink.copy(alpha = 0.35f))
        AsyncImage(url, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

@Composable
private fun TrackInfo(track: Track, onEdit: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.session_now_playing).uppercase(), Modifier.weight(1f), style = MonoLabel, color = InkSoft)
        IconButton(onClick = onEdit, Modifier.size(40.dp)) {
            Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.edit_open), Modifier.size(18.dp), tint = InkSoft)
        }
    }
    Text(
        track.title,
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.edit_open), onClick = onEdit)
            .basicMarquee(),
        style = MaterialTheme.typography.displayMedium,
        color = Ink,
        maxLines = 1,
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            track.artist ?: stringResource(R.string.session_unknown_artist),
            Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(Modifier.padding(horizontal = 10.dp).width(1.dp).height(16.dp).background(Hairline))
        Text(
            // Last folder is usually the album; root-level files show their format instead.
            track.folder.substringAfterLast('/').substringAfterLast('\\').ifEmpty { track.extension.uppercase() },
            Modifier.weight(1f, fill = false),
            color = InkSoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Progress(playback: PlaybackState, onSeekTo: (Long) -> Unit) {
    val duration = playback.durationMs.coerceAtLeast(0)
    val slider = remember { SliderState() }
    // While the thumb is dragged, the drag position wins over the polled playback position.
    var dragging by remember { mutableStateOf(false) }
    if (!dragging) slider.value = if (duration > 0) (playback.positionMs.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val seekLabel = stringResource(R.string.session_seek)
    Slider(
        state = slider,
        onValueChange = {
            dragging = true
            slider.value = it
        },
        onValueChangeFinished = {
            onSeekTo((slider.value * duration).toLong())
            dragging = false
        },
        enabled = duration > 0,
        modifier = Modifier.fillMaxWidth().height(32.dp).semantics { contentDescription = seekLabel },
        thumb = { Box(Modifier.size(12.dp).background(Accent, CircleShape)) },
        track = {
            SliderDefaults.Track(
                sliderState = it,
                modifier = Modifier.height(3.dp),
                colors = SliderDefaults.colors(
                    activeTrackColor = Accent,
                    inactiveTrackColor = TrackInactive,
                    disabledActiveTrackColor = TrackInactive,
                    disabledInactiveTrackColor = TrackInactive,
                ),
                drawStopIndicator = null,
                thumbTrackGapSize = 0.dp,
            )
        },
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(formatTime(if (dragging) (slider.value * duration).toLong() else playback.positionMs), fontFamily = Mono, color = InkSoft)
        Text(formatTime(duration), fontFamily = Mono, color = InkSoft)
    }
    if (playback.error) {
        Text(stringResource(R.string.session_playback_error), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun Transport(playback: PlaybackState, actions: SessionActions) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { actions.onSeekBy(-SEEK_STEP_MS) }) {
            Icon(painterResource(R.drawable.ic_skip_previous), stringResource(R.string.session_back_15), tint = Ink)
        }
        Surface(
            onClick = actions.onTogglePlayback,
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, Hairline),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painterResource(if (playback.isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                    stringResource(if (playback.isPlaying) R.string.session_pause else R.string.session_play),
                    tint = Ink,
                )
            }
        }
        IconButton(onClick = { actions.onSeekBy(SEEK_STEP_MS) }) {
            Icon(painterResource(R.drawable.ic_skip_next), stringResource(R.string.session_forward_15), tint = Ink)
        }
    }
}

fun formatTime(ms: Long): String {
    val seconds = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
