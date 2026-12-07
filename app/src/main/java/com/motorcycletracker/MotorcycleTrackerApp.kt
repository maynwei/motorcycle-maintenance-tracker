package com.motorcycletracker

import android.app.Application
import com.motorcycletracker.di.AppContainer

/**
 * Application entry point holding the single manual dependency container for the MVP.
 */
class MotorcycleTrackerApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
