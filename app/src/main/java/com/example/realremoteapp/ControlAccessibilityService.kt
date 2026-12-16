package com.example.realremoteapp

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class ControlAccessibilityService : AccessibilityService() {

    companion object {
        var activeInstance: ControlAccessibilityService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = this
        RecordStorage.saveEvent(this, "ACCESSIBILITY_ON", "Service connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkgName = event.packageName?.toString() ?: return
            RecordStorage.saveEvent(this, "SCREEN_OPENED", "App: $pkgName")
        }
    }

    override fun onInterrupt() {
        RecordStorage.saveEvent(this, "ACCESSIBILITY_INTERRUPTED", "Service interrupted")
    }

    override fun onDestroy() {
        activeInstance = null
        RecordStorage.saveEvent(this, "ACCESSIBILITY_OFF", "Service destroyed")
        super.onDestroy()
    }

    fun executeTap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 60L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
        RecordStorage.saveEvent(this, "CONTROL_TAP", "Coordinates: ($x, $y)")
    }

    fun executeSwipe(startX: Float, startY: Float, endX: Float, endY: Float) {
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 250L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
        RecordStorage.saveEvent(
            this,
            "CONTROL_SWIPE",
            "From ($startX, $startY) to ($endX, $endY)"
        )
    }
}
