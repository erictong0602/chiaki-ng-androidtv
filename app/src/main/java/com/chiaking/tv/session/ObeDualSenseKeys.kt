// SPDX-License-Identifier: LicenseRef-AGPL-3.0-only-OpenSSL
package com.chiaking.tv.session

import android.os.Build
import android.view.KeyEvent

internal object ObeDualSenseKeys {
    fun normalize(event: KeyEvent): KeyEvent {
        val device = event.device ?: return event
        if(Build.MODEL != "OBE_X7D_Ultra" || device.vendorId != 0x054c || device.productId != 0x0ce6 ||
            !PadManager.isGamepad(device))
            return event

        // This projector reports the older Sony HID button order under the DualSense key layout.
        val keyCode = when(event.scanCode) {
            304 -> KeyEvent.KEYCODE_BUTTON_X
            305 -> KeyEvent.KEYCODE_BUTTON_A
            306 -> KeyEvent.KEYCODE_BUTTON_B
            307 -> KeyEvent.KEYCODE_BUTTON_Y
            308 -> KeyEvent.KEYCODE_BUTTON_L1
            309 -> KeyEvent.KEYCODE_BUTTON_R1
            // The analog axes already provide L2 and R2, including partial presses.
            310, 311 -> KeyEvent.KEYCODE_UNKNOWN
            312 -> KeyEvent.KEYCODE_MEDIA_RECORD
            313 -> KeyEvent.KEYCODE_BUTTON_START
            314 -> KeyEvent.KEYCODE_BUTTON_THUMBL
            315 -> KeyEvent.KEYCODE_BUTTON_THUMBR
            316 -> KeyEvent.KEYCODE_BUTTON_MODE
            317 -> KeyEvent.KEYCODE_BUTTON_SELECT
            else -> return event
        }
        if(keyCode == event.keyCode) return event
        return KeyEvent(event.downTime, event.eventTime, event.action, keyCode, event.repeatCount,
            event.metaState, event.deviceId, event.scanCode, event.flags, event.source)
    }
}
