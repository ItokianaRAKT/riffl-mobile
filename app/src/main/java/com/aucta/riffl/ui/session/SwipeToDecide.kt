package com.aucta.riffl.ui.session

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.aucta.riffl.ui.theme.Dock
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** Share of the card size a drag must travel to count as a decision. */
private const val THRESHOLD = 0.35f

/**
 * The decision a drag of [offset] on a card of [size] leans toward, following the dock arrows
 * (left = delete, right = keep, down = archive; up is none), and how close it is to counting (0..1).
 */
fun swipeLean(offset: Offset, size: IntSize): Pair<DecisionStyle?, Float> {
    if (size.width == 0 || size.height == 0) return null to 0f
    val x = offset.x / size.width
    val y = offset.y / size.height
    val style = when {
        abs(x) >= abs(y) && x < 0 -> DecisionStyle.DELETE
        abs(x) >= abs(y) && x > 0 -> DecisionStyle.KEEP
        y > abs(x) -> DecisionStyle.ARCHIVE
        else -> null
    }
    val travel = if (style == DecisionStyle.ARCHIVE) y else abs(x)
    return style to (travel / THRESHOLD).coerceIn(0f, 1f)
}

/** The decision a released drag counts as, or null when it did not go far enough. */
fun swipeDecision(offset: Offset, size: IntSize): DecisionStyle? =
    swipeLean(offset, size).let { (style, progress) -> style.takeIf { progress >= 1f } }

/**
 * Lets [content] be dragged toward a decision. The decision color and icon fade in as the drag
 * nears the threshold; releasing past it calls [onDecide], and the card springs back either way
 * (the next track replaces it once the backend has moved the file).
 */
@Composable
fun SwipeToDecide(
    key: Any,
    enabled: Boolean,
    onDecide: (DecisionStyle) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val offset = remember(key) { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var size by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier
            .onSizeChanged { size = it }
            .offset { IntOffset(offset.value.x.roundToInt(), offset.value.y.roundToInt()) }
            .graphicsLayer { rotationZ = offset.value.x / 60f }
            .pointerInput(key, enabled) {
                if (!enabled) return@pointerInput
                var total = Offset.Zero
                var armed: DecisionStyle? = null
                detectDragGestures(
                    onDragStart = { total = offset.value },
                    onDrag = { change, drag ->
                        change.consume()
                        total += drag
                        scope.launch { offset.snapTo(total) }
                        val now = swipeDecision(total, size)
                        if (now != null && now != armed) haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                        armed = now
                    },
                    onDragEnd = {
                        armed?.let(onDecide)
                        armed = null
                        scope.launch { offset.animateTo(Offset.Zero, spring(stiffness = Spring.StiffnessMediumLow)) }
                    },
                    onDragCancel = {
                        armed = null
                        scope.launch { offset.animateTo(Offset.Zero) }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
        val (style, progress) = swipeLean(offset.value, size)
        if (style != null) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = progress * 0.85f }
                    .background(style.color, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(style.icon), null, Modifier.size(64.dp), tint = Dock)
            }
        }
    }
}
