package app.cineportrait.player.ui.elements

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

/**
 * Shared card gesture: tap opens, long-press returns the finger position in root
 * coordinates so the floating menu appears near the card that was pressed.
 * Used by Movies, Home and Folders.
 */
@Composable
fun Modifier.cardClickAndLongPress(
    onClick: () -> Unit,
    onLongPress: (Offset) -> Unit,
): Modifier {
    val origin = remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { origin.value = it.positionInRoot() }
        .pointerInput(Unit) {
            detectTapGestures(
                onTap = { onClick() },
                onLongPress = { offset -> onLongPress(origin.value + offset) },
            )
        }
        .semantics { role = Role.Button }
}
