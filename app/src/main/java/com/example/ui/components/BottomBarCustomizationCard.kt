package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BottomBarConfig

private fun tabIcon(id: String): ImageVector = when (id) {
    BottomBarConfig.TAB_VIDEOS -> Icons.Rounded.VideoLibrary
    BottomBarConfig.TAB_AUDIO -> Icons.Rounded.LibraryMusic
    BottomBarConfig.TAB_VAULT -> Icons.Rounded.Lock
    BottomBarConfig.TAB_SETTINGS -> Icons.Rounded.Settings
    else -> Icons.Rounded.VideoLibrary
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BottomBarCustomizationContent(
    currentTabs: List<String>,
    onTabsChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeTabs = BottomBarConfig.sanitize(currentTabs)
    val hiddenTabs = BottomBarConfig.ALL_TABS.filterNot { it in activeTabs }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Bottom Bar Tabs",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Reorder, remove, or add tabs. Settings stays reachable from the Home 3-dot menu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(
                onClick = { onTabsChange(BottomBarConfig.DEFAULT_TABS) },
                enabled = activeTabs != BottomBarConfig.DEFAULT_TABS,
                modifier = Modifier.testTag("bottom_bar_reset_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text("Reset")
            }
        }

        activeTabs.forEachIndexed { index, tabId ->
            val canMoveUp = index > 0
            val canMoveDown = index < activeTabs.lastIndex
            val canRemove = activeTabs.size > 1
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bottom_bar_row_$tabId"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = tabIcon(tabId),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = BottomBarConfig.labelOf(tabId),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { onTabsChange(BottomBarConfig.moveTab(activeTabs, tabId, -1)) },
                        enabled = canMoveUp,
                        modifier = Modifier.testTag("bottom_bar_move_up_$tabId"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = "Move ${BottomBarConfig.labelOf(tabId)} up",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = { onTabsChange(BottomBarConfig.moveTab(activeTabs, tabId, 1)) },
                        enabled = canMoveDown,
                        modifier = Modifier.testTag("bottom_bar_move_down_$tabId"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = "Move ${BottomBarConfig.labelOf(tabId)} down",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = { onTabsChange(BottomBarConfig.removeTab(activeTabs, tabId)) },
                        enabled = canRemove,
                        modifier = Modifier.testTag("bottom_bar_remove_$tabId"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove ${BottomBarConfig.labelOf(tabId)} tab",
                            tint = if (canRemove) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        if (hiddenTabs.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Add Hidden Tabs",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                hiddenTabs.forEach { tabId ->
                    AssistChip(
                        onClick = { onTabsChange(BottomBarConfig.addTab(activeTabs, tabId)) },
                        label = { Text(BottomBarConfig.labelOf(tabId)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        modifier = Modifier.testTag("bottom_bar_add_$tabId"),
                    )
                }
            }
        }
    }
}
