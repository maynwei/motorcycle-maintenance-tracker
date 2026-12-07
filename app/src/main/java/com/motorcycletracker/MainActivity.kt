package com.motorcycletracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.motorcycletracker.ui.AppShellScreen
import com.motorcycletracker.ui.theme.MotorcycleMaintenanceTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MotorcycleMaintenanceTrackerTheme {
                AppShellScreen()
            }
        }
    }
}
