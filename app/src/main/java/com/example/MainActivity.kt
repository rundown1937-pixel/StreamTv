package com.example

import android.Manifest
import android.app.AlertDialog
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Rational
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.ui.screens.AppSplashScreen
import com.example.ui.screens.MainNavigationScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.util.LiveSystemInsets
import com.example.ui.util.LocalLiveSystemInsets
import com.example.ui.viewmodel.TVViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private companion object {
        const val LOCAL_NETWORK_PERMISSION_REQUESTED = "local_network_permission_requested"
        const val STARTUP_PERMISSIONS_REQUESTED = "startup_permissions_requested"
    }

    private val viewModel: TVViewModel by viewModels()
    private val startupPermissionsReady = MutableStateFlow(value = false)
    private val liveSystemInsets = MutableStateFlow<LiveSystemInsets?>(null)
    private var localNetworkPermissionDialog: AlertDialog? = null
    private var isCurrentThemeLight: Boolean = false
    private var lastAppliedFullscreenBars: Boolean? = null
    private val reapplyInsetsRunnable = Runnable {
        if (!isDestroyed && !isFinishing) {
            syncLiveInsetsFromRoot()
            applySystemBars(viewModel.isFullscreen.value, force = false)
            ViewCompat.requestApplyInsets(window.decorView)
        }
    }

    private val startupPermissionsLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            if ((Build.VERSION.SDK_INT >= 37) && results.containsKey(Manifest.permission.ACCESS_LOCAL_NETWORK)) {
                viewModel.onLocalNetworkPermissionResult(
                    results[Manifest.permission.ACCESS_LOCAL_NETWORK] == true,
                )
            }
            startupPermissionsReady.value = true
        }

    private val localNetworkPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            viewModel.onLocalNetworkPermissionResult(granted)
            if (!granted) {
                val wasRequested = getSharedPreferences("stream_pulse_permissions", MODE_PRIVATE)
                    .getBoolean(LOCAL_NETWORK_PERMISSION_REQUESTED, false)
                if (wasRequested && !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_LOCAL_NETWORK)) {
                    showLocalNetworkPermissionPrompt()
                } else {
                    Toast.makeText(
                        this,
                        "Local IPTV streams and playlists need local network access.",
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }

    private fun requestRequiredStartupPermissions() {
        val missingPermissions = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (Build.VERSION.SDK_INT >= 37 &&
                ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.ACCESS_LOCAL_NETWORK)
            }
        }

        if (missingPermissions.isEmpty()) {
            startupPermissionsReady.value = true
            return
        }

        val prefs = getSharedPreferences("stream_pulse_permissions", MODE_PRIVATE)
        val alreadyPrompted = prefs.getBoolean(STARTUP_PERMISSIONS_REQUESTED, false)
        val canPromptAny = !alreadyPrompted || missingPermissions.any { shouldShowRequestPermissionRationale(it) }
        if (!canPromptAny) {
            startupPermissionsReady.value = true
            return
        }

        prefs.edit {
            putBoolean(STARTUP_PERMISSIONS_REQUESTED, true)
            if (missingPermissions.contains(Manifest.permission.ACCESS_LOCAL_NETWORK)) {
                putBoolean(LOCAL_NETWORK_PERMISSION_REQUESTED, true)
            }
        }
        startupPermissionsLauncher.launch(missingPermissions.toTypedArray())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_MUSIC

        // Request all applicable runtime permissions upfront before transitioning out of splash
        requestRequiredStartupPermissions()

        // Defer non-critical analytics and ads off the UI thread and critical startup frame path
        val appContext = applicationContext
        lifecycleScope.launch(Dispatchers.Default) {
            com.example.util.AnalyticsManager.initialize(appContext)
            com.example.util.AnalyticsManager.logScreenView("HOME")
            com.example.util.AdManager.initialize(appContext)
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.enterPipRequest.collect {
                        enterSystemPip()
                    }
                }
                launch {
                    viewModel.isFullscreen.collect { fullscreen ->
                        updateFullscreenOrientation(fullscreen)
                    }
                }
                launch {
                    viewModel.localNetworkPermissionRequested.collect { requested ->
                        if (requested) showLocalNetworkPermissionPrompt()
                    }
                }
            }
        }

        handleIntent(intent)

        setContent {
            val themeMode by viewModel.appThemeMode.collectAsState()
            val isFullscreen by viewModel.isFullscreen.collectAsState()
            val currentLiveInsets by liveSystemInsets.collectAsState()
            val isLightTheme = themeMode == com.example.ui.theme.AppThemeMode.WHITE
            androidx.compose.runtime.LaunchedEffect(isLightTheme, isFullscreen) {
                isCurrentThemeLight = isLightTheme
                val useLightBars = isLightTheme && !isFullscreen
                val barStyle = if (useLightBars) {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
                applySystemBars(isFullscreen, force = true)
                if (!isFullscreen) {
                    scheduleFreshWindowInsets()
                }
            }

            CompositionLocalProvider(LocalLiveSystemInsets provides currentLiveInsets) {
                MyApplicationTheme(themeMode = themeMode) {
                    val isLaunchFinished by viewModel.isAppLaunchCountdownFinished.collectAsState()
                    val permissionsReady by startupPermissionsReady.collectAsState()

                    Surface(modifier = Modifier.fillMaxSize()) {
                        Crossfade(
                            targetState = isLaunchFinished && permissionsReady,
                            label = "app_launch_crossfade",
                        ) { ready ->
                            if (!ready) {
                                AppSplashScreen(
                                    viewModel = viewModel,
                                    permissionsReady = permissionsReady,
                                    onFinished = {
                                        viewModel.completeAppLaunch()
                                    },
                                )
                            } else {
                                MainNavigationScreen(viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }

        val contentRoot = findViewById<android.view.View>(android.R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(contentRoot) { view, insets ->
            updateLiveInsets(insets)
            ViewCompat.onApplyWindowInsets(view, insets)
        }
        contentRoot.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            if ((right - left != oldRight - oldLeft) || (bottom - top != oldBottom - oldTop)) {
                syncLiveInsetsFromRoot()
            }
        }
        scheduleFreshWindowInsets()
    }

    override fun onResume() {
        super.onResume()
        scheduleFreshWindowInsets()
    }

    private fun updateLiveInsets(insets: WindowInsetsCompat) {
        val next = LiveSystemInsets.from(insets)
        if (liveSystemInsets.value != next) {
            liveSystemInsets.value = next
        }
    }

    private fun syncLiveInsetsFromRoot() {
        ViewCompat.getRootWindowInsets(window.decorView)?.let(::updateLiveInsets)
    }

    private fun applySystemBars(fullscreen: Boolean, force: Boolean = false) {
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        val stateChanged = force || (lastAppliedFullscreenBars != fullscreen)
        lastAppliedFullscreenBars = fullscreen
        if (fullscreen) {
            windowInsetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            windowInsetsController.isAppearanceLightStatusBars = false
            windowInsetsController.isAppearanceLightNavigationBars = false
            if (stateChanged) {
                windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
            }
        } else {
            windowInsetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            windowInsetsController.isAppearanceLightStatusBars = isCurrentThemeLight
            windowInsetsController.isAppearanceLightNavigationBars = isCurrentThemeLight
            val rootInsets = ViewCompat.getRootWindowInsets(window.decorView)
            val barsHidden = rootInsets != null && !rootInsets.isVisible(WindowInsetsCompat.Type.systemBars())
            if (stateChanged || barsHidden) {
                windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    private fun scheduleFreshWindowInsets() {
        val decor = window.decorView
        decor.removeCallbacks(reapplyInsetsRunnable)
        syncLiveInsetsFromRoot()
        ViewCompat.requestApplyInsets(decor)
        decor.post(reapplyInsetsRunnable)
        decor.postDelayed(reapplyInsetsRunnable, 120L)
        decor.postDelayed(reapplyInsetsRunnable, 300L)
        decor.postDelayed(reapplyInsetsRunnable, 550L)
    }

    private fun updateFullscreenOrientation(fullscreen: Boolean) {
        if (fullscreen) {
            // Open channels directly in landscape (supports both normal & reverse landscape)
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            applySystemBars(fullscreen = true, force = true)
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            // Allow full vertical & horizontal orientation across all browse screens
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            applySystemBars(fullscreen = false, force = true)
            scheduleFreshWindowInsets()
            // Only clear keep-screen-on if not playing
            if (!viewModel.isPlaying.value) {
                window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    fun toggleScreenOrientation() {
        requestedOrientation = if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        scheduleFreshWindowInsets()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val fullscreen = viewModel.isFullscreen.value
        applySystemBars(fullscreen, force = false)
        scheduleFreshWindowInsets()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            val fullscreen = viewModel.isFullscreen.value
            applySystemBars(fullscreen, force = false)
            if (!fullscreen) {
                scheduleFreshWindowInsets()
            } else {
                syncLiveInsetsFromRoot()
            }
        }
    }

    private fun showLocalNetworkPermissionPrompt() {
        if (Build.VERSION.SDK_INT < 37) {
            viewModel.onLocalNetworkPermissionResult(granted = true)
            return
        }
        val permission = Manifest.permission.ACCESS_LOCAL_NETWORK
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            viewModel.onLocalNetworkPermissionResult(granted = true)
            return
        }
        if (localNetworkPermissionDialog?.isShowing == true) return

        val preferences = getSharedPreferences("stream_pulse_permissions", MODE_PRIVATE)
        val wasRequested = preferences.getBoolean(LOCAL_NETWORK_PERMISSION_REQUESTED, false)
        val permanentlyDenied = wasRequested && !shouldShowRequestPermissionRationale(permission)
        val message = if (permanentlyDenied) {
            "Local network access is disabled. Open app settings to allow playback of IPTV streams and playlists hosted on your Wi-Fi network."
        } else {
            "StreamPulse needs local network access only for IPTV streams and playlists hosted on your Wi-Fi network. Internet streams continue to work without it."
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Local network access")
            .setMessage(message)
            .setNegativeButton("Not now") { _, _ ->
                viewModel.onLocalNetworkPermissionResult(granted = false)
            }
            .setPositiveButton(if (permanentlyDenied) "Open settings" else "Continue") { _, _ ->
                if (permanentlyDenied) {
                    startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", packageName, null)
                        },
                    )
                } else {
                    preferences.edit { putBoolean(LOCAL_NETWORK_PERMISSION_REQUESTED, true) }
                    localNetworkPermissionLauncher.launch(permission)
                }
            }
            .setOnCancelListener {
                viewModel.onLocalNetworkPermissionResult(granted = false)
            }
            .create()
        localNetworkPermissionDialog = dialog
        dialog.setOnDismissListener {
            if (localNetworkPermissionDialog === dialog) localNetworkPermissionDialog = null
        }
        dialog.show()
    }

    fun enterSystemPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
                return
            }
            try {
                val paramsBuilder = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    paramsBuilder.setAutoEnterEnabled(true)
                }

                val sourceRectHint = android.graphics.Rect()
                if (window.decorView.getGlobalVisibleRect(sourceRectHint)) {
                    paramsBuilder.setSourceRectHint(sourceRectHint)
                }

                enterPictureInPictureMode(paramsBuilder.build())
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (viewModel.isPlaying.value && (viewModel.currentChannel.value != null)) {
            enterSystemPip()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        viewModel.setPipMode(isInPictureInPictureMode)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return

        val channelId = intent.getStringExtra("auto_play_channel_id") ?: return
        lifecycleScope.launch {
            viewModel.completeAppLaunch()
            viewModel.playChannelById(channelId, directLandscape = true)
        }
    }

    override fun onDestroy() {
        window.decorView.removeCallbacks(reapplyInsetsRunnable)
        localNetworkPermissionDialog?.dismiss()
        localNetworkPermissionDialog = null
        super.onDestroy()
    }
}
