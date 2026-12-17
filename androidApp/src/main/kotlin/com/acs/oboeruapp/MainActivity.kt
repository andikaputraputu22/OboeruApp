package com.acs.oboeruapp

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.acs.oboeruapp.core.notification.AndroidNotificationPermissionBridge
import com.acs.oboeruapp.injection.AndroidAuthBridge

class MainActivity : ComponentActivity() {

    private var isAppReady = false

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        AndroidNotificationPermissionBridge.onPermissionResult(granted)
    }

    private val launchNotificationPermissionRequest: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            AndroidNotificationPermissionBridge.onPermissionResult(true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { !isAppReady }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        AndroidNotificationPermissionBridge.attach(launchNotificationPermissionRequest)
        AndroidAuthBridge.handleDeepLink(intent)

        setContent {
            App(
                onAppReady = { isAppReady = true }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        AndroidAuthBridge.handleDeepLink(intent)
    }

    override fun onDestroy() {
        AndroidNotificationPermissionBridge.detach(launchNotificationPermissionRequest)
        super.onDestroy()
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}