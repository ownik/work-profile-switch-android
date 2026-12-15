package com.ownik.workprofileswitch

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.UserHandle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ownik.workprofileswitch.ui.theme.WorkProfileSwitchTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import kotlin.time.Duration.Companion.seconds

class MainActivity : ComponentActivity() {
    private var hasPermission by mutableStateOf(false)
    private var workProfileHandle by mutableStateOf<UserHandle?>(null)
    private var workProfileEnabled by mutableStateOf(false)
    private var showPermissionDialog by mutableStateOf(false)
    private var foreground by mutableStateOf(false)
    private var shizukuPermissionRequested by mutableStateOf(false)
    private var shizukuSetupInProgress by mutableStateOf(false)
    private val supportViewModel by lazy {
        ViewModelProvider(this)[SupportViewModel::class.java]
    }

    // Fires when the work profile's quiet mode is toggled by anything else -
    // Settings, Samsung Modes/Routines, another app, etc. - so the switch
    // reflects it immediately, without waiting for onResume.
    private val quietModeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            workProfileEnabled = workProfileHandle?.let {
                !WorkProfileHelper.getQuietMode(this@MainActivity, it)
            } ?: false
        }
    }

    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, result ->
        if (requestCode == SHIZUKU_REQUEST_CODE) {
            shizukuPermissionRequested = false
            if (result == PackageManager.PERMISSION_GRANTED) {
                grantQuietModeWithShizuku()
            } else {
                showMessage(R.string.shizuku_permission_denied)
            }
        }
    }

    private val shizukuBinderDeadListener = Shizuku.OnBinderDeadListener {
        if (shizukuPermissionRequested) {
            shizukuPermissionRequested = false
            showMessage(R.string.shizuku_not_running)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The theme handles transparent bars on Android 11–14 without legacy Window setters.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val lightTheme = !resources.configuration.isNightModeActive
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = lightTheme
            isAppearanceLightNavigationBars = lightTheme
        }

        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        Shizuku.addBinderDeadListener(shizukuBinderDeadListener)

        updateState()

        setContent {
            WorkProfileSwitchTheme {
                val supportState = supportViewModel.state
                LaunchedEffect(
                    foreground, hasPermission, workProfileHandle, showPermissionDialog, supportState
                ) {
                    if (foreground && !showPermissionDialog) {
                        supportViewModel.maybeShowPrompt(
                            setupComplete = hasPermission && workProfileHandle != null
                        )
                    }
                }
                Surface {
                    MainScreen(
                        hasPermission = hasPermission,
                        workProfileFound = workProfileHandle != null,
                        workProfileEnabled = workProfileEnabled,
                        onToggleWorkProfile = {
                            toggleWorkProfile()
                        },
                        onShowPermissionDialog = {
                            showPermissionDialog = true
                        },
                        onSupportDeveloper = { supportViewModel.openDialog() },
                    )

                    if (supportState.dialogVisible) {
                        SupportDialog(
                            state = supportState,
                            onPurchase = { supportViewModel.purchase(this@MainActivity, it) },
                            onRetry = { supportViewModel.refresh() },
                            onDismiss = { supportViewModel.dismissDialog() },
                            onLater = { supportViewModel.remindLater() },
                            onNeverAsk = { supportViewModel.neverAsk() },
                        )
                    }

                    if (showPermissionDialog) {
                        PermissionGuideDialog(
                            onDismiss = {
                                showPermissionDialog = false
                            },
                            onShizukuSetup = ::setUpWithShizuku,
                            shizukuSetupInProgress = shizukuPermissionRequested || shizukuSetupInProgress,
                        )
                    }
                }
            }
        }

        // MODIFY_QUIET_MODE has no grant/revoke broadcast, so poll it while the
        // activity is at least STARTED. Catches a permission change made
        // outside the app (adb, system Settings) while MainActivity stays open.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    val current = WorkProfileHelper.hasQuietModePermission(this@MainActivity)
                    if (!shizukuSetupInProgress && current != hasPermission) {
                        updateState()
                        showMessage(
                            if (current) R.string.permission_granted else R.string.permission_revoked
                        )
                    }
                    delay(PERMISSION_POLL_INTERVAL)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateState()
        foreground = true
        supportViewModel.refresh()
    }

    override fun onPause() {
        foreground = false
        super.onPause()
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this,
            quietModeReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
                addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStop() {
        super.onStop()
        unregisterReceiver(quietModeReceiver)
    }

    private fun updateState() {
        hasPermission = WorkProfileHelper.hasQuietModePermission(this)
        workProfileHandle = WorkProfileHelper.findWorkProfileHandle(this)
        workProfileEnabled = workProfileHandle?.let {
            !WorkProfileHelper.getQuietMode(this, it)
        } ?: false
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        Shizuku.removeBinderDeadListener(shizukuBinderDeadListener)
        super.onDestroy()
    }

    private fun setUpWithShizuku() {
        if (shizukuPermissionRequested || shizukuSetupInProgress) return
        try {
            when {
                !Shizuku.pingBinder() -> showMessage(R.string.shizuku_not_running)
                Shizuku.getVersion() < 13 -> showMessage(R.string.shizuku_update_needed)
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> {
                    grantQuietModeWithShizuku()
                }
                Shizuku.shouldShowRequestPermissionRationale() -> {
                    showMessage(R.string.shizuku_permission_denied)
                }
                else -> {
                    shizukuPermissionRequested = true
                    Shizuku.requestPermission(SHIZUKU_REQUEST_CODE)
                }
            }
        } catch (e: RuntimeException) {
            shizukuPermissionRequested = false
            Log.w(TAG, "Shizuku authorization failed", e)
            showMessage(R.string.shizuku_setup_failed)
        }
    }

    private fun grantQuietModeWithShizuku() {
        if (shizukuSetupInProgress) return
        shizukuSetupInProgress = true
        lifecycleScope.launch {
            try {
                ShizukuSetup.grantQuietModePermission(applicationContext)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Shizuku permission grant failed", e)
            } finally {
                shizukuSetupInProgress = false
            }

            updateState()
            if (hasPermission) {
                showPermissionDialog = false
                showMessage(R.string.permission_granted)
            } else {
                showMessage(R.string.shizuku_setup_failed)
            }
        }
    }

    private fun showMessage(message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private suspend fun toggleWorkProfile() {
        val profile = workProfileHandle ?: return
        val quietModeEnabled = workProfileEnabled
        val message = withContext(Dispatchers.IO) {
            WorkProfileHelper.setQuietMode(this@MainActivity, profile, quietModeEnabled)
        }
        updateState()
        message?.let(::showMessage)
    }

    private companion object {
        const val TAG = "MainActivity"
        const val SHIZUKU_REQUEST_CODE = 1
        val PERMISSION_POLL_INTERVAL = 1.seconds
    }
}