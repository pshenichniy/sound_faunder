package com.example.radar_sound.ui

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

class DistanceGraph @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = Color.GREEN
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = Color.GRAY
    }

    private val path = Path()
    private val distances = mutableListOf<Float>()

    fun addDistance(distance: Float) {
        distances.add(distance)
        if (distances.size > 50) { // Ограничиваем историю
            distances.removeAt(0)
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val width = width.toFloat()
        val height = height.toFloat()
        val padding = 20f

        // Draw grid
        for (i in 1..4) {
            val y = height - padding - i * (height - 2 * padding) / 5
            canvas.drawLine(padding, y, width - padding, y, gridPaint)
        }

        // Draw graph
        if (distances.isNotEmpty()) {
            path.reset()
            val maxDistance = distances.maxOrNull() ?: 1f
            val xStep = (width - 2 * padding) / (distances.size - 1)

            distances.forEachIndexed { index, distance ->
                val x = padding + index * xStep
                val y = height - padding - (distance / maxDistance) * (height - 2 * padding)
                if (index == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }
            }

            canvas.drawPath(path, paint)
        }
    }
}