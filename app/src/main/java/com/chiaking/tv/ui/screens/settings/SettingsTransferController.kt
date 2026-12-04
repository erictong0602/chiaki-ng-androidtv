// SPDX-License-Identifier: LicenseRef-AGPL-3.0-only-OpenSSL

package com.chiaking.tv.ui.screens.settings

import android.content.ActivityNotFoundException
import android.os.Build
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.chiaking.tv.common.db.AppDatabase
import com.chiaking.tv.common.settings.SerializedSettings
import com.chiaking.tv.common.settings.SettingsBackupRepository
import com.chiaking.tv.common.settings.SettingsDocumentIO
import com.chiaking.tv.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
/**
 * Owns the settings export/import document launchers and the pending-import confirmation state,
 * so the Activity only has to render the Replace/Merge dialog.
 */
class SettingsTransferController(private val activity: ComponentActivity, database: AppDatabase)
{
    private val backup = SettingsBackupRepository(database)

    var pendingImport by mutableStateOf<SerializedSettings?>(null)
        private set
    internal var localBackups by mutableStateOf<List<SettingsDocumentIO.LocalBackup>?>(null)
        private set

    private val exportLauncher = activity.registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if(uri == null) return@registerForActivityResult
        export { json ->
            SettingsDocumentIO.write(json) { activity.contentResolver.openOutputStream(uri) }
        }
    }

    private fun export(write: suspend (String) -> Unit)
    {
        activity.lifecycleScope.launch {
            try {
                write(backup.export())
            } catch(e: CancellationException) {
                throw e
            } catch(e: Exception) {
                android.util.Log.e("SettingsTransferController", "Export failed", e)
                Toast.makeText(activity, activity.getString(R.string.export_failed, e.message), Toast.LENGTH_LONG).show()
            }
        }
    }

    private val importLauncher = activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri == null) return@registerForActivityResult
        readImport(uri)
    }

    private fun readImport(uri: Uri)
    {
        activity.lifecycleScope.launch {
            try {
                val settings = SettingsDocumentIO.read { activity.contentResolver.openInputStream(uri) }
                pendingImport = settings
            } catch(e: CancellationException) {
                throw e
            } catch(e: Exception) {
                android.util.Log.e("SettingsTransferController", "Import failed", e)
                Toast.makeText(activity, activity.getString(R.string.import_failed, e.message), Toast.LENGTH_LONG).show()
            }
        }
    }

    fun launchExport()
    {
        try {
            exportLauncher.launch(SettingsDocumentIO.BACKUP_NAME)
        } catch(e: ActivityNotFoundException) {
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                export { json ->
                    val path = SettingsDocumentIO.writeToDownloads(json, activity.contentResolver)
                    Toast.makeText(activity, activity.getString(R.string.export_saved_to_downloads, path), Toast.LENGTH_LONG).show()
                }
            else
                showFilePickerUnavailable()
        }
    }

    fun launchImport()
    {
        try {
            importLauncher.launch(arrayOf("application/json"))
        } catch(e: ActivityNotFoundException) {
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                activity.lifecycleScope.launch {
                    try {
                        localBackups = SettingsDocumentIO.listDownloads(activity.contentResolver)
                    } catch(e: CancellationException) {
                        throw e
                    } catch(e: Exception) {
                        Toast.makeText(activity, activity.getString(R.string.import_failed, e.message), Toast.LENGTH_LONG).show()
                    }
                }
            } else showFilePickerUnavailable()
        }
    }

    internal fun dismissLocalBackups() { localBackups = null }

    internal fun chooseLocalBackup(backup: SettingsDocumentIO.LocalBackup) {
        dismissLocalBackups()
        readImport(backup.uri)
    }

    private fun showFilePickerUnavailable() {
        Toast.makeText(activity, R.string.settings_file_picker_unavailable, Toast.LENGTH_LONG).show()
    }

    fun dismissImport()
    {
        pendingImport = null
    }

    fun confirmImport(replace: Boolean)
    {
        val settings = pendingImport ?: return
        pendingImport = null
        activity.lifecycleScope.launch {
            try {
                backup.restore(settings, replace)
                Toast.makeText(activity, activity.getString(R.string.imported_count, settings.registeredHosts.size), Toast.LENGTH_SHORT).show()
            } catch(e: CancellationException) {
                throw e
            } catch(e: Exception) {
                android.util.Log.e("SettingsTransferController", "Import failed", e)
                Toast.makeText(activity, activity.getString(R.string.import_failed, e.message), Toast.LENGTH_LONG).show()
            }
        }
    }
}
