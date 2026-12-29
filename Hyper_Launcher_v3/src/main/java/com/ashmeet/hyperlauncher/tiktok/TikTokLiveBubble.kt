package com.ashmeet.hyperlauncher.tiktok

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import kotlin.math.abs

/**
 * In-game floating TikTok LIVE bubble (Hyper Launcher v3 Beta addition).
 *
 * Draggable, resizable (Small / Medium / Large + size slider) and with an
 * opacity slider. Settings are saved in SharedPreferences.
 *
 * This is an in-activity overlay added to the game activity's decor view,
 * so it needs NO SYSTEM_ALERT_WINDOW ("Display over other apps") permission,
 * which Android Go devices block. It therefore only shows inside the game,
 * not over other apps.
 *
 * Honest limit: there is no RTMP encoder yet, so viewer count is a
 * placeholder and mute/stop only control this bubble + background service.
 * The actual LIVE still runs in the TikTok app / LIVE Studio.
 */
object TikTokLiveBubble {
    private const val PREFS = "tiktok_live_bubble"
    const val KEY_ENABLED = "enabled"
    const val KEY_SCALE = "scale"
    const val KEY_OPACITY = "opacity"
    const val KEY_X = "x_fraction"
    const val KEY_Y = "y_fraction"
    const val KEY_MUTED = "muted"

    fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun isEnabled(context: Context) = prefs(context).getBoolean(KEY_ENABLED, true)
    fun scale(context: Context) = prefs(context).getFloat(KEY_SCALE, 1.0f).coerceIn(0.6f, 1.8f)
    fun opacity(context: Context) = prefs(context).getFloat(KEY_OPACITY, 0.92f).coerceIn(0.2f, 1.0f)

