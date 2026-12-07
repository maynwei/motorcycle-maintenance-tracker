package com.motorcycletracker

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.motorcycletracker.ui.navigation.AppNavGraph
import com.motorcycletracker.ui.theme.MotorcycleMaintenanceTrackerTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as MotorcycleTrackerApp).container
        setContent {
            MotorcycleMaintenanceTrackerTheme {
                AppNavGraph(container = container)
            }
        }
    }
}
