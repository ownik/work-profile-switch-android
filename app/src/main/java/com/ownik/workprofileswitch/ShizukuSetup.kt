package com.ownik.workprofileswitch

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

object ShizukuSetup {
    suspend fun grantQuietModePermission(context: Context) {
        val args = Shizuku.UserServiceArgs(ComponentName(context, QuietModePermissionService::class.java))
            .daemon(false)
            .processNameSuffix("shizuku_permissions")
        val service = CompletableDeferred<IQuietModePermissionService>()
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                service.complete(IQuietModePermissionService.Stub.asInterface(binder))
            }

            override fun onServiceDisconnected(name: ComponentName) {
                service.completeExceptionally(IllegalStateException("Shizuku service disconnected"))
            }
        }
        try {
            Shizuku.bindUserService(args, connection)
            val permissionService = withTimeoutOrNull(10_000) { service.await() }
                ?: error("Timed out waiting for the Shizuku permission service")
            withContext(Dispatchers.IO) {
                permissionService.grantQuietModePermission()
            }
        } finally {
            runCatching { Shizuku.unbindUserService(args, connection, true) }
                .onFailure { Log.w("ShizukuSetup", "Could not stop the permission service", it) }
        }
    }
}
