package com.junebug.emulator.app.mobile.feature.settings.general

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.junebug.emulator.R
import com.junebug.emulator.app.utils.android.settings.JunebugCardSettingsGroup
import com.junebug.emulator.lib.library.db.dao.GameDao
import com.junebug.emulator.lib.saves.PortableBackup
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun PortableBackupSettings(
    portableBackup: PortableBackup,
    gameDao: GameDao,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var operation by remember { mutableStateOf<Job?>(null) }
    var pendingBackup by remember { mutableStateOf<PortableBackup.ValidatedBackup?>(null) }
    var selectedReplacements by remember { mutableStateOf(emptySet<String>()) }
    var restoring by remember { mutableStateOf(false) }
    var recoveryJournals by remember { mutableStateOf(emptyList<String>()) }
    var recoveryPrompt by remember { mutableStateOf<String?>(null) }
    val restoringState = rememberUpdatedState(restoring)

    DisposableEffect(pendingBackup) {
        val currentBackup = pendingBackup
        onDispose {
            if (!restoringState.value) currentBackup?.close()
        }
    }

    LaunchedEffect(portableBackup) {
        recoveryJournals = portableBackup.pendingRecoveryJournals()
    }

    fun restore(backup: PortableBackup.ValidatedBackup, replacements: Set<String>) {
        operation = scope.launch {
            busy = true
            try {
                when (val result = portableBackup.restore(backup, replacements)) {
                    is PortableBackup.RestoreResult.Success -> {
                        message =
                            context.getString(
                                R.string.portable_backup_restore_complete,
                                result.restored,
                                result.keptExisting,
                            )
                    }
                    is PortableBackup.RestoreResult.Failure -> message = result.message
                    is PortableBackup.RestoreResult.RecoveryRequired -> {
                        message = context.getString(R.string.portable_backup_recovery_required, result.journalPath)
                        recoveryJournals = portableBackup.pendingRecoveryJournals()
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                message = error.message ?: context.getString(R.string.portable_backup_failed)
            } finally {
                backup.close()
                pendingBackup = null
                restoring = false
                busy = false
            }
        }
    }

    val exportPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
            if (uri != null) {
                operation = scope.launch {
                    busy = true
                    try {
                        val output =
                            context.contentResolver.openOutputStream(uri)
                                ?: throw IOException("Could not open the selected backup destination")
                        portableBackup.export(gameDao.selectAll(), output)
                        message = context.getString(R.string.portable_backup_export_complete)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        message = error.message ?: context.getString(R.string.portable_backup_failed)
                    } finally {
                        busy = false
                    }
                }
            }
        }

    val importPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                operation = scope.launch {
                    busy = true
                    try {
                        val input =
                            context.contentResolver.openInputStream(uri)
                                ?: throw IOException("Could not read the selected backup")
                        val validated = portableBackup.inspect(input, gameDao.selectAll())
                        val conflicts = validated.conflicts
                        if (conflicts.isEmpty()) {
                            busy = false
                            restore(validated, emptySet())
                        } else {
                            selectedReplacements = emptySet()
                            pendingBackup = validated
                            busy = false
                        }
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        message =
                            if (error is IllegalArgumentException) {
                                context.getString(R.string.portable_backup_invalid_archive)
                            } else {
                                error.message ?: context.getString(R.string.portable_backup_failed)
                            }
                    } finally {
                        busy = false
                    }
                }
            }
        }

    JunebugCardSettingsGroup(
        title = { Text(text = stringResource(R.string.portable_backup_title)) },
    ) {
        Text(
            text = stringResource(R.string.portable_backup_description),
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Button(
            onClick = { exportPicker.launch("junebug-save-backup.zip") },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.portable_backup_export))
        }
        OutlinedButton(
            onClick = { importPicker.launch(arrayOf("application/zip", "application/octet-stream")) },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.portable_backup_import))
        }
        if (busy) {
            TextButton(onClick = { operation?.cancel() }) {
                Text(text = stringResource(R.string.portable_backup_cancel))
            }
        }
        if (recoveryJournals.isNotEmpty()) {
            TextButton(onClick = { recoveryPrompt = recoveryJournals.first() }) {
                Text(text = stringResource(R.string.portable_backup_recovery_action))
            }
        }
        message?.let { Text(text = it) }
    }

    pendingBackup?.let { backup ->
        AlertDialog(
            onDismissRequest = {
                if (pendingBackup === backup && !restoring) {
                    backup.close()
                    pendingBackup = null
                }
            },
            title = { Text(text = stringResource(R.string.portable_backup_conflicts_title)) },
            text = {
                Column {
                    Text(text = stringResource(R.string.portable_backup_conflicts_description))
                    backup.conflicts.forEach { identity ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Checkbox(
                                checked = identity in selectedReplacements,
                                enabled = !restoring,
                                onCheckedChange = { checked ->
                                    selectedReplacements =
                                        if (checked) {
                                            selectedReplacements + identity
                                        } else {
                                            selectedReplacements - identity
                                        }
                                },
                            )
                            Text(text = identity, modifier = Modifier.padding(top = 12.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !restoring,
                    onClick = {
                        restoring = true
                        busy = true
                        restore(backup, selectedReplacements)
                    },
                ) {
                    Text(text = stringResource(R.string.portable_backup_restore_selected))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        if (pendingBackup === backup && !restoring) backup.close()
                        pendingBackup = null
                    },
                ) {
                    Text(text = stringResource(R.string.portable_backup_cancel))
                }
            },
        )
    }

    recoveryPrompt?.let { journal ->
        AlertDialog(
            onDismissRequest = { recoveryPrompt = null },
            title = { Text(text = stringResource(R.string.portable_backup_recovery_action)) },
            text = { Text(text = stringResource(R.string.portable_backup_recovery_prompt)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        recoveryPrompt = null
                        operation = scope.launch {
                            busy = true
                            try {
                                when (val result = portableBackup.recover(journal)) {
                                    PortableBackup.RecoveryResult.Success -> {
                                        message = context.getString(R.string.portable_backup_recovery_complete)
                                        recoveryJournals = portableBackup.pendingRecoveryJournals()
                                    }
                                    is PortableBackup.RecoveryResult.Failure -> message = result.message
                                }
                            } catch (error: CancellationException) {
                                throw error
                            } finally {
                                busy = false
                            }
                        }
                    },
                ) {
                    Text(text = stringResource(R.string.portable_backup_restore_selected))
                }
            },
            dismissButton = {
                TextButton(onClick = { recoveryPrompt = null }) {
                    Text(text = stringResource(R.string.portable_backup_cancel))
                }
            },
        )
    }
}
