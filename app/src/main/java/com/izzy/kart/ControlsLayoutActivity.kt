package com.izzy.kart

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import kotlin.math.roundToInt

/**
 * Editor for the on-screen pad: drag with one finger to move it, pinch to
 * resize it, or use the slider. The preview is the real overlay, so what you
 * see is what you get in the game.
 */
class ControlsLayoutActivity : ComponentActivity() {

    private var state = ControlsLayout.State()
    private lateinit var pad: ViewGroup
    private lateinit var sizeBar: SeekBar
    private lateinit var sizeLabel: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        state = ControlsLayout.load(this)

        val overlay = LayoutInflater.from(this).inflate(R.layout.touchcontrol_overlay, null, false)
        pad = overlay.findViewById(R.id.button_group)

        val area = EditorArea(this).apply {
            addView(overlay, FrameLayout.LayoutParams(MATCH, MATCH))
        }
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(area, FrameLayout.LayoutParams(MATCH, MATCH))
            addView(
                buildPanel(),
                FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
                    topMargin = dp(8)
                }
            )
        }
        setContentView(root)
        applyPreview()
    }

    private fun buildPanel(): LinearLayout {
        sizeLabel = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 13f
        }
        sizeBar = SeekBar(this).apply {
            max = 100
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    state = state.withScale(progressToScale(progress))
                    applyPreview()
                }
                override fun onStartTrackingTouch(bar: SeekBar) {}
                override fun onStopTrackingTouch(bar: SeekBar) {}
            })
        }
        val reset = Button(this).apply {
            text = "Restaurar"
            setOnClickListener {
                state = ControlsLayout.State()
                applyPreview()
            }
        }
        val save = Button(this).apply {
            text = "Salvar"
            setOnClickListener {
                ControlsLayout.save(this@ControlsLayoutActivity, state)
                finish()
            }
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setBackgroundColor(0xCC000000.toInt())
            addView(sizeLabel)
            addView(sizeBar, LinearLayout.LayoutParams(dp(160), WRAP))
            addView(reset)
            addView(save)
        }
    }

    /** Pushes the current state to the preview and keeps the slider in step. */
    private fun applyPreview() {
        ControlsLayout.apply(pad, state)
        sizeBar.progress = scaleToProgress(state.scale)
        sizeLabel.text = "Tamanho ${(state.scale * 100).roundToInt()}%"
    }

    private fun progressToScale(progress: Int): Float =
        ControlsLayout.MIN_SCALE + (ControlsLayout.MAX_SCALE - ControlsLayout.MIN_SCALE) * progress / 100f

    private fun scaleToProgress(scale: Float): Int =
        ((scale - ControlsLayout.MIN_SCALE) / (ControlsLayout.MAX_SCALE - ControlsLayout.MIN_SCALE) * 100f)
            .roundToInt()
            .coerceIn(0, 100)

    /**
     * Takes every touch so the overlay's buttons don't fire while editing; the
     * gestures move and scale the pad instead.
     */
    private inner class EditorArea(context: Context) : FrameLayout(context) {
        private var lastX = 0f
        private var lastY = 0f

        private val scaleDetector = ScaleGestureDetector(
            context,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    state = state.withScale(state.scale * detector.scaleFactor)
                    applyPreview()
                    return true
                }
            }
        )

        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = true

        override fun onTouchEvent(event: MotionEvent): Boolean {
            scaleDetector.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastX = event.x
                    lastY = event.y
                }
                MotionEvent.ACTION_POINTER_UP -> {
                    // Carry on from the finger still down, so the pad doesn't jump.
                    val remaining = if (event.actionIndex == 0) 1 else 0
                    lastX = event.getX(remaining)
                    lastY = event.getY(remaining)
                }
                MotionEvent.ACTION_MOVE -> {
                    if (event.pointerCount == 1 && !scaleDetector.isInProgress && width > 0 && height > 0) {
                        state = state.movedBy(
                            (event.x - lastX) / width,
                            (event.y - lastY) / height
                        )
                        lastX = event.x
                        lastY = event.y
                        applyPreview()
                    }
                }
            }
            return true
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }
}
