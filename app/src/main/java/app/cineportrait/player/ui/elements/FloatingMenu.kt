package app.cineportrait.player.ui.elements

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cineportrait.player.ui.theme.CineTheme

data class FloatingMenuAction(
    val label: String,
    val onClick: () -> Unit,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
    val selected: Boolean = false,
)

/**
 * ELEMENTS.md #10: the card lifts on long-press and a small rounded menu floats
 * near the finger. One component; [glass] changes material only, never layout.
 */
@Composable
fun CineFloatingMenu(
    glass: Boolean,
    position: Offset,
    actions: List<FloatingMenuAction>,
    onDismiss: () -> Unit,
) {
    val colors = CineTheme.colors
    val density = LocalDensity.current
    BackHandler(onBack = onDismiss)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val menuWidthPx = with(density) { 224.dp.toPx() }
        val menuHeightPx = with(density) { (actions.size * 48 + 16).dp.toPx() }
        val x = position.x.coerceIn(8f, (constraints.maxWidth - menuWidthPx - 8f).coerceAtLeast(8f))
        val y = position.y.coerceIn(8f, (constraints.maxHeight - menuHeightPx - 8f).coerceAtLeast(8f))
        Box(
            Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        ) {
            GlassSurface(
                glass = glass,
                modifier = Modifier
                    .offset { IntOffset(x.toInt(), y.toInt()) }
                    .width(224.dp),
                shape = RoundedCornerShape(18.dp),
                solidColor = colors.surface,
                glassTint = if (colors.isDark) Color(0xE81C1C1F) else Color(0xE8FFFFFF),
                borderColor = colors.border,
                shadowRadius = 16.dp,
            ) {
                Column(Modifier.padding(vertical = 8.dp)) {
                    actions.forEach { action ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = action.enabled) {
                                    action.onClick()
                                    onDismiss()
                                }
                                .background(
                                    if (action.selected) colors.accent.copy(alpha = 0.12f) else Color.Transparent,
                                )
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = action.label,
                                color = when {
                                    !action.enabled -> colors.secondaryText
                                    action.destructive -> Color(0xFFC62828)
                                    action.selected -> colors.accent
                                    else -> colors.onBackground
                                },
                                fontSize = 14.sp,
                                fontWeight = if (action.selected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        }
    }
}
