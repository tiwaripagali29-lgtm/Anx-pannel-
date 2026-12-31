package com.example.ffhack

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout

@SuppressLint("ClickableViewAccessibility")
class PanelView(context: Context) : LinearLayout(context) {

    private var dx = 0f
    private var dy = 0f

    init {
        orientation = VERTICAL
        setBackgroundColor(Color.argb(200, 20, 20, 20))
        setPadding(24, 24, 24, 24)

        addView(makeToggle("ESP", HackState.espEnabled) { HackState.espEnabled = it })
        addView(makeToggle("Aimbot", HackState.aimbotEnabled) { HackState.aimbotEnabled = it })
        addView(makeToggle("Anti-Ban", HackState.antiBanEnabled) { HackState.antiBanEnabled = it })

        // drag handle
        setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> { dx = ev.rawX - (this as View).x; dy = ev.rawY - (this as View).y; false }
                MotionEvent.ACTION_MOVE -> {
                    val lp = (this as View).layoutParams as android.view.WindowManager.LayoutParams
                    lp.x = (ev.rawX - dx).toInt()
                    lp.y = (ev.rawY - dy).toInt()
                    (context.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager)
                        .updateViewLayout(this, lp)
                    true
                }
                else -> false
            }
        }
    }

    private fun makeToggle(label: String, initial: Boolean, onChange: (Boolean) -> Unit): Button {
        var state = initial
        return Button(context).apply {
            text = "$label: ${if (state) "ON" else "OFF"}"
            setOnClickListener {
                state = !state
                text = "$label: ${if (state) "ON" else "OFF"}"
                onChange(state)
            }
        }
    }
}
