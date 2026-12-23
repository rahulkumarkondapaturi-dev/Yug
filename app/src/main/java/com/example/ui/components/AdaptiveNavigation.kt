package com.example.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.StudioTab
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletContainer
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextSecondary

private fun StudioTab.icon(selected: Boolean): ImageVector = when (this) {
    StudioTab.STUDIO -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
    StudioTab.STORYBOARD -> if (selected) Icons.Rounded.MovieFilter else Icons.Outlined.MovieFilter
    StudioTab.SUBTITLES -> if (selected) Icons.Rounded.Subtitles else Icons.Outlined.Subtitles
    StudioTab.LIBRARY -> if (selected) Icons.Rounded.FolderCopy else Icons.Outlined.FolderCopy
    StudioTab.EXPORT -> if (selected) Icons.Rounded.RocketLaunch else Icons.Outlined.RocketLaunch
}

@Composable
fun StudioBottomBar(
    activeTab: StudioTab,
    onSelectTab: (StudioTab) -> Unit,
) {
    NavigationBar(
        containerColor = ObsidianSurface,
        tonalElevation = 4.dp,
        windowInsets = WindowInsets.navigationBars,
    ) {
        StudioTab.entries.forEach { tab ->
            val selected = tab == activeTab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                icon = {
                    Icon(
                        imageVector = tab.icon(selected),
                        contentDescription = tab.label,
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = Color.White,
                    indicatorColor = ElectricVioletContainer,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                ),
            )
        }
    }
}

@Composable
fun StudioNavRail(
    activeTab: StudioTab,
    onSelectTab: (StudioTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationRail(
        modifier = modifier,
        containerColor = ObsidianSurface,
    ) {
        StudioTab.entries.forEach { tab ->
            val selected = tab == activeTab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                icon = {
                    Icon(
                        imageVector = tab.icon(selected),
                        contentDescription = tab.label,
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = Color.White,
                    indicatorColor = ElectricVioletContainer,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                ),
            )
        }
    }
}
