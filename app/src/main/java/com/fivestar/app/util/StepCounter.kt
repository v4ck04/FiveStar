package com.fivestar.app.util

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Čita senzor koraka telefona (TYPE_STEP_COUNTER).
 * Senzor vraća ukupan broj koraka od poslednjeg paljenja telefona,
 * zato pamtimo "početnu vrednost" za svaki dan i računamo razliku.
 */
open class StepCounter(private val context: Context) {

    private val prefs = context.getSharedPreferences("steps", Context.MODE_PRIVATE)
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    open val isAvailable: Boolean get() = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null

    open fun todaySteps(): Flow<Int> = callbackFlow {
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (sensor == null) {
            close()
            return@callbackFlow
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val total = event.values[0].toInt()
                val day = DateUtils.todayKey()
                val savedDay = prefs.getString("day", null)
                var baseline = prefs.getInt("baseline", -1)
                // Novi dan ili restart telefona (brojač krenuo od nule)
                if (savedDay != day || baseline < 0 || total < baseline) {
                    val carried = if (savedDay == day) prefs.getInt("carried", 0) + prefs.getInt("last", 0) else 0
                    baseline = total
                    prefs.edit().putString("day", day).putInt("baseline", baseline).putInt("carried", carried).apply()
                }
                val steps = prefs.getInt("carried", 0) + (total - baseline)
                prefs.edit().putInt("last", total - baseline).apply()
                trySend(steps)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose { sensorManager.unregisterListener(listener) }
    }
}
