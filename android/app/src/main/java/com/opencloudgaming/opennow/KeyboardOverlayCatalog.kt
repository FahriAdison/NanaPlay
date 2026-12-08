package com.opencloudgaming.opennow

import android.view.KeyEvent
import java.util.UUID

internal data class KeyboardButtonOption(
    val actionId: String,
    val capLabel: String,
    val keyCode: Int? = null,
    val mouseButton: Int? = null,
)

internal val keyboardButtonOptions: List<KeyboardButtonOption> = buildList {
    add(KeyboardButtonOption("mouse_left", "LMB", mouseButton = 1))
    add(KeyboardButtonOption("mouse_right", "RMB", mouseButton = 3))
    add(KeyboardButtonOption("mouse_middle", "MMB", mouseButton = 2))
    add(KeyboardButtonOption("space", "Space", keyCode = KeyEvent.KEYCODE_SPACE))
    add(KeyboardButtonOption("shift_left", "Shift", keyCode = KeyEvent.KEYCODE_SHIFT_LEFT))
    add(KeyboardButtonOption("ctrl_left", "Ctrl", keyCode = KeyEvent.KEYCODE_CTRL_LEFT))
    add(KeyboardButtonOption("alt_left", "Alt", keyCode = KeyEvent.KEYCODE_ALT_LEFT))
    add(KeyboardButtonOption("escape", "Esc", keyCode = KeyEvent.KEYCODE_ESCAPE))
    add(KeyboardButtonOption("tab", "Tab", keyCode = KeyEvent.KEYCODE_TAB))
    add(KeyboardButtonOption("enter", "Enter", keyCode = KeyEvent.KEYCODE_ENTER))
    add(KeyboardButtonOption("arrow_up", "Up", keyCode = KeyEvent.KEYCODE_DPAD_UP))
    add(KeyboardButtonOption("arrow_down", "Down", keyCode = KeyEvent.KEYCODE_DPAD_DOWN))
    add(KeyboardButtonOption("arrow_left", "Left", keyCode = KeyEvent.KEYCODE_DPAD_LEFT))
    add(KeyboardButtonOption("arrow_right", "Right", keyCode = KeyEvent.KEYCODE_DPAD_RIGHT))
    for (index in 0..25) {
        val letter = 'a' + index
        add(KeyboardButtonOption("letter_$letter", letter.uppercase(), keyCode = KeyEvent.KEYCODE_A + index))
    }
    for (digit in 0..9) {
        add(KeyboardButtonOption("digit_$digit", digit.toString(), keyCode = KeyEvent.KEYCODE_0 + digit))
    }
}

private val keyboardButtonOptionsById: Map<String, KeyboardButtonOption> =
    keyboardButtonOptions.associateBy { it.actionId }

internal fun keyboardButtonOption(actionId: String): KeyboardButtonOption? =
    keyboardButtonOptionsById[actionId]

internal fun defaultKeyboardOverlayButtons(): List<KeyboardOverlayButton> = listOf(
    KeyboardOverlayButton(id = "default_lmb", actionId = "mouse_left", layoutIndex = 0),
    KeyboardOverlayButton(id = "default_rmb", actionId = "mouse_right", layoutIndex = 1),
    KeyboardOverlayButton(id = "default_space", actionId = "space", layoutIndex = 2),
    KeyboardOverlayButton(id = "default_shift", actionId = "shift_left", layoutIndex = 3),
    KeyboardOverlayButton(id = "default_ctrl", actionId = "ctrl_left", layoutIndex = 4),
    KeyboardOverlayButton(id = "default_e", actionId = "letter_e", layoutIndex = 5),
    KeyboardOverlayButton(id = "default_r", actionId = "letter_r", layoutIndex = 6),
)

internal fun newKeyboardOverlayButton(actionId: String): KeyboardOverlayButton? {
    if (keyboardButtonOption(actionId) == null) return null
    return KeyboardOverlayButton(id = UUID.randomUUID().toString(), actionId = actionId)
}

internal fun normalizeKeyboardOverlayButtons(buttons: List<KeyboardOverlayButton>): List<KeyboardOverlayButton> {
    val valid = buttons.asSequence()
        .filter { it.id.isNotBlank() && keyboardButtonOption(it.actionId) != null }
        .distinctBy { it.id }
        .take(MAX_KEYBOARD_OVERLAY_BUTTONS)
        .toList()
    val usedSlots = valid.mapNotNull { button -> button.layoutIndex.takeIf { it >= 0 } }.toMutableSet()
    var nextSlot = 0
    return valid.map { button ->
        val slot = if (button.layoutIndex >= 0) {
            button.layoutIndex
        } else {
            while (nextSlot in usedSlots) nextSlot++
            usedSlots += nextSlot
            nextSlot++
        }
        button.copy(
            layoutIndex = slot,
            relativePosition = button.relativePosition?.takeIf {
                it.x.isFinite() && it.y.isFinite() && it.x in 0f..1f && it.y in 0f..1f
            },
        )
    }
}

private fun keyboardButtonDefaultOffset(
    index: Int,
    spacingDp: Float,
    migratedGroupOffset: TouchOffset,
): TouchOffset {
    val col = index % 3
    val row = index / 3
    return TouchOffset(
        x = migratedGroupOffset.x - col * spacingDp,
        y = migratedGroupOffset.y - row * spacingDp,
    )
}

internal fun keyboardButtonViewportOffset(
    index: Int,
    spacingDp: Float,
    buttonSizeDp: Float,
    viewportWidthDp: Float,
    viewportHeightDp: Float,
    migratedGroupOffset: TouchOffset = TouchOffset(),
    storedOffset: TouchOffset? = null,
    relativePosition: TouchOffset? = null,
): TouchOffset {
    if (index < 0 || !spacingDp.isFinite() || spacingDp <= 0f ||
        !buttonSizeDp.isFinite() || buttonSizeDp <= 0f ||
        !viewportWidthDp.isFinite() || viewportWidthDp <= 0f ||
        !viewportHeightDp.isFinite() || viewportHeightDp <= 0f
    ) return TouchOffset()
    val availableX = (viewportWidthDp - buttonSizeDp).coerceAtLeast(0f)
    val availableY = (viewportHeightDp - buttonSizeDp).coerceAtLeast(0f)
    val relativeOffset = relativePosition?.let { TouchOffset((it.x - 1f) * availableX, (it.y - 1f) * availableY) }
    val offset = storedOffset ?: relativeOffset ?: if (index < 7) {
        keyboardButtonDefaultOffset(index, spacingDp, migratedGroupOffset)
    } else {
        // Overlap extra keys at the corner instead of pushing them off screen.
        val slot = index % 7
        keyboardButtonDefaultOffset(slot, spacingDp, migratedGroupOffset)
    }
    return TouchOffset(
        x = offset.x.coerceIn(-availableX, 0f),
        y = offset.y.coerceIn(-availableY, 0f),
    )
}
