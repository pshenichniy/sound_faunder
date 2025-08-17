package com.example.radar_sound

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.radar_sound.audio.AudioAnalyzer
import com.example.radar_sound.databinding.ActivityMainBinding
import com.example.radar_sound.sensors.CompassManager

class MainActivity : AppCompatActivity() {
    private val REQUEST_RECORD_AUDIO = 1337
    private lateinit var audioAnalyzer: AudioAnalyzer
    private lateinit var compassManager: CompassManager
    private lateinit var binding: ActivityMainBinding
    private var isAnalyzing = false
    private var audioRecord: AudioRecord? = null
    private var selectedEnvironmentType = "Автоопределение"

    private val analysisThread = HandlerThread("AudioAnalysis").apply { start() }
    private val analysisHandler = Handler(analysisThread.looper)
    private val analysisRunnable = object : Runnable {
        override fun run() {
            if (isAnalyzing) {
                analyzeSound()
                analysisHandler.postDelayed(this, 500)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupEnvironmentSpinner()
        audioAnalyzer = AudioAnalyzer(sampleRate = 44100)
        compassManager = CompassManager(this).apply { startListening() }
        setupButtonControls()
        checkPermissions()
    }

    private fun setupEnvironmentSpinner() {
        val adapter = ArrayAdapter.createFromResource(
            this,
            R.array.environment_types,
            android.R.layout.simple_spinner_item
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        binding.environmentSpinner.adapter = adapter
        binding.environmentSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedEnvironmentType = parent?.getItemAtPosition(position).toString()
                binding.selectedEnvironmentText.text = selectedEnvironmentType
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                selectedEnvironmentType = "Автоопределение"
                binding.selectedEnvironmentText.text = selectedEnvironmentType
            }
        }
    }


    private fun setupButtonControls() {
        binding.btnStart.setOnClickListener {
            if (!isAnalyzing) {
                startAnalysis()
            }
        }

        binding.btnStop.apply {
            visibility = View.VISIBLE
            setOnClickListener {
                stopAnalysis()
            }
        }
    }

    private fun checkPermissions() {
        if (!hasAudioPermission()) {
            requestMicrophonePermission()
        }
    }

    private fun hasAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestMicrophonePermission() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.RECORD_AUDIO),
            REQUEST_RECORD_AUDIO
        )
    }

    private fun startAnalysis() {
        if (!hasAudioPermission()) {
            requestMicrophonePermission()
            return
        }

        isAnalyzing = true
        binding.btnStart.isEnabled = false
        binding.btnStop.isEnabled = true
        binding.progressBar.visibility = View.VISIBLE
        binding.directionText.text = "Анализ начат..."
        analysisHandler.post(analysisRunnable)
    }

    private fun stopAnalysis() {
        isAnalyzing = false
        binding.btnStart.isEnabled = true
        binding.btnStop.isEnabled = false
        binding.progressBar.visibility = View.GONE

        // Обновляем статус:
        binding.directionText.text = "Направление: --°"
        binding.distanceText.text = "Дистанция: -- м"
        binding.environmentText.text = "Среда: --"

        analysisHandler.removeCallbacks(analysisRunnable)
        audioRecord?.stop()

    }

    private fun analyzeSound() {
        try {
            val audioData = recordAudio()
            if (audioData.isNotEmpty()) {
                val environment = if (selectedEnvironmentType == "Автоопределение") {
                    audioAnalyzer.detectEnvironment(audioData)
                } else {
                    selectedEnvironmentType
                }

                val direction = compassManager.getSoundDirection(0f)
                val distance = calculateDistance(audioData)

                runOnUiThread {
                    // Обновляем параметры в отдельных TextView
                    binding.directionText.text = "Направление: ${"%.1f".format(direction)}°"
                    binding.distanceText.text = "Дистанция: ${"%.1f".format(distance)} м"
                    binding.environmentText.text = "Среда: $environment"

                    // Обновляем компас и график
                    binding.compassView.updateDirections(0f, direction)
                    binding.distanceGraph.addDistance(distance)
                }
            }
        } catch (e: Exception) {
            Log.e("SoundAnalysis", "Ошибка анализа", e)
        }
    }

    @SuppressLint("MissingPermission")
    private fun recordAudio(): ShortArray {
        val bufferSize = AudioRecord.getMinBufferSize(
            44100,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            44100,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize
        )

        return try {
            val buffer = ShortArray(bufferSize)
            audioRecord?.startRecording()
            val bytesRead = audioRecord?.read(buffer, 0, bufferSize) ?: 0
            if (bytesRead > 0) buffer else ShortArray(0)
        } finally {
            audioRecord?.stop()
        }
    }

    private fun calculateDistance(audioData: ShortArray): Float {
        return audioData.maxOrNull()?.toFloat()?.rem(100) ?: 0f
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            REQUEST_RECORD_AUDIO -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    startAnalysis()
                } else {
                    // Обновляем текст в соответствующем поле
                    binding.environmentText.text = "Требуется разрешение на запись аудио"
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAnalysis()
        analysisThread.quitSafely()
        compassManager.stopListening()
    }
}