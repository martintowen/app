package com.aday.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class DrawerPosition {
    CLOSED,
    LEFT_OPEN,
    RIGHT_OPEN
}

@Composable
fun BiDirectionalDrawerLayout(
    drawerPosition: DrawerPosition,
    onDrawerPositionChange: (DrawerPosition) -> Unit,
    leftDrawerContent: @Composable () -> Unit,
    rightDrawerContent: @Composable () -> Unit,
    mainContent: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    BackHandler(enabled = drawerPosition != DrawerPosition.CLOSED) {
        onDrawerPositionChange(DrawerPosition.CLOSED)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val maxDrawerWidth = 304.dp
        val proportionalWidth = maxWidth * 0.78f
        val drawerWidth = if (proportionalWidth < maxDrawerWidth) proportionalWidth else maxDrawerWidth
        val drawerWidthPx = with(density) { drawerWidth.toPx() }

        val offsetX = remember { Animatable(0f) }

        LaunchedEffect(drawerPosition, drawerWidthPx) {
            val target = when (drawerPosition) {
                DrawerPosition.CLOSED -> 0f
                DrawerPosition.LEFT_OPEN -> drawerWidthPx
                DrawerPosition.RIGHT_OPEN -> -drawerWidthPx
            }
            offsetX.animateTo(target, animationSpec = tween(durationMillis = 220))
        }

        val dragModifier = Modifier.pointerInput(drawerWidthPx, drawerPosition) {
            detectHorizontalDragGestures(
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()
                    scope.launch {
                        val next = (offsetX.value + dragAmount).coerceIn(-drawerWidthPx, drawerWidthPx)
                        offsetX.snapTo(next)
                    }
                },
                onDragEnd = {
                    val current = offsetX.value
                    val openThreshold = drawerWidthPx * 0.28f
                    val closeThreshold = drawerWidthPx * 0.75f
                    val targetState = when (drawerPosition) {
                        DrawerPosition.CLOSED -> when {
                            current > openThreshold -> DrawerPosition.LEFT_OPEN
                            current < -openThreshold -> DrawerPosition.RIGHT_OPEN
                            else -> DrawerPosition.CLOSED
                        }
                        DrawerPosition.LEFT_OPEN -> {
                            if (current < closeThreshold) DrawerPosition.CLOSED else DrawerPosition.LEFT_OPEN
                        }
                        DrawerPosition.RIGHT_OPEN -> {
                            if (current > -closeThreshold) DrawerPosition.CLOSED else DrawerPosition.RIGHT_OPEN
                        }
                    }
                    onDrawerPositionChange(targetState)
                    scope.launch {
                        val targetOffset = when (targetState) {
                            DrawerPosition.CLOSED -> 0f
                            DrawerPosition.LEFT_OPEN -> drawerWidthPx
                            DrawerPosition.RIGHT_OPEN -> -drawerWidthPx
                        }
                        offsetX.animateTo(targetOffset, animationSpec = tween(durationMillis = 180))
                    }
                },
                onDragCancel = {
                    onDrawerPositionChange(DrawerPosition.CLOSED)
                    scope.launch {
                        offsetX.animateTo(0f, animationSpec = tween(durationMillis = 180))
                    }
                }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(dragModifier)
        ) {
            // Main window
            mainContent()

            // Dimming scrim when either drawer is visible
            val openFraction = (abs(offsetX.value) / drawerWidthPx).coerceIn(0f, 1f)
            if (openFraction > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f * openFraction))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            onDrawerPositionChange(DrawerPosition.CLOSED)
                        }
                )
            }

            // Left Drawer (slides in from left edge)
            if (offsetX.value > 0.5f || drawerPosition == DrawerPosition.LEFT_OPEN) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .width(drawerWidth)
                        .offset {
                            IntOffset((-drawerWidthPx + offsetX.value).roundToInt(), 0)
                        }
                ) {
                    leftDrawerContent()
                }
            }

            // Right Drawer (slides in from right edge)
            if (offsetX.value < -0.5f || drawerPosition == DrawerPosition.RIGHT_OPEN) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(drawerWidth)
                        .offset {
                            IntOffset((drawerWidthPx + offsetX.value).roundToInt(), 0)
                        }
                ) {
                    rightDrawerContent()
                }
            }
        }
    }
}
