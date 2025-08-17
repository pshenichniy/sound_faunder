package com.example.radar_sound.ui

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI

class CompassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // Кисти для рисования
    private val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        color = Color.WHITE
    }

    private val markerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.WHITE
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 48f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    private val soundIndicatorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.RED
    }

    // Текущие значения
    private var azimuth = 0f
    private var soundDirection = 0f

    fun updateDirections(newAzimuth: Float, newSoundDirection: Float) {
        azimuth = newAzimuth
        soundDirection = newSoundDirection
        invalidate() // Триггерим перерисовку
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val centerX = width / 2f
        val centerY = height / 2f
        val radius = minOf(width, height) * 0.4f

        // 1. Рисуем основной круг компаса
        canvas.drawCircle(centerX, centerY, radius, circlePaint)

        // 2. Рисуем метки направлений
        for (angle in 0 until 360 step 15) {
            val angleRad = angle * PI / 180f
            val isMajor = angle % 90 == 0

            val startX = centerX + radius * cos(angleRad).toFloat()
            val startY = centerY + radius * sin(angleRad).toFloat()

            val lineLength = if (isMajor) 0.85f else 0.9f
            val endX = centerX + radius * lineLength * cos(angleRad).toFloat()
            val endY = centerY + radius * lineLength * sin(angleRad).toFloat()

            canvas.drawLine(startX, startY, endX, endY, markerPaint)

            // Подписи для основных направлений
            if (isMajor) {
                val textX = centerX + radius * 0.75f * cos(angleRad).toFloat()
                val textY = centerY + radius * 0.75f * sin(angleRad).toFloat()

                canvas.drawText(
                    when (angle) {
                        0 -> "N"
                        90 -> "E"
                        180 -> "S"
                        270 -> "W"
                        else -> angle.toString()
                    },
                    textX,
                    textY + textPaint.textSize / 3, // Центрирование по вертикали
                    textPaint
                )
            }
        }

        // 3. Рисуем индикатор направления звука
        val soundAngleRad = (90 - soundDirection) * PI / 180f
        val soundX = centerX + radius * 0.6f * cos(soundAngleRad).toFloat()
        val soundY = centerY - radius * 0.6f * sin(soundAngleRad).toFloat()
        canvas.drawCircle(soundX, soundY, 20f, soundIndicatorPaint)
    }
}