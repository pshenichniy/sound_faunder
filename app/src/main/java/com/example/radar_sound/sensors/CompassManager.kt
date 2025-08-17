package com.example.radar_sound.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.roundToInt

class CompassManager(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private var currentAzimuth = 0f
    private var isListening = false

    /* Проверка наличия датчиков */
    fun hasCompass(): Boolean {
        return sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null
    }

    fun hasAccelerometer(): Boolean {
        return sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
    }

    fun hasAllRequiredSensors(): Boolean {
        return hasCompass() && hasAccelerometer()
    }

    /* Управление датчиками */
    fun startListening() {
        if (!isListening && hasAllRequiredSensors()) {
            sensorManager.registerListener(
                this,
                sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD),
                SensorManager.SENSOR_DELAY_GAME
            )
            sensorManager.registerListener(
                this,
                sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER),
                SensorManager.SENSOR_DELAY_GAME
            )
            isListening = true
        }
    }

    fun stopListening() {
        if (isListening) {
            sensorManager.unregisterListener(this)
            isListening = false
        }
    }

    /* Обработка данных датчиков */
    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_MAGNETIC_FIELD -> {
                currentAzimuth = event.values[0]
            }
            Sensor.TYPE_ACCELEROMETER -> {
                // Обработка данных акселерометра при необходимости
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Логирование изменения точности при необходимости
    }

    /* Публичные методы */
    fun getCurrentAzimuth(): Float {
        return (currentAzimuth + 360) % 360  // Нормализация угла (0-360)
    }

    fun getSoundDirection(microphoneAngle: Float): Float {
        return (getCurrentAzimuth() + microphoneAngle) % 360
    }
}