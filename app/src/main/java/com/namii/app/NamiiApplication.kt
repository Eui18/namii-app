package com.namii.app

import android.app.Application
import com.namii.app.core.notifications.domain.repositories.LocalNotificationNotifier
import dagger.hilt.android.HiltAndroidApp
import org.osmdroid.config.Configuration
import java.io.File
import javax.inject.Inject

@HiltAndroidApp
class NamiiApplication : Application() {

    @Inject
    lateinit var localNotificationNotifier: LocalNotificationNotifier

    override fun onCreate() {
        super.onCreate()
        localNotificationNotifier.createChannel()
        Configuration.getInstance().apply {
            userAgentValue = "NamiiAndroidApp/1.0 ($packageName)"
            osmdroidBasePath = File(cacheDir, "osmdroid")
            osmdroidTileCache = File(osmdroidBasePath, "tiles")
        }
    }
}
