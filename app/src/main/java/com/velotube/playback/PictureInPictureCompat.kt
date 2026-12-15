package com.velotube.playback

import android.app.Activity
import android.app.AppOpsManager
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.util.Log

object PictureInPictureCompat {
    private const val TAG = "PictureInPictureCompat"

    fun isAvailable(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    fun isAllowed(context: Context): Boolean {
        if (!isAvailable(context)) return false
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return true
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_PICTURE_IN_PICTURE, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_PICTURE_IN_PICTURE, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun setParamsSafe(activity: Activity, params: PictureInPictureParams) {
        if (!isAllowed(activity)) return
        try {
            activity.setPictureInPictureParams(params)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "setPictureInPictureParams skipped: ${e.message}")
        } catch (e: SecurityException) {
            Log.w(TAG, "setPictureInPictureParams denied: ${e.message}")
        }
    }

    fun enterSafe(activity: Activity, params: PictureInPictureParams): Boolean {
        if (!isAllowed(activity)) return false
        return try {
            activity.enterPictureInPictureMode(params)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "enterPictureInPictureMode skipped: ${e.message}")
            false
        } catch (e: SecurityException) {
            Log.w(TAG, "enterPictureInPictureMode denied: ${e.message}")
            false
        }
    }
}
