package com.ownik.workprofileswitch

import android.content.Context
import android.content.pm.PackageManager
import android.os.UserHandle
import android.os.UserManager
import android.util.Log
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat

object WorkProfileHelper {

    private const val TAG = "WorkProfileHelper"
    internal const val MODIFY_QUIET_MODE = "android.permission.MODIFY_QUIET_MODE"

    fun hasQuietModePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, MODIFY_QUIET_MODE) == PackageManager.PERMISSION_GRANTED

    /**
     * Toggles the work profile's quiet mode.
     * quietModeEnabled = true  -> work profile apps are PAUSED (profile off)
     * quietModeEnabled = false -> work profile apps are ACTIVE (profile on)
     *
     * Returns a message resource if Android needs credentials or rejects the request.
     */
    @StringRes
    fun setQuietMode(context: Context, workProfileHandle: UserHandle, quietModeEnabled: Boolean): Int? {
        if (!hasQuietModePermission(context)) return R.string.work_profile_permission_required

        val userManager = context.getSystemService(UserManager::class.java)
        return try {
            if (userManager.requestQuietModeEnabled(quietModeEnabled, workProfileHandle)) {
                null
            } else {
                R.string.work_profile_unlock_required
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Android denied the quiet mode request", e)
            R.string.work_profile_toggle_failed
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "The work profile is no longer available", e)
            R.string.work_profile_toggle_failed
        }
    }

    /**
     * Get the work profile's quiet mode state.
     */
    fun getQuietMode(context: Context, workProfileHandle: UserHandle): Boolean {
        val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
        return userManager.isQuietModeEnabled(workProfileHandle)
    }

    /**
     * The app must be running in the PERSONAL profile for this to work.
     * getUserProfiles() returns every profile associated with the current
     * user group (personal + any work profiles); we pick the one that
     * isn't our own handle.
     */
     fun findWorkProfileHandle(context: Context): UserHandle? {
        val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
        val myHandle = android.os.Process.myUserHandle()
        return userManager.userProfiles.firstOrNull { it != myHandle }
    }
}
