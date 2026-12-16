package app.cineportrait.player.ui.elements

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import app.cineportrait.player.ui.theme.CineTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Element 3: large centre play/pause circle. Glass ON = glass circle; OFF = dark solid circle. */
@Composable
fun PlayPauseButton(
    glass: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassSurface(
        glass = glass,
        modifier = modifier
            .size(68.dp)
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = if (isPlaying) "Pause" else "Play" },
        shape = RoundedCornerShape(50),
        solidColor = Color(0x99000000),
        glassTint = Color.Black.copy(alpha = 0.32f),
        borderColor = Color.White.copy(alpha = 0.24f),
        shadowRadius = 14.dp,
    ) {
        Canvas(Modifier.size(28.dp).align(Alignment.Center)) {
            val color = Color.White
            if (isPlaying) {
                val barW = size.width * 0.26f
                val gap = size.width * 0.16f
                drawRoundRect(
                    color = color,
                    topLeft = Offset((size.width - (2 * barW + gap)) / 2f, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(barW / 2f),
                )
                drawRoundRect(
                    color = color,
                    topLeft = Offset((size.width - (2 * barW + gap)) / 2f + barW + gap, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(barW / 2f),
                )
            } else {
                val path = Path().apply {
                    moveTo(size.width * 0.16f, 0f)
                    lineTo(size.width, size.height / 2f)
                    lineTo(size.width * 0.16f, size.height)
                    close()
                }
                drawPath(path, color)
            }
        }
    }
}

/**
 * Element 4: thick rounded seek bar with large thumb. Tap or drag to seek.
 * Glass ON uses a translucent track; OFF a plain translucent track. Same layout.
 */
@Composable
fun CineSeekBar(
    glass: Boolean,
    positionMs: Long,
    durationMs: Long,
    onSeekPreview: (Long) -> Unit = {},
    onSeekFinished: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CineTheme.colors
    var widthPx by remember { mutableIntStateOf(1) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val safeDuration = durationMs.coerceAtLeast(1L)
    val shownFraction = dragFraction ?: (positionMs.toFloat() / safeDuration).coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .height(36.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(safeDuration) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    dragFraction = (down.position.x / widthPx).coerceIn(0f, 1f)
                    onSeekPreview((dragFraction!! * safeDuration).toLong())
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            dragFraction?.let { onSeekFinished((it * safeDuration).toLong()) }
                            dragFraction = null
                            break
                        }
                        dragFraction = (change.position.x / widthPx).coerceIn(0f, 1f)
                        onSeekPreview((dragFraction!! * safeDuration).toLong())
                        change.consume()
                    }
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val trackH = 6.dp.toPx()
            val radius = CornerRadius(trackH / 2f)
            drawRoundRect(
                color = Color.White.copy(alpha = if (glass) 0.32f else 0.28f),
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size(size.width, trackH),
                cornerRadius = radius,
            )
            drawRoundRect(
                color = colors.accent,
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size(size.width * shownFraction, trackH),
                cornerRadius = radius,
            )
            val thumbR = if (dragFraction != null) 10.dp.toPx() else 8.dp.toPx()
            val cx = (size.width * shownFraction).coerceIn(thumbR, size.width - thumbR)
            drawCircle(Color.Black.copy(alpha = 0.25f), thumbR + 1.dp.toPx(), Offset(cx, cy))
            drawCircle(Color.White, thumbR, Offset(cx, cy))
        }
    }
}

/** Element 5: vertical slim pill at the screen edge while swiping volume or brightness. */
@Composable
fun EdgeIndicator(
    glass: Boolean,
    fraction: Float,
    icon: Painter,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = CineTheme.colors
    val f = fraction.coerceIn(0f, 1f)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GlassSurface(
            glass = glass,
            modifier = Modifier.width(36.dp).height(150.dp),
            shape = RoundedCornerShape(50),
            solidColor = Color(0x99000000),
            glassTint = Color.Black.copy(alpha = 0.36f),
            borderColor = Color.White.copy(alpha = 0.22f),
            shadowRadius = 8.dp,
        ) {
            Box(Modifier.fillMaxSize().padding(6.dp), contentAlignment = Alignment.BottomCenter) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(f)
                        .background(colors.accent, RoundedCornerShape(50)),
                )
            }
            Icon(
                painter = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(16.dp).align(Alignment.TopCenter).padding(top = 0.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color.White, fontSize = 12.sp)
    }
}

/**
 * Element 6: bottom sheet. Slide-up with spring motion, 28dp top corners, drag handle,
 * tap outside or drag down to dismiss. Movie keeps playing behind the dimmed scrim.
 */
@Composable
fun CineBottomSheet(
    glass: Boolean,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CineTheme.colors
    val scope = rememberCoroutineScope()
    val offsetY = remember { Animatable(500f) }
    LaunchedEffect(Unit) {
        offsetY.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 420f))
    }
    BackHandler(onBack = onDismiss)
    Box(Modifier.fillMaxSize().zIndex(20f)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.38f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
        )
        val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        GlassSurface(
            glass = glass,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .offset { IntOffset(0, offsetY.value.roundToInt()) }
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        scope.launch { offsetY.snapTo((offsetY.value + delta).coerceAtLeast(0f)) }
                    },
                    onDragStopped = { velocity ->
                        if (offsetY.value > 160f || velocity > 900f) onDismiss()
                        else scope.launch { offsetY.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 420f)) }
                    },
                ),
            shape = sheetShape,
            solidColor = colors.surface,
            glassTint = if (colors.isDark) Color(0xE01C1C1F) else Color(0xE0FFFFFF),
            borderColor = colors.border,
            shadowRadius = 24.dp,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = 10.dp, bottom = 20.dp),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .background(colors.secondaryText.copy(alpha = 0.4f), RoundedCornerShape(2.dp)),
                )
                Spacer(Modifier.height(14.dp))
                content()
            }
        }
    }
}

/** Kept for future sheet rows: selected option row (teal-tinted background + check). */
@Composable
fun SheetOptionRow(
    selected: Boolean,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = CineTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) colors.accent.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.onBackground, fontSize = 15.sp)
            if (subtitle != null) {
                Text(subtitle, color = colors.secondaryText, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }
        if (trailing != null) {
            trailing()
        } else if (selected) {
            Text("✓", color = colors.accent, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        }
    }
}

/** Kept for sheet headers. */
@Composable
fun SheetTitle(text: String) {
    Text(
        text = text,
        color = CineTheme.colors.onBackground,
        fontSize = 18.sp,
        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Suppress("unused")
private fun strokeStyle() = Stroke(1f)
