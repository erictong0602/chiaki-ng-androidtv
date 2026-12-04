// SPDX-License-Identifier: LicenseRef-AGPL-3.0-only-OpenSSL

package com.chiaking.tv.ui.screens.settings

import androidx.compose.material3.Text
import com.chiaking.tv.ui.components.dialogs.PsAlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.chiaking.tv.R
import com.chiaking.tv.ui.components.settings.TvCycleRow

/**
 * Replace/Merge prompt shown while a settings import is pending on [SettingsTransferController].
 */
@Composable
fun ImportSettingsDialog(settingsTransfer: SettingsTransferController)
{
	settingsTransfer.localBackups?.let { backups ->
		var selected by remember(backups) { mutableIntStateOf(0) }
		PsAlertDialog(
			onDismissRequest = settingsTransfer::dismissLocalBackups,
			title = { Text(stringResource(R.string.choose_local_backup)) },
			text = {
				if(backups.isEmpty()) Text(stringResource(R.string.no_local_backups))
				else TvCycleRow(
					title = stringResource(R.string.local_backup_file),
					value = backups[selected].name,
					onNext = { selected = (selected + 1) % backups.size }
				)
			},
			confirmButton = {
				if(backups.isNotEmpty())
					TextButton(onClick = { settingsTransfer.chooseLocalBackup(backups[selected]) }) {
						Text(stringResource(R.string.import_settings))
					}
			},
			dismissButton = {
				TextButton(onClick = settingsTransfer::dismissLocalBackups) { Text(stringResource(R.string.cancel)) }
			}
		)
	}
	settingsTransfer.pendingImport?.let {
		PsAlertDialog(
			onDismissRequest = { settingsTransfer.dismissImport() },
			title = { Text(stringResource(R.string.import_settings)) },
			text = { Text(stringResource(R.string.import_replace_merge_question)) },
			confirmButton = {
				TextButton(onClick = { settingsTransfer.confirmImport(true) })
				{ Text(stringResource(R.string.replace)) }
			},
			dismissButton = {
				TextButton(onClick = { settingsTransfer.confirmImport(false) })
				{ Text(stringResource(R.string.merge)) }
			}
		)
	}
}
