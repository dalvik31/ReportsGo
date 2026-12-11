package com.epacheco.reports.compose_reformat.general_components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Una acción que se revela al deslizar la tarjeta a la izquierda. */
data class SwipeAction(
    val label: String,
    val icon: ImageVector,
    val backgroundColor: Color,
    val onClick: () -> Unit
)

/**
 * Swipe a la izquierda que revela acciones sin descartar la tarjeta,
 * como el swipeActions de iOS. SwipeToDismissBox no sirve aquí porque
 * al no confirmar el dismiss la tarjeta regresa y las acciones no se
 * pueden tocar; por eso el arrastre se maneja con offset propio.
 *
 * El contenido debe ser opaco (las tarjetas ya lo son) para tapar las
 * acciones cuando está cerrado. Clic y long clic del contenido se
 * conservan: el detector solo consume arrastres horizontales.
 */
@Composable
fun SwipeRevealActions(
    actions: List<SwipeAction>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    actionWidth: Dp = 72.dp,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val actionsWidthPx = with(density) { (actionWidth * actions.size).toPx() }
    var isOpen by remember(actions.size) { mutableStateOf(false) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val targetOffset = when {
        !enabled -> 0f
        isDragging -> dragOffsetPx
        isOpen -> -actionsWidthPx
        else -> 0f
    }
    val animatedOffset by animateFloatAsState(
        targetValue = targetOffset,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "swipeRevealOffset"
    )
    // 0 cerrado, 1 abierto: las acciones entran/salen suaves con el arrastre.
    val revealFraction = if (actionsWidthPx == 0f) 0f
    else (-animatedOffset / actionsWidthPx).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxWidth()) {
        // Acciones detrás, pegadas a la derecha. Solo se dibujan cuando
        // la tarjeta se está moviendo o quedó abierta: la tarjeta es
        // semitransparente y si no, se ven a través de ella cerrada.
        if (animatedOffset < -1f) Row(
            modifier = Modifier
                .matchParentSize()
                .padding(vertical = 8.dp, horizontal = 8.dp)
                .alpha(revealFraction)
                .scale(0.92f + 0.08f * revealFraction),
            horizontalArrangement = Arrangement.End
        ) {
            actions.forEach { action ->
                Column(
                    modifier = Modifier
                        .width(actionWidth)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(action.backgroundColor)
                            .clickable(enabled = enabled && isOpen) {
                                isOpen = false
                                action.onClick()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = action.label,
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = action.label,
                        color = MaterialTheme.colorScheme.onBackground,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .pointerInput(enabled, actionsWidthPx) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = {
                            isDragging = true
                            dragOffsetPx = if (isOpen) -actionsWidthPx else 0f
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragOffsetPx = (dragOffsetPx + dragAmount)
                                .coerceIn(-actionsWidthPx, 0f)
                        },
                        onDragEnd = {
                            isOpen = dragOffsetPx < -actionsWidthPx / 2
                            isDragging = false
                        },
                        onDragCancel = {
                            isDragging = false
                        }
                    )
                }
        ) {
            content()
        }
    }
}
