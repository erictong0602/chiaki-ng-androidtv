// SPDX-License-Identifier: LicenseRef-AGPL-3.0-only-OpenSSL
package com.chiaking.tv.ui.screens.settings

import android.view.InputDevice
import android.view.KeyEvent
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.chiaking.tv.R
import com.chiaking.tv.session.ControllerKeyMapping
import com.chiaking.tv.ui.focus.tryRequestFocus
import com.chiaking.tv.ui.components.dialogs.PsAlertDialog

private val learningTargets = listOf(
    KeyEvent.KEYCODE_BUTTON_A to "× (A)",
    KeyEvent.KEYCODE_BUTTON_B to "○ (B)",
    KeyEvent.KEYCODE_BUTTON_X to "□ (X)",
    KeyEvent.KEYCODE_BUTTON_Y to "△ (Y)",
    KeyEvent.KEYCODE_BUTTON_L1 to "L1 (LB)",
    KeyEvent.KEYCODE_BUTTON_R1 to "R1 (RB)"
)

@Composable
internal fun ControllerMappingDialog(device: InputDevice, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val mapping = remember(context) { ControllerKeyMapping(context) }
    val initialFocus = remember { FocusRequester() }
    var learned by remember(device.id) { mutableStateOf(emptyMap<Int, Int>()) }
    var duplicate by remember(device.id) { mutableStateOf(false) }
    val target = learningTargets.getOrNull(learned.size)
    val capture = Modifier.onPreviewKeyEvent { composeEvent ->
        val event = composeEvent.nativeKeyEvent
        if(event.deviceId != device.id) return@onPreviewKeyEvent false
        if(event.action == KeyEvent.ACTION_UP && target != null) {
            val code = ControllerKeyMapping.inputCode(event)
            duplicate = code == 0 || code in learned
            if(!duplicate) learned = learned + (code to target.first)
        }
        true
    }
    PsAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.controller_mapping_title, device.name)) },
        text = {
            Text(when {
                target == null -> stringResource(R.string.controller_mapping_ready)
                duplicate -> stringResource(R.string.controller_mapping_duplicate, target.second)
                else -> stringResource(R.string.controller_mapping_prompt, target.second, learned.size + 1, learningTargets.size)
            })
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if(target == null) mapping.save(device.descriptor, learned)
                    else mapping.save(device.descriptor, emptyMap())
                    onDismiss()
                },
                modifier = capture
            ) { Text(stringResource(if(target == null) R.string.controller_mapping_save else R.string.controller_mapping_reset)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = capture.focusRequester(initialFocus)) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
    LaunchedEffect(initialFocus) { initialFocus.tryRequestFocus() }
}
