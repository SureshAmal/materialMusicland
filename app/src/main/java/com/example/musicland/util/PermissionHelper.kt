package com.example.musicland.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat

object PermissionHelper {

    private const val TAG = "PermissionHelper"

    /** Get required permissions based on Android version */
    fun getRequiredPermissions(): List<String> {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                listOf(Manifest.permission.READ_MEDIA_AUDIO)
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
                listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            else -> {
                // Below API 23, permissions are granted at install time
                emptyList()
            }
        }
    }

    /** Check if all required permissions are granted */
    fun hasRequiredPermissions(context: Context): Boolean {
        val requiredPermissions = getRequiredPermissions()

        if (requiredPermissions.isEmpty()) {
            // No runtime permissions required for this Android version
            return true
        }

        val allGranted =
                requiredPermissions.all { permission ->
                    val granted =
                            ContextCompat.checkSelfPermission(context, permission) ==
                                    PackageManager.PERMISSION_GRANTED
                    Log.d(TAG, "Permission $permission: ${if (granted) "GRANTED" else "DENIED"}")
                    granted
                }

        Log.d(TAG, "All required permissions granted: $allGranted")
        Log.d(TAG, "Android version: ${Build.VERSION.SDK_INT}")
        Log.d(TAG, "Required permissions: $requiredPermissions")

        return allGranted
    }

    /** Check if we can read media files with current permissions */
    fun canReadMediaFiles(context: Context): Boolean {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
                ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.READ_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
            }
            else -> {
                // Pre-Marshmallow: permissions granted at install time
                true
            }
        }
    }

    /** Get user-friendly permission explanation */
    fun getPermissionExplanation(): String {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                "MusicLand needs permission to access your audio files to play music. This permission only allows reading audio files and does not access your personal data."
            }
            else -> {
                "MusicLand needs permission to access your device storage to find and play music files. This allows the app to scan for audio files on your device."
            }
        }
    }

    /** Get permission rationale for user */
    fun getPermissionRationale(): String {
        return "Without this permission, MusicLand cannot access your music library and will not be able to play any songs. Please grant the permission to enjoy your music."
    }

    /** Log permission status for debugging */
    fun logPermissionStatus(context: Context) {
        Log.d(TAG, "=== Permission Status Debug ===")
        Log.d(TAG, "Android SDK: ${Build.VERSION.SDK_INT}")
        Log.d(TAG, "Android Release: ${Build.VERSION.RELEASE}")

        val requiredPermissions = getRequiredPermissions()
        Log.d(TAG, "Required permissions: $requiredPermissions")

        if (requiredPermissions.isEmpty()) {
            Log.d(TAG, "No runtime permissions required for this Android version")
        } else {
            requiredPermissions.forEach { permission ->
                val status =
                        when (ContextCompat.checkSelfPermission(context, permission)) {
                            PackageManager.PERMISSION_GRANTED -> "GRANTED"
                            PackageManager.PERMISSION_DENIED -> "DENIED"
                            else -> "UNKNOWN"
                        }
                Log.d(TAG, "$permission: $status")
            }
        }

        Log.d(TAG, "Can read media files: ${canReadMediaFiles(context)}")
        Log.d(TAG, "Has all required permissions: ${hasRequiredPermissions(context)}")
        Log.d(TAG, "===============================")
    }
}
