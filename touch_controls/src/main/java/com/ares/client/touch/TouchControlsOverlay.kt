package com.ares.client.touch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

enum class GameAction { MOVE_FORWARD, MOVE_BACK, MOVE_LEFT, MOVE_RIGHT, JUMP, SNEAK, INVENTORY, ATTACK, USE }

@Composable
fun TouchControlsOverlay(
    editMode: Boolean,
    sensitivity: Float,
    onActionEvent: (GameAction, Boolean) -> Unit,
    onLookDelta: (Float, Float) -> Unit
) {
    val neonGreen = Color(0xFF39FF88)
    val darkFill = Color(0x99101510)

    var jumpOffset by remember { mutableStateOf(IntOffset(820, 420)) }
    var sneakOffset by remember { mutableStateOf(IntOffset(700, 480)) }
    var invOffset by remember { mutableStateOf(IntOffset(450, 520)) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(sensitivity, editMode) {
                if (!editMode) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onLookDelta(dragAmount.x * sensitivity, dragAmount.y * sensitivity)
                    }
                }
            }
    ) {
        // Virtual Joystick (Bottom-Left)
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 36.dp, y = (-36).dp)
                .size(132.dp)
                .clip(CircleShape)
                .background(darkFill)
                .border(2.dp, neonGreen.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(neonGreen.copy(alpha = 0.35f))
            )
        }

        // Jump Button
        ControlPadButton(
            label = "JUMP",
            offset = jumpOffset,
            editMode = editMode,
            neonGreen = neonGreen,
            onDrag = { dx, dy -> jumpOffset = IntOffset(jumpOffset.x + dx.roundToInt(), jumpOffset.y + dy.roundToInt()) },
            onPressChanged = { onActionEvent(GameAction.JUMP, it) }
        )

        // Sneak Button
        ControlPadButton(
            label = "SNEAK",
            offset = sneakOffset,
            editMode = editMode,
            neonGreen = neonGreen,
            onDrag = { dx, dy -> sneakOffset = IntOffset(sneakOffset.x + dx.roundToInt(), sneakOffset.y + dy.roundToInt()) },
            onPressChanged = { onActionEvent(GameAction.SNEAK, it) }
        )

        // Inventory Button
        ControlPadButton(
            label = "INV",
            offset = invOffset,
            editMode = editMode,
            neonGreen = neonGreen,
            onDrag = { dx, dy -> invOffset = IntOffset(invOffset.x + dx.roundToInt(), invOffset.y + dy.roundToInt()) },
            onPressChanged = { onActionEvent(GameAction.INVENTORY, it) }
        )
    }
}

@Composable
private fun ControlPadButton(
    label: String,
    offset: IntOffset,
    editMode: Boolean,
    neonGreen: Color,
    onDrag: (Float, Float) -> Unit,
    onPressChanged: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .offset { offset }
            .size(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xAA101510))
            .border(1.5.dp, neonGreen.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
            .pointerInput(editMode) {
                if (editMode) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount.x, dragAmount.y)
                    }
                } else {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.any { it.pressed }
                            onPressChanged(pressed)
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
