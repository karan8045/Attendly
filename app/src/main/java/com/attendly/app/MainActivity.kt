package com.attendly.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.attendly.app.notifications.NotificationHelper
import com.attendly.app.ui.AttendlyApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialTab = intent?.getStringExtra(NotificationHelper.EXTRA_NAV_DESTINATION)
        setContent {
            AttendlyApp(initialTab = initialTab)
        }
    }
}
