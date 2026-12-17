package com.fivestar.app

import android.app.Application
import com.fivestar.app.util.Reminders

class FiveStarApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Reminders.createChannel(this)
        Reminders.scheduleDaily(this)
    }
}
