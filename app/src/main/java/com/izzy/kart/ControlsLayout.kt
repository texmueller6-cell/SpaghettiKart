package com.izzy.kart

import android.content.Context
import android.view.View

/**
 * Where the on-screen controller sits and how big it is.
 *
 * The whole pad (joysticks, face buttons, shoulders, Start/Back) moves and
 * scales as one unit, so it keeps its own proportions. The position is stored
 * as a fraction of the screen, so the same layout still fits after rotating or
 * switching devices.
 */
object ControlsLayout {
    const val MIN_SCALE = 0.5f
    const val MAX_SCALE = 1.3f
    const val MAX_OFFSET = 0.3f

    private const val PREFS = "com.izzy.kart.prefs"
    private const val KEY_SCALE = "controlsScale"
    private const val KEY_OFFSET_X = "controlsOffsetX"
    private const val KEY_OFFSET_Y = "controlsOffsetY"

    data class State(
        val scale: Float = 1f,
        val offsetX: Float = 0f,
        val offsetY: Float = 0f,
    ) {
        fun withScale(value: Float) = copy(scale = value.coerceIn(MIN_SCALE, MAX_SCALE))

        fun movedBy(fractionX: Float, fractionY: Float) = copy(
            offsetX = (offsetX + fractionX).coerceIn(-MAX_OFFSET, MAX_OFFSET),
            offsetY = (offsetY + fractionY).coerceIn(-MAX_OFFSET, MAX_OFFSET),
        )
    }

    fun load(context: Context): State {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return State(
            scale = prefs.getFloat(KEY_SCALE, 1f).coerceIn(MIN_SCALE, MAX_SCALE),
            offsetX = prefs.getFloat(KEY_OFFSET_X, 0f).coerceIn(-MAX_OFFSET, MAX_OFFSET),
            offsetY = prefs.getFloat(KEY_OFFSET_Y, 0f).coerceIn(-MAX_OFFSET, MAX_OFFSET),
        )
    }

    fun save(context: Context, state: State) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_SCALE, state.scale)
            .putFloat(KEY_OFFSET_X, state.offsetX)
            .putFloat(KEY_OFFSET_Y, state.offsetY)
            .apply()
    }

    /**
     * Moves and scales [group] (the overlay's button_group). The group fills
     * its parent, so scaling is around the screen centre and the offset is a
     * fraction of the parent's size. Waits for layout if the size isn't known yet.
     */
    fun apply(group: View, state: State) {
        val parent = group.parent as? View ?: return
        if (parent.width == 0 || parent.height == 0) {
            parent.post { apply(group, state) }
            return
        }
        group.scaleX = state.scale
        group.scaleY = state.scale
        group.translationX = state.offsetX * parent.width
        group.translationY = state.offsetY * parent.height
    }
}
