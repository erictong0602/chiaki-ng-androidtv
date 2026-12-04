// SPDX-License-Identifier: LicenseRef-AGPL-3.0-only-OpenSSL
package com.chiaking.tv.session

import android.content.Context
import android.view.KeyEvent
import com.chiaking.tv.common.settings.Preferences
import org.json.JSONObject

internal class ControllerKeyMapping(context: Context) {
    private val preferences = context.getSharedPreferences(Preferences.PREFS_NAME, Context.MODE_PRIVATE)
    private data class Cached(val json: String, val buttons: Map<Int, Int>)
    private val cache = mutableMapOf<String, Cached>()

    private fun key(descriptor: String) = "controller_mapping_$descriptor"

    fun save(descriptor: String, buttons: Map<Int, Int>) {
        preferences.edit().apply {
            if(buttons.isEmpty()) remove(key(descriptor))
            else putString(key(descriptor), JSONObject(buttons.mapKeys { it.key.toString() }).toString())
        }.apply()
    }

    fun normalize(event: KeyEvent): KeyEvent {
        val device = event.device
        val mapped = if(PadManager.isGamepad(device) && device != null) {
            val jsonText = preferences.getString(key(device.descriptor), null) ?: "{}"
            val cached = cache[device.descriptor]?.takeIf { it.json == jsonText }
                ?: Cached(jsonText, runCatching {
                    val json = JSONObject(jsonText)
                    json.keys().asSequence().mapNotNull { raw ->
                        raw.toIntOrNull()?.let { it to json.getInt(raw) }
                    }.toMap()
                }.getOrDefault(emptyMap())).also { cache[device.descriptor] = it }
            cached.buttons[inputCode(event)]
        }
        else null
        return if(mapped != null) event.withKeyCode(mapped) else ObeDualSenseKeys.normalize(event)
    }

    companion object {
        fun inputCode(event: KeyEvent): Int = if(event.scanCode != 0) event.scanCode else -event.keyCode
    }
}

internal fun KeyEvent.withKeyCode(code: Int): KeyEvent =
    if(code == keyCode) this else KeyEvent(downTime, eventTime, action, code, repeatCount, metaState,
        deviceId, scanCode, flags, source)
