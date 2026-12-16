package app.cineportrait.player.ui.elements

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.mutableStateOf
import app.cineportrait.player.ui.theme.CineTheme
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.roundToInt

/** Backdrop of the content behind floating glass elements. Provided by the host screen. */
val LocalGlassBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/**
 * The one material switch. Glass ON draws through Backdrop (blur, refraction where the
 * Android version supports it, edge highlight, soft shadow, translucent tint). Glass OFF
 * draws a solid/flat translucent surface with a 1dp border. Layout never changes.
 */
@Composable
fun glassSurfaceModifier(
    glass: Boolean,
    shape: Shape,
    solidColor: Color,
    glassTint: Color,
    borderColor: Color,
    shadowRadius: Dp = 14.dp,
    backdrop: Backdrop? = LocalGlassBackdrop.current,
): Modifier {
    val shapeStable = remember(shape) { shape }
    return if (glass && backdrop != null) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shapeStable },
            effects = {
                blur(14.dp.toPx())
                lens(10.dp.toPx(), 18.dp.toPx())
            },
            highlight = { Highlight.Default },
            shadow = { Shadow(radius = shadowRadius, color = Color.Black.copy(alpha = 0.16f)) },
            onDrawSurface = { drawRect(glassTint) },
        )
    } else {
        val fill = if (glass) glassTint else solidColor
        Modifier
            .shadow(shadowRadius, shapeStable, clip = false)
            .background(fill, shapeStable)
            .border(1.dp, borderColor, shapeStable)
    }
}

@Composable
fun GlassSurface(
    glass: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(50),
    solidColor: Color = CineTheme.colors.surface,
    glassTint: Color = CineTheme.colors.glassTint,
    borderColor: Color = CineTheme.colors.border,
    shadowRadius: Dp = 14.dp,
    backdrop: Backdrop? = LocalGlassBackdrop.current,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.then(
            glassSurfaceModifier(
                glass = glass,
                shape = shape,
                solidColor = solidColor,
                glassTint = glassTint,
                borderColor = borderColor,
                shadowRadius = shadowRadius,
                backdrop = backdrop,
            )
        ),
        content = content,
    )
}

/** Element 2: small floating pill button over the movie (icon + short label, white text). */
@Composable
fun GlassPillButton(
    glass: Boolean,
    icon: Painter,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassSurface(
        glass = glass,
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(50),
        solidColor = Color(0x99000000),
        glassTint = Color.Black.copy(alpha = 0.32f),
        borderColor = Color.White.copy(alpha = 0.22f),
        shadowRadius = 10.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp).align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painter = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

/**
 * Element 9 (secondary floating button): circular icon button.
 * [overMedia] true uses white icon on a dark/glass pill (player, sheets over video).
 */
@Composable
fun GlassCircleButton(
    glass: Boolean,
    icon: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    overMedia: Boolean = false,
) {
    val colors = CineTheme.colors
    val tint = if (overMedia) Color.White else colors.onBackground
    GlassSurface(
        glass = glass,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = CircleShape,
        solidColor = if (overMedia) Color(0x99000000) else colors.surface,
        glassTint = if (overMedia) Color.Black.copy(alpha = 0.32f) else colors.glassTint,
        borderColor = if (overMedia) Color.White.copy(alpha = 0.22f) else colors.border,
        shadowRadius = 8.dp,
    ) {
        Icon(
            painter = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size * 0.5f).align(Alignment.Center),
        )
    }
}

