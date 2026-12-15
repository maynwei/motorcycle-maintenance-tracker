package com.motorcycletracker

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner

class MotorcycleTrackerTestRunner : AndroidJUnitRunner() {
    override fun newApplication(
        cl: ClassLoader,
        className: String,
        context: Context
    ): Application = super.newApplication(
        cl,
        AndroidTestApplication::class.java.name,
        context
    )
}
