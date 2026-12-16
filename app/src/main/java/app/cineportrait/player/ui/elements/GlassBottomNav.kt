package app.cineportrait.player.ui.elements

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cineportrait.player.R
import app.cineportrait.player.ui.theme.CineTheme

enum class CineTab(val label: String, @DrawableRes val icon: Int) {
    HOME("Home", R.drawable.ic_tab_home),
    MOVIES("Movies", R.drawable.ic_tab_movies),
    REELS("Reels", R.drawable.ic_tab_reels),
    FOLDERS("Folders", R.drawable.ic_tab_folders),
}

/**
 * Element 1: floating pill bottom navigation (Home · Movies · Reels · Folders).
 * Glass ON: glass pill with a soft highlight bubble that slides between tabs.
 * Glass OFF: solid pill, same layout. Selected tab is teal in both states.
 */
@Composable
fun GlassBottomNav(
    glass: Boolean,
    selected: CineTab,
    onSelect: (CineTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CineTheme.colors
    val tabs = CineTab.entries
    val selectedIndex = tabs.indexOf(selected)
    BoxWithConstraints(modifier.fillMaxWidth().height(68.dp)) {
        val innerWidth = maxWidth - 12.dp
        val tabWidth = innerWidth / tabs.size
        val indicatorOffset by animateDpAsState(
            targetValue = tabWidth * selectedIndex,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f),
            label = "navHighlightBubble",
        )
        GlassSurface(
            glass = glass,
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(50),
            solidColor = colors.surface,
            glassTint = colors.glassTint,
            borderColor = colors.border,
            shadowRadius = 18.dp,
        ) {
            Box(Modifier.fillMaxSize().padding(6.dp)) {
                Box(
                    Modifier
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .background(
                            if (glass) colors.accent.copy(alpha = 0.16f) else colors.accent.copy(alpha = 0.12f),
                            RoundedCornerShape(50),
                        ),
                )
                Row(Modifier.fillMaxSize()) {
                    tabs.forEach { tab ->
                        val isSelected = tab == selected
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .selectable(
                                    selected = isSelected,
                                    onClick = { onSelect(tab) },
                                    role = Role.Tab,
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                painter = painterResource(tab.icon),
                                contentDescription = null,
                                tint = if (isSelected) colors.accent else colors.secondaryText,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) colors.accent else colors.secondaryText,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
