package com.ownik.workprofileswitch

import android.content.Context
import android.content.pm.PackageManager
import android.os.Binder
import android.os.UserHandle
import androidx.annotation.Keep
import java.lang.reflect.InvocationTargetException
import kotlin.system.exitProcess

// Shizuku loads this Binder in its shell/root process using the app's package context.
@Keep
class QuietModePermissionService(private val context: Context) : IQuietModePermissionService.Stub() {
    override fun grantQuietModePermission() {
        val appUid = context.applicationInfo.uid
        check(Binder.getCallingUid() == appUid) { "Unexpected caller UID" }

        val identity = Binder.clearCallingIdentity()
        try {
            // The same package-manager operation as `adb shell pm grant`.
            PackageManager::class.java.getMethod(
                "grantRuntimePermission",
                String::class.java,
                String::class.java,
                UserHandle::class.java,
            ).invoke(
                context.packageManager,
                context.packageName,
                WorkProfileHelper.MODIFY_QUIET_MODE,
                UserHandle.getUserHandleForUid(appUid),
            )
        } catch (e: InvocationTargetException) {
            throw IllegalStateException("Android rejected the permission grant", e.cause)
        } catch (e: ReflectiveOperationException) {
            throw IllegalStateException("Package manager permission API unavailable", e)
        } finally {
            Binder.restoreCallingIdentity(identity)
        }
    }

    override fun destroy() {
        exitProcess(0)
    }
}
