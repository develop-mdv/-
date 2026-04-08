package ru.eggtimer.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class EggTimerApp : Application() {
    override fun onCreate() {
        super.onCreate()
    }
}
