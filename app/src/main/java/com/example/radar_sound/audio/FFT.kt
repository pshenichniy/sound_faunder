package com.example.radar_sound.ui

import kotlin.math.*

object FFT {
    fun calculate(input: ShortArray): Array<Complex> {
        // Преобразуем в комплексные числа
        val complexArray = Array(input.size) { i ->
            Complex(input[i].toDouble(), 0.0)
        }
        return fft(complexArray)
    }

    private fun fft(x: Array<Complex>): Array<Complex> {
        val n = x.size
        require(n and (n - 1) == 0) { "Размер массива должен быть степенью 2" }

        if (n == 1) return arrayOf(x[0])

        val even = Array(n / 2) { Complex(0.0, 0.0) }
        val odd = Array(n / 2) { Complex(0.0, 0.0) }

        for (i in 0 until n / 2) {
            even[i] = x[2 * i]
            odd[i] = x[2 * i + 1]
        }

        val evenFft = fft(even)
        val oddFft = fft(odd)

        val result = Array(n) { Complex(0.0, 0.0) }
        for (k in 0 until n / 2) {
            val t = polar(1.0, -2 * PI * k / n) * oddFft[k]
            result[k] = evenFft[k] + t
            result[k + n / 2] = evenFft[k] - t
        }

        return result
    }

    data class Complex(val re: Double, val im: Double) {
        operator fun plus(other: Complex) = Complex(re + other.re, im + other.im)
        operator fun minus(other: Complex) = Complex(re - other.re, im - other.im)
        operator fun times(other: Complex) = Complex(
            re * other.re - im * other.im,
            re * other.im + im * other.re
        )
    }

    private fun polar(mag: Double, phase: Double) = Complex(mag * cos(phase), mag * sin(phase))
}