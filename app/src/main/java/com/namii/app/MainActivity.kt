package com.namii.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.namii.app.core.navigation.MainAppScreen
import com.namii.app.core.notifications.data.NotificationConstants
import com.namii.app.core.notifications.data.NotificationPayloadParser
import com.namii.app.core.notifications.domain.repositories.PendingNotificationRepository
import com.namii.app.ui.theme.ÑamiiTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var pendingNotificationRepository: PendingNotificationRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            handleNotificationIntent(intent)
        }
        enableEdgeToEdge()
        setContent {
            ÑamiiTheme {
                MainAppScreen()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val destination = NotificationPayloadParser.parseIntentExtras(intent?.extras)
        if (destination != null) {
            pendingNotificationRepository.submit(destination)
            intent?.removeExtra(NotificationConstants.KEY_TYPE)
        }
    }
}
