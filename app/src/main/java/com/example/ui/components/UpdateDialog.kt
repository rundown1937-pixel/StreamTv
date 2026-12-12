package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.AppDownloadState
import com.example.data.repository.AppUpdateStatus
import java.util.Locale

/**
 * In-app update dialog: shows GitHub release notes, downloads the APK with a live
 * progress bar, then opens the Android package installer.
 *
 * This dialog never installs anything by itself. The system installer always asks
 * the user for final confirmation, which keeps the update path policy-safe.
 */
@Composable
fun UpdateDialog(
    update: AppUpdateStatus.UpdateAvailable,
    downloadState: AppDownloadState,
    onUpdateNow: () -> Unit,
    onRetryDownload: () -> Unit,
    onInstallNow: () -> Unit,
    onOpenInstallSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isDownloading = downloadState is AppDownloadState.Downloading
    val permissionNeeded = downloadState is AppDownloadState.InstallPermissionRequired
    val readyToInstall = downloadState is AppDownloadState.ReadyToInstall

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Column {
                    Text(
                        text = if (readyToInstall) "Ready to install" else "Update available",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "v${update.currentVersion}  →  v${update.latestVersion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = update.releaseName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 190.dp),
                ) {
                    Text(
                        text = update.releaseNotes.ifBlank { "Bug fixes and performance improvements." },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                when (downloadState) {
                    is AppDownloadState.Downloading -> {
                        val fraction = downloadState.fraction
                        if (fraction != null) {
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_download_progress"),
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_download_progress"),
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = downloadStatusText(downloadState),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is AppDownloadState.ReadyToInstall -> {
                        Text(
                            text = "The APK is downloaded. Android will ask you to confirm the install.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is AppDownloadState.InstallPermissionRequired -> {
                        Text(
                            text = "StreamPulse TV needs permission to install apps. Open the settings, allow it, then tap Install again.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is AppDownloadState.Failed -> {
                        Text(
                            text = downloadState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    else -> {
                        Text(
                            text = "Download size depends on the release. The update installs over your current app and keeps your data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            when {
                isDownloading -> {
                    TextButton(onClick = onDismiss) {
                        Text("Hide")
                    }
                }
                permissionNeeded -> {
                    TextButton(
                        onClick = onOpenInstallSettings,
                        modifier = Modifier.testTag("update_open_install_settings_btn"),
                    ) {
                        Text("Open settings")
                    }
                }
                readyToInstall -> {
                    TextButton(
                        onClick = onInstallNow,
                        modifier = Modifier.testTag("update_install_now_btn"),
                    ) {
                        Text("Install")
                    }
                }
                downloadState is AppDownloadState.Failed -> {
                    TextButton(
                        onClick = onRetryDownload,
                        modifier = Modifier.testTag("update_retry_btn"),
                    ) {
                        Text("Try again")
                    }
                }
                else -> {
                    TextButton(
                        onClick = onUpdateNow,
                        modifier = Modifier.testTag("update_now_btn"),
                    ) {
                        Text("Update Now")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = if (permissionNeeded) onInstallNow else onDismiss,
                enabled = !isDownloading,
                modifier = Modifier.testTag(
                    if (permissionNeeded) "update_install_retry_btn" else "update_later_btn",
                ),
            ) {
                Text(if (permissionNeeded) "Install now" else "Later")
            }
        },
    )
}

private fun downloadStatusText(state: AppDownloadState.Downloading): String {
    val downloadedMb = state.bytesDownloaded / (1024.0 * 1024.0)
    return if (state.totalBytes > 0L) {
        val totalMb = state.totalBytes / (1024.0 * 1024.0)
        val percent = ((state.bytesDownloaded * 100L) / state.totalBytes).coerceIn(0L, 100L)
        String.format(Locale.US, "Downloading… %d%% (%.1f / %.1f MB)", percent, downloadedMb, totalMb)
    } else {
        String.format(Locale.US, "Downloading… %.1f MB", downloadedMb)
    }
}