    /** Attach the bubble to a game activity. Safe to call once per activity. */
    fun attach(activity: Activity) {
        if (!isEnabled(activity)) return
        val decor = activity.window.decorView as? ViewGroup ?: return
        if (decor.findViewWithTag<View>(TAG) != null) return
        val bubble = BubbleView(activity)
        bubble.tag = TAG
        decor.post {
            if (activity.isFinishing || activity.isDestroyed) return@post
            if (bubble.parent != null) return@post
            decor.addView(
                bubble,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ),
            )
            bubble.bringToFront()
            bubble.restorePosition(decor)
        }
    }

    private const val TAG = "tiktok_live_bubble"

    @SuppressLint("ViewConstructor", "ClickableViewAccessibility")
    private class BubbleView(private val activity: Activity) : LinearLayout(activity) {
        private val store = prefs(activity)
        private val panel: LinearLayout
        private val muteButton: Button
        private var downRawX = 0f
        private var downRawY = 0f
        private var startX = 0f
        private var startY = 0f
        private var dragged = false

        init {
            orientation = VERTICAL
            val density = resources.displayMetrics.density
            fun dp(v: Int) = (v * density).toInt()
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.argb(235, 18, 18, 22))
                setStroke(dp(1), Color.argb(160, 255, 255, 255))
            }
            elevation = dp(8).toFloat()
            translationZ = dp(8).toFloat()

            // Header: LIVE badge + title + viewers placeholder. Drag handle.
            val header = LinearLayout(activity).apply { orientation = HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val badge = TextView(activity).apply {
                text = "● LIVE"
                setTextColor(Color.WHITE)
                textSize = 12f
                setPadding(dp(7), dp(2), dp(7), dp(2))
                background = GradientDrawable().apply {
                    cornerRadius = dp(8).toFloat()
                    setColor(Color.rgb(254, 44, 85)) // TikTok pink-red
                }
            }
            val title = TextView(activity).apply {
                text = " TikTok LIVE"
                setTextColor(Color.WHITE)
                textSize = 14f
            }
            val viewers = TextView(activity).apply {
                text = "  Viewers: --"
                setTextColor(Color.LTGRAY)
                textSize = 12f
            }
            header.addView(badge); header.addView(title); header.addView(viewers)
            addView(header)

            val hint = TextView(activity).apply {
                text = "Drag to move · tap for size / opacity"
                setTextColor(Color.GRAY)
                textSize = 10f
            }
            addView(hint)

            // FPS / RAM counter (Low-End Mode): counts rendered frames of
            // this overlay via Choreographer, refreshed once per second.
            val counter = TextView(activity).apply {
                text = "FPS -- · RAM --"
                setTextColor(Color.LTGRAY)
                textSize = 11f
            }
            addView(counter)
            var frames = 0
            var lastNs = 0L
            val frameCallback = object : android.view.Choreographer.FrameCallback {
                override fun doFrame(frameTimeNanos: Long) {
                    frames++
                    if (lastNs == 0L) lastNs = frameTimeNanos
                    val elapsed = frameTimeNanos - lastNs
                    if (elapsed >= 1_000_000_000L) {
                        val fps = (frames * 1_000_000_000L / elapsed).toInt()
                        val (freeMb, totalMb) = LowEndPreset.ramMb(activity)
                        counter.text = "FPS " + fps + " · RAM free " + freeMb + "/" + totalMb + " MB"
                        frames = 0
                        lastNs = frameTimeNanos
                    }
                    if (counter.isAttachedToWindow) {
                        android.view.Choreographer.getInstance().postFrameCallback(this)
                    }
                }
            }
            counter.addOnAttachStateChangeListener(object : android.view.View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: android.view.View) {
                    android.view.Choreographer.getInstance().postFrameCallback(frameCallback)
                }
                override fun onViewDetachedFromWindow(v: android.view.View) {
                    android.view.Choreographer.getInstance().removeFrameCallback(frameCallback)
                }
            })

            // Buttons row: mute + stop.
            val row = LinearLayout(activity).apply { orientation = HORIZONTAL }
            muteButton = smallButton(if (store.getBoolean(KEY_MUTED, false)) "Unmute" else "Mute") {
                val muted = !store.getBoolean(KEY_MUTED, false)
                store.edit().putBoolean(KEY_MUTED, muted).apply()
                muteButton.text = if (muted) "Unmute" else "Mute"
            }
            val stopButton = smallButton("Stop") {
                store.edit().putBoolean(KEY_ENABLED, false).apply()
                TikTokLiveService.stop(activity)
                (parent as? ViewGroup)?.removeView(this)
            }
            row.addView(muteButton); row.addView(stopButton)
            addView(row)

            // Expandable settings panel: resolution presets + size/opacity sliders.
            panel = LinearLayout(activity).apply {
                orientation = VERTICAL
                visibility = GONE
            }
            val sizeLabel = label("Size / resolution")
            panel.addView(sizeLabel)
            val presets = LinearLayout(activity).apply { orientation = HORIZONTAL }
            presets.addView(smallButton("Small") { setScale(0.75f) })
            presets.addView(smallButton("Medium") { setScale(1.0f) })
            presets.addView(smallButton("Large") { setScale(1.45f) })
            panel.addView(presets)
            panel.addView(slider(
                initial = ((scale(activity) - 0.6f) / 1.2f * 100).toInt(),
            ) { progress -> setScale(0.6f + progress / 100f * 1.2f, saveOnly = false) })
            panel.addView(label("Opacity"))
            panel.addView(slider(
                initial = ((opacity(activity) - 0.2f) / 0.8f * 100).toInt(),
            ) { progress -> setOpacity(0.2f + progress / 100f * 0.8f) })
            addView(panel)

            applyScaleAndOpacity()

            // Drag anywhere on the bubble body (buttons/sliders keep their own touches).
            setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downRawX = event.rawX; downRawY = event.rawY
                        startX = x; startY = y; dragged = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - downRawX
                        val dy = event.rawY - downRawY
                        if (abs(dx) > dp(6) || abs(dy) > dp(6)) dragged = true
                        if (dragged) {
                            val parentView = parent as? View ?: return@setOnTouchListener true
                            x = (startX + dx).coerceIn(0f, (parentView.width - width * scaleX).coerceAtLeast(0f))
                            y = (startY + dy).coerceIn(0f, (parentView.height - height * scaleY).coerceAtLeast(0f))
                        }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        if (dragged) savePosition() else togglePanel()
                        true
                    }
                    else -> false
                }
            }
        }

        private fun smallButton(text: String, onClick: () -> Unit) = Button(activity).apply {
            this.text = text
            textSize = 12f
            isAllCaps = false
            minWidth = 0; minimumWidth = 0
            setOnClickListener { onClick() }
        }

        private fun label(text: String) = TextView(activity).apply {
            this.text = text
            setTextColor(Color.LTGRAY)
            textSize = 11f
        }

        private fun slider(initial: Int, onChange: (Int) -> Unit) = SeekBar(activity).apply {
            max = 100
            progress = initial.coerceIn(0, 100)
            layoutParams = LayoutParams((190 * resources.displayMetrics.density).toInt(), LayoutParams.WRAP_CONTENT)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                    if (fromUser) onChange(value)
                }
                override fun onStartTrackingTouch(bar: SeekBar?) {}
                override fun onStopTrackingTouch(bar: SeekBar?) {}
            })
        }

        private fun togglePanel() {
            panel.visibility = if (panel.visibility == GONE) VISIBLE else GONE
            post { clampInsideParent() }
        }

        private fun setScale(value: Float, saveOnly: Boolean = false) {
            val clamped = value.coerceIn(0.6f, 1.8f)
            store.edit().putFloat(KEY_SCALE, clamped).apply()
            if (!saveOnly) applyScaleAndOpacity()
            post { clampInsideParent() }
        }

        private fun setOpacity(value: Float) {
            val clamped = value.coerceIn(0.2f, 1.0f)
            store.edit().putFloat(KEY_OPACITY, clamped).apply()
            alpha = clamped
        }

        private fun applyScaleAndOpacity() {
            val s = scale(activity)
            pivotX = 0f; pivotY = 0f
            scaleX = s; scaleY = s
            alpha = opacity(activity)
        }

        private fun clampInsideParent() {
            val parentView = parent as? View ?: return
            if (parentView.width == 0) return
            x = x.coerceIn(0f, (parentView.width - width * scaleX).coerceAtLeast(0f))
            y = y.coerceIn(0f, (parentView.height - height * scaleY).coerceAtLeast(0f))
        }

        private fun savePosition() {
            val parentView = parent as? View ?: return
            if (parentView.width == 0 || parentView.height == 0) return
            store.edit()
                .putFloat(KEY_X, (x / parentView.width).coerceIn(0f, 1f))
                .putFloat(KEY_Y, (y / parentView.height).coerceIn(0f, 1f))
                .apply()
        }

        fun restorePosition(decor: View) {
            post {
                val fx = store.getFloat(KEY_X, 0.72f)
                val fy = store.getFloat(KEY_Y, 0.08f)
                x = fx * decor.width
                y = fy * decor.height
                clampInsideParent()
            }
        }
    }
}
