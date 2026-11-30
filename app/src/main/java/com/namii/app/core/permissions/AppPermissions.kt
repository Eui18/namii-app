package com.namii.app.core.permissions

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit

private const val PREFS_NAME = "namii_permission_prefs"

fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

fun Context.markPermissionsRequested(vararg permissions: String) {
    val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit {
        permissions.forEach { putBoolean(it, true) }
    }
}

fun Context.isPermissionPermanentlyDenied(vararg permissions: String): Boolean {
    val activity = findActivity() ?: return false
    val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val denied = permissions.filter {
        ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
    }
    if (denied.isEmpty()) return false
    return denied.all {
        prefs.getBoolean(it, false) &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
    }
}

fun Context.openAppSettings(): Boolean {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null)
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
        startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}