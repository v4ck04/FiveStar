package com.fivestar.app

import android.app.Application
import android.content.Intent
import com.fivestar.app.data.demo.DemoContainer
import com.fivestar.app.data.model.UserRole
import com.fivestar.app.util.Reminders

class FiveStarApp : Application() {
    private val firebase by lazy { FirebaseContainer(this) }
    private var demo: DemoContainer? = null

    /** Trenutni izvor podataka: Firebase ili (u demo režimu) podaci u memoriji. */
    val container: AppContainer get() = demo ?: firebase

    override fun onCreate() {
        super.onCreate()
        Reminders.createChannel(this)
        Reminders.scheduleDaily(this)
    }

    /** Ulazak u demo režim kao klijent, trener ili admin. */
    fun enterDemo(role: UserRole) {
        demo = DemoContainer(this, role, onExit = ::exitDemo)
        restartUi()
    }

    fun exitDemo() {
        demo = null
        restartUi()
    }

    /**
     * Ponovo pokreće ekran (nova Activity = novi ViewModel-i), da bi svi ekrani
     * počeli da koriste novi izvor podataka.
     */
    private fun restartUi() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_SKIP_INTRO, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        )
    }
}
