// SPDX-License-Identifier: LicenseRef-AGPL-3.0-only-OpenSSL
package com.chiaking.tv.session

import android.view.KeyEvent
import android.view.MotionEvent
import com.metallic.chiaki.lib.ControllerState
import com.metallic.chiaki.lib.ControllerTouch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class StreamTouchpad(private val send: (ControllerState) -> Unit) {
    private val _enabled = MutableStateFlow(false)
    val enabled = _enabled.asStateFlow()
    private var x = ControllerState.TOUCHPAD_WIDTH.toInt() / 2
    private var y = ControllerState.TOUCHPAD_HEIGHT.toInt() / 2
    private var touching = false
    private var clicked = false
    private var hatX = 0
    private var hatY = 0

    fun open() { _enabled.value = true }

    fun close() {
        if(!_enabled.value) return
        _enabled.value = false
        hatX = 0
        hatY = 0
        release()
    }

    fun key(event: KeyEvent) {
        val down = event.action == KeyEvent.ACTION_DOWN
        if(!down && event.action != KeyEvent.ACTION_UP) return
        when(event.keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> if(down && !clicked) {
                start()
                clicked = true
                publish()
            } else if(!down && clicked) {
                clicked = false
                publish()
                release()
            }
            KeyEvent.KEYCODE_DPAD_LEFT -> if(down) move(-1, 0) else release()
            KeyEvent.KEYCODE_DPAD_RIGHT -> if(down) move(1, 0) else release()
            KeyEvent.KEYCODE_DPAD_UP -> if(down) move(0, -1) else release()
            KeyEvent.KEYCODE_DPAD_DOWN -> if(down) move(0, 1) else release()
        }
    }

    fun motion(event: MotionEvent) {
        val dpadX = direction(event.getAxisValue(MotionEvent.AXIS_HAT_X))
        val dpadY = direction(event.getAxisValue(MotionEvent.AXIS_HAT_Y))
        val useHat = dpadX != 0 || dpadY != 0
        val dx = if(useHat) dpadX else direction(event.getAxisValue(MotionEvent.AXIS_X))
        val dy = if(useHat) dpadY else direction(event.getAxisValue(MotionEvent.AXIS_Y))
        if(dx == hatX && dy == hatY) return
        hatX = dx
        hatY = dy
        if(dx == 0 && dy == 0) release() else move(dx, dy)
    }

    private fun direction(value: Float) = when {
        value > 0.5f -> 1
        value < -0.5f -> -1
        else -> 0
    }

    private fun start() {
        if(touching) return
        x = ControllerState.TOUCHPAD_WIDTH.toInt() / 2
        y = ControllerState.TOUCHPAD_HEIGHT.toInt() / 2
        touching = true
        publish()
    }

    private fun move(dx: Int, dy: Int) {
        start()
        x = (x + dx * 300).coerceIn(0, ControllerState.TOUCHPAD_WIDTH.toInt() - 1)
        y = (y + dy * 200).coerceIn(0, ControllerState.TOUCHPAD_HEIGHT.toInt() - 1)
        publish()
    }

    private fun release() {
        if(!touching && !clicked) return
        if(clicked) {
            clicked = false
            publish()
        }
        touching = false
        publish()
    }

    private fun publish() {
        send(ControllerState().apply {
            if(clicked) buttons = ControllerState.BUTTON_TOUCHPAD
            if(touching) touches[0] = ControllerTouch(x.toUShort(), y.toUShort(), 0)
        })
    }
}
