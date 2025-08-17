package com.example.radar_sound.audio

import com.example.radar_sound.ui.FFT
import kotlin.math.*

class AudioAnalyzer(private val sampleRate: Int) {



    fun detectEnvironment(audioBuffer: ShortArray): String? {
        val fftSize = nextPowerOfTwo(audioBuffer.size)
        val paddedBuffer = if (fftSize != audioBuffer.size) audioBuffer.copyOf(fftSize) else audioBuffer
        val fftResult = FFT.calculate(paddedBuffer)
        val spectrum = fftResult.map { sqrt(it.re.pow(2) + it.im.pow(2)) }

        // Проверка на тишину (энергия ниже порога)
        val totalEnergy = spectrum.sum()
        val SILENCE_THRESHOLD = 3 * 0.003
        if (totalEnergy < SILENCE_THRESHOLD) {
            return null // или "Тишина"
        }

        // Сначала проверяем мопед (если он есть, остальное не важно)
        if (detectMopedEngine(spectrum)) {
            return "Мопед-1"
        }
        return analyzeSpectrum(spectrum)
    }


    private fun detectMopedEngine(spectrum: List<Double>): Boolean {
        val freqResolution = sampleRate.toDouble() / spectrum.size
        val engineRange = (80..250) // Диапазон основных частот двигателя (Гц)

        // Ищем пики в диапазоне RPM
        val peakIndices = engineRange.map { (it / freqResolution).toInt() }
        val peaks = peakIndices.filter { index ->
            index < spectrum.size - 1 && isPeak(spectrum, index)
        }

        // Проверяем гармоники (2x, 3x основной частоты)
        val hasHarmonics = peaks.any { peakIndex ->
            val mainFreq = peakIndex * freqResolution
            val harmonic2 = (mainFreq * 2 / freqResolution).toInt()
            val harmonic3 = (mainFreq * 3 / freqResolution).toInt()
            harmonic2 < spectrum.size && harmonic3 < spectrum.size &&
                    spectrum[harmonic2] > spectrum.average() * 1.5 &&
                    spectrum[harmonic3] > spectrum.average() * 1.2
        }

        // Условие: есть хотя бы 2 чётких пика + гармоники
        return peaks.size >= 2 && hasHarmonics
    }

    private fun isPeak(spectrum: List<Double>, index: Int): Boolean {
        val avg = spectrum.average()
        return index > 0 && index < spectrum.size - 1 &&
                spectrum[index] > spectrum[index - 1] &&
                spectrum[index] > spectrum[index + 1] &&
                spectrum[index] > avg * 2.0 // Порог амплитуды
    }


    private fun nextPowerOfTwo(size: Int): Int {
        return 1 shl (32 - Integer.numberOfLeadingZeros(size - 1))
    }


    private fun analyzeSpectrum(spectrum: List<Double>): String {
        // Преобразуем в List для использования subList
        val spectrumList = spectrum.toList()

        val lowFreqEnergy = calculateEnergy(spectrumList, 0, spectrum.size / 4)
        val midFreqEnergy = calculateEnergy(spectrumList, spectrum.size / 4, spectrum.size * 3 / 4)
        val highFreqEnergy = calculateEnergy(spectrumList, spectrum.size * 3 / 4, spectrum.size)

        return when {
            lowFreqEnergy > midFreqEnergy * 1.5 -> "Лес"
            midFreqEnergy > highFreqEnergy * 1.2 -> "Город"
            highFreqEnergy < spectrum.average() * 0.7 -> "Равнина"
            else -> "Неизвестно"
        }
    }

    private fun calculateEnergy(spectrum: List<Double>, start: Int, end: Int): Double {
        return spectrum.subList(start, end).average()
    }

    private fun List<Double>.average(): Double {
        return if (isEmpty()) 0.0 else sum() / size
    }
}