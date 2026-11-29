package id.sch.sman1manonjaya.exambro

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import android.view.WindowManager
import android.webkit.*
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var tvBattery: TextView
    private lateinit var progressBar: ProgressBar

    private val defaultUrl = "https://e-learning.sman1manonjaya.sch.id/"
    private val allowedHost = "e-learning.sman1manonjaya.sch.id"
    private val exitPin = "SMAN1MNJ" // Ubah PIN pengawas di sini

    private var isAuthorizedExit = false
    private var isScanningQr = false
    private var violationCount = 0
    private var alarmRingtone: Ringtone? = null

    private val qrLauncher = registerForActivityResult(ScanContract()) { result ->
        isScanningQr = false
        if (result.contents != null) {
            val scannedUrl = result.contents.trim()
            val uri = Uri.parse(scannedUrl)
            if (uri.host == allowedHost) {
                webView.loadUrl(scannedUrl)
                Toast.makeText(this, "Membuka tautan ujian...", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(
                    this,
                    "QR ditolak! Bukan tautan e-learning SMAN 1 Manonjaya.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL

            if (level >= 0 && scale > 0) {
                val pct = (level * 100) / scale
                val chargeIcon = if (isCharging) " ⚡" else ""
                tvBattery.text = "Baterai: $pct%$chargeIcon"
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContentView(R.layout.activity_main)
        hideSystemUI()

        webView = findViewById(R.id.webView)
        tvBattery = findViewById(R.id.tvBattery)
        progressBar = findViewById(R.id.progressBar)

        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))

        findViewById<Button>(R.id.btnScanQr).setOnClickListener {
            isScanningQr = true
            val options = ScanOptions().apply {
                setPrompt("Arahkan kamera ke QR Code Ujian Moodle")
                setBeepEnabled(true)
                setOrientationLocked(true)
            }
            qrLauncher.launch(options)
        }

        findViewById<Button>(R.id.btnReload).setOnClickListener {
            webView.reload()
        }

        findViewById<Button>(R.id.btnExit).setOnClickListener {
            showExitDialog()
        }

        setupWebView()
        webView.loadUrl(defaultUrl)

        try {
            startLockTask()
        } catch (_: Exception) {}

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    Toast.makeText(
                        this@MainActivity,
                        "Gunakan tombol Keluar dengan PIN pengawas.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        })
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = false
            userAgentString = "$userAgentString ExamBroSMAN1Manonjaya/2.0"
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val host = request?.url?.host ?: ""
                return if (host == allowedHost) {
                    false
                } else {
                    Toast.makeText(
                        this@MainActivity,
                        "Akses domain eksternal diblokir!",
                        Toast.LENGTH_SHORT
                    ).show()
                    true
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressBar.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!isAuthorizedExit && !isScanningQr) {
            triggerCheatAlarm()
        }
    }

    private fun triggerCheatAlarm() {
        violationCount++

        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, maxVol, 0)

        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        alarmRingtone = RingtoneManager.getRingtone(applicationContext, alarmUri)
        alarmRingtone?.play()

        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(1500, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(1500)
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemUI()
        if (alarmRingtone?.isPlaying == true) {
            AlertDialog.Builder(this)
                .setTitle("PERINGATAN PELANGGARAN (#$violationCount)")
                .setMessage("Anda terdeteksi meninggalkan halaman ujian! Silakan lapor ke pengawas untuk mematikan alarm.")
                .setCancelable(false)
                .setPositiveButton("Matikan Alarm (PIN)") { _, _ ->
                    showStopAlarmDialog()
                }
                .show()
        }
    }

    private fun showStopAlarmDialog() {
        val input = EditText(this).apply { hint = "Masukkan PIN Pengawas" }
        AlertDialog.Builder(this)
            .setTitle("Verifikasi Pengawas")
            .setView(input)
            .setCancelable(false)
            .setPositiveButton("OK") { _, _ ->
                if (input.text.toString().trim() == exitPin) {
                    alarmRingtone?.stop()
                } else {
                    Toast.makeText(this, "PIN salah! Alarm tetap berbunyi.", Toast.LENGTH_SHORT).show()
                    showStopAlarmDialog()
                }
            }
            .show()
    }

    private fun showExitDialog() {
        val input = EditText(this).apply { hint = "Masukkan PIN Pengawas" }
        AlertDialog.Builder(this)
            .setTitle("Keluar Ujian")
            .setMessage("Masukkan PIN untuk menutup Exam Browser:")
            .setView(input)
            .setPositiveButton("Keluar") { _, _ ->
                if (input.text.toString().trim() == exitPin) {
                    isAuthorizedExit = true
                    alarmRingtone?.stop()
                    try {
                        stopLockTask()
                    } catch (_: Exception) {}
                    finishAffinity()
                } else {
                    Toast.makeText(this, "PIN salah!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun hideSystemUI() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).let { controller ->
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(batteryReceiver)
        alarmRingtone?.stop()
    }
}
