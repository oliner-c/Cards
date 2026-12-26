package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class SpeedDialAction(
    val label: String,
    val icon: ImageVector,
    val testTag: String,
    val isPrimary: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Full-screen scrim overlay + animated Wabi-Sabi FAB Speed Dial.
 * Place inside a root Box alongside the screen's Scaffold so the scrim covers content cleanly.
 */
@Composable
fun WabiFabSpeedDialOverlay(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    fabLabel: String,
    closeContentDescription: String,
    fabTestTag: String,
    actions: List<SpeedDialAction>,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = expanded) {
        onExpandedChange(false)
    }

    val iconRotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "speed_dial_icon_rotation"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Translucent scrim backdrop when expanded
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
            exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onExpandedChange(false) }
                    )
            )
        }

        // Bottom-end Speed Dial stack
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            actions.forEachIndexed { index, action ->
                val reverseOrder = actions.lastIndex - index
                AnimatedVisibility(
                    visible = expanded,
                    enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)) +
                        scaleIn(
                            initialScale = 0.8f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        ) +
                        slideInVertically(
                            initialOffsetY = { (reverseOrder + 1) * (it / 2) },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        ),
                    exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessHigh)) +
                        scaleOut(targetScale = 0.82f) +
                        slideOutVertically(targetOffsetY = { it / 2 })
                ) {
                    SpeedDialRow(
                        action = action,
                        onSelect = {
                            onExpandedChange(false)
                            action.onClick()
                        }
                    )
                }
            }

            ExtendedFloatingActionButton(
                onClick = { onExpandedChange(!expanded) },
                expanded = !expanded,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = if (expanded) closeContentDescription else fabLabel,
                        modifier = Modifier.rotate(iconRotation)
                    )
                },
                text = { Text(fabLabel) },
                containerColor = if (expanded) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.primary
                },
                contentColor = if (expanded) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onPrimary
                },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag(fabTestTag)
            )
        }
    }
}

@Composable
private fun SpeedDialRow(
    action: SpeedDialAction,
    onSelect: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            onClick = onSelect,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp,
            tonalElevation = 2.dp,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("${action.testTag}_label")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }

        FloatingActionButton(
            onClick = onSelect,
            shape = RoundedCornerShape(16.dp),
            containerColor = if (action.isPrimary) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            contentColor = if (action.isPrimary) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 3.dp,
                pressedElevation = 5.dp
            ),
            modifier = Modifier
                .size(48.dp)
                .testTag(action.testTag)
        ) {
            Icon(
                imageVector = action.icon,
                contentDescription = action.label,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
