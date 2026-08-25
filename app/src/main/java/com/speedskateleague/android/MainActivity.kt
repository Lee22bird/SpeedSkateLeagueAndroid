package com.speedskateleague.android

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.speedskateleague.android.push.MeetReminderScheduler
import com.speedskateleague.android.push.PendingNotificationRouteStore
import com.speedskateleague.android.push.PushBootstrap
import com.speedskateleague.android.ui.auth.LoginScreen
import com.speedskateleague.android.ui.nav.SslNavHost
import com.speedskateleague.android.ui.theme.SpeedSkateLeagueTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* no-op: push simply won't show a banner if denied */ }

    // Bumped on every notification-tap intent so the nav host re-checks the
    // pending route (covers warm taps as well as the cold-launch first read).
    private val routeTrigger = mutableIntStateOf(0)

    /** Pull any notification routing payload off a launch/tap intent into the store. */
    private fun captureNotificationRoute(intent: Intent?) {
        val extras = intent?.extras ?: return
        val data = extras.keySet().mapNotNull { key -> extras.getString(key)?.let { key to it } }.toMap()
        if (data.isNotEmpty()) PendingNotificationRouteStore.capture(data)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureNotificationRoute(intent)
        routeTrigger.intValue++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val apiClient = (application as SslApplication).apiClient

        // Cold-launch from a notification tap: the route is on the launch intent.
        captureNotificationRoute(intent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (apiClient.isSignedIn()) {
            lifecycleScope.launch {
                PushBootstrap.registerCurrentToken(applicationContext, apiClient)
            }
        }

        setContent {
            SpeedSkateLeagueTheme {
                var isSignedIn by remember { mutableStateOf(apiClient.isSignedIn()) }

                if (isSignedIn) {
                    val trigger by routeTrigger
                    SslNavHost(
                        routeTrigger = trigger,
                        onSignOut = {
                            lifecycleScope.launch {
                                PushBootstrap.unregisterCurrentToken(applicationContext, apiClient)
                                MeetReminderScheduler.cancelAllReminders(applicationContext)
                                apiClient.signOut()
                                isSignedIn = false
                            }
                        },
                    )
                } else {
                    LoginScreen(onLoggedIn = { isSignedIn = true })
                }
            }
        }
    }
}
