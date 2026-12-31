package com.example.ffhack

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class HackAccessibilityService : AccessibilityService() {

    companion object {
        var instance: HackAccessibilityService? = null
    }

    override fun onServiceConnected() {
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    /** dispatch a swipe from screen center toward (x, y) — the aimbot gesture */
    fun aimTo(x: Float, y: Float) {
        val path = Path()
        val cx = resources.displayMetrics.widthPixels / 2f
        val cy = resources.displayMetrics.heightPixels / 2f
        path.moveTo(cx, cy)
        path.lineTo(x, y)
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 40))
            .build()
        dispatchGesture(g, null, null)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }
}