/** Element 9: primary action button. Teal pill, white text, both glass states. */
@Composable
fun CinePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CineTheme.colors
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(colors.accent, RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = colors.onAccent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Element 7: large rounded toggle. Teal when on, grey when off; glass-aware track. */
@Composable
fun CineToggle(
    glass: Boolean,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = CineTheme.colors
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 26.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 500f),
        label = "toggleThumb",
    )
    val shape = RoundedCornerShape(50)
    val trackModifier = if (glass) {
        Modifier
            .shadow(4.dp, shape, clip = false)
            .background(if (checked) colors.accent else colors.track, shape)
            .border(1.dp, if (checked) colors.accent else colors.border, shape)
    } else {
        Modifier
            .background(if (checked) colors.accent else colors.track, shape)
            .border(1.dp, if (checked) colors.accent else colors.border, shape)
    }
    Box(
        modifier = modifier
            .width(56.dp)
            .height(32.dp)
            .clip(shape)
            .then(trackModifier)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
            ) { onCheckedChange(!checked) },
    ) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = thumbOffset)
                .width(26.dp)
                .height(26.dp)
                .background(Color.White, CircleShape),
        )
    }
}

/** Element 8: slider (speed, delay, size, follow strength). */
@Composable
fun CineSlider(
    glass: Boolean,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CineTheme.colors
    var widthPx by remember { mutableIntStateOf(1) }
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .height(36.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(valueRange, widthPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onValueChange(valueRange.start + (down.position.x / widthPx).coerceIn(0f, 1f) * span)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        onValueChange(valueRange.start + (change.position.x / widthPx).coerceIn(0f, 1f) * span)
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
                color = colors.track.copy(alpha = if (glass) 0.85f else 1f),
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size(size.width, trackH),
                cornerRadius = radius,
            )
            drawRoundRect(
                color = colors.accent,
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size(size.width * fraction, trackH),
                cornerRadius = radius,
            )
            val thumbR = 9.dp.toPx()
            val cx = (size.width * fraction).coerceIn(thumbR, size.width - thumbR)
            drawCircle(Color.Black.copy(alpha = 0.18f), thumbR + 1.dp.toPx(), Offset(cx, cy))
            drawCircle(Color.White, thumbR, Offset(cx, cy))
            drawCircle(Color.Black.copy(alpha = 0.12f), thumbR, Offset(cx, cy), style = Stroke(1.dp.toPx()))
        }
    }
}

/**
 * Element 10: small badge floating on a thumbnail. It sits inside the screen content,
 * so it never samples the content backdrop (that would be circular). Glass ON uses a
 * frosted translucent pill with bright edge; OFF a flat dark translucent pill.
 */
@Composable
fun CineBadge(text: String, glass: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = if (glass) 0.38f else 0.55f), shape)
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (glass) 0.28f else 0.10f),
                shape = shape,
            ),
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

/** Element 12: confirmation pill toast. Auto-fades; no blocking alert. */
@Composable
fun CineToast(
    glass: Boolean,
    message: String,
    modifier: Modifier = Modifier,
    onFinished: () -> Unit,
) {
    LaunchedEffect(message) {
        kotlinx.coroutines.delay(2200)
        onFinished()
    }
    GlassSurface(
        glass = glass,
        modifier = modifier,
        shape = RoundedCornerShape(50),
        solidColor = Color(0xA6000000),
        glassTint = Color.Black.copy(alpha = 0.62f),
        borderColor = Color.White.copy(alpha = 0.22f),
        shadowRadius = 10.dp,
    ) {
        Text(
            text = message,
            color = Color.White,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
        )
    }
}

/** Element 14: slim progress line (continue watching, Reels progress). */
@Composable
fun CineProgressLine(
    fraction: Float,
    modifier: Modifier = Modifier,
    trackColor: Color = CineTheme.colors.track,
) {
    val f = fraction.coerceIn(0f, 1f)
    val colors = CineTheme.colors
    Canvas(modifier) {
        val h = size.height
        val r = CornerRadius(h / 2f)
        drawRoundRect(color = trackColor, cornerRadius = r)
        if (f > 0f) {
            drawRoundRect(
                color = colors.accent,
                topLeft = Offset.Zero,
                size = Size(size.width * f, h),
                cornerRadius = r,
            )
        }
    }
}
