import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var audioRecorder: AudioRecorder
    private lateinit var soundAnalyzer: SoundAnalyzer
    private lateinit var compassManager: CompassManager
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.status_text)
        val startButton: Button = findViewById(R.id.start_button)

        // Проверка разрешений
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
        }

        // Инициализация
        audioRecorder = AudioRecorder(44100, 1024)
        soundAnalyzer = SoundAnalyzer()
        compassManager = CompassManager(getSystemService(SENSOR_SERVICE) as SensorManager) { azimuth ->
            runOnUiThread { statusText.text = "Азимут: ${azimuth.toInt()}°" }
        }

        startButton.setOnClickListener {
            startDetection()
        }
    }

    private fun startDetection() {
        compassManager.start()
        Thread {
            while (true) {
                val audioData = audioRecorder.startRecording()
                audioData?.let {
                    val fftResult = soundAnalyzer.analyze(it)
                    // Здесь можно добавить ML-классификацию
                }
                Thread.sleep(1000) // Пауза между замерами
            }
        }.start()
    }
}