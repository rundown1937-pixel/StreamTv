package com.example.ui.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File

/** Shares a downloaded APK with the system package installer and guides the user
 *  through the Android 8+ "install unknown apps" permission. */
object ApkInstaller {

    private const val TAG = "ApkInstaller"
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    private fun authority(context: Context): String = "${context.packageName}.fileprovider"

    /** Android 8 (API 26) and newer need per-app install permission. */
    fun canInstallPackages(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    /** Opens the system screen where the user allows installs from this app. */
    @SuppressLint("InlinedApi")
    fun openInstallPermissionSettings(context: Context): Boolean {
        // ACTION_MANAGE_UNKNOWN_APP_SOURCES is a String constant, so it is safe to reference
        // on older versions. The screen only exists from Android 8; there startActivity
        // throws ActivityNotFoundException, which the catch below turns into false.
        return try {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                "package:${context.packageName}".toUri(),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Cannot open install permission settings", e)
            false
        }
    }

    /** Launches the package installer for [file]. Returns false if the intent cannot start. */
    fun installApk(context: Context, file: File): Boolean {
        if (!file.exists() || file.length() <= 0L) {
            Log.e(TAG, "Update APK is missing or empty: ${file.absolutePath}")
            return false
        }
        return try {
            val uri = FileProvider.getUriForFile(context, authority(context), file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, APK_MIME_TYPE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Cannot start the package installer", e)
            false
        }
    }

    /** Opens this app's system details page when the installer intent is not available. */
    fun openAppSettings(context: Context): Boolean {
        return try {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    "package:${context.packageName}".toUri(),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            true
        } catch (e: Exception) {
            Log.e(TAG, "Cannot open app settings", e)
            false
        }
    }
}
