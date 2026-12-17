package com.gamebooster.pro

import android.app.ActivityManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat

class FloatingBoosterService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var floatingView: View
    private lateinit var params: WindowManager.LayoutParams
    private var maxHzActive = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        floatingView = LayoutInflater.from(this).inflate(R.layout.layout_floating_panel, null)

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 20
            y = 150
        }

        windowManager.addView(floatingView, params)
        setupControls()
    }

    private fun setupControls() {
        val btnBubble = floatingView.findViewById<Button>(R.id.btn_bubble)
        val panelMenu = floatingView.findViewById<LinearLayout>(R.id.panel_menu)
        val tvDeviceInfo = floatingView.findViewById<TextView>(R.id.tv_device_info)
        val tvStatus = floatingView.findViewById<TextView>(R.id.tv_status)
        val btnToggleHz = floatingView.findViewById<Button>(R.id.btn_toggle_hz)
        val btnCleanRam = floatingView.findViewById<Button>(R.id.btn_clean_ram)
        val btnCalcSensi = floatingView.findViewById<Button>(R.id.btn_calc_sensi)
        val tvSensiResult = floatingView.findViewById<TextView>(R.id.tv_sensi_result)
        val btnClose = floatingView.findViewById<Button>(R.id.btn_close_panel)

        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)
        val widthPx = minOf(metrics.widthPixels, metrics.heightPixels)
        val heightPx = maxOf(metrics.widthPixels, metrics.heightPixels)
        val dpi = metrics.densityDpi
        tvDeviceInfo.text = "${Build.MODEL} | ${widthPx}x${heightPx}px (${dpi} DPI)"

        btnBubble.setOnClickListener {
            panelMenu.visibility = if (panelMenu.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            updateRamInfo(tvStatus)
        }

        btnToggleHz.setOnClickListener {
            maxHzActive = !maxHzActive
            applyMaxRefreshRate(maxHzActive, btnToggleHz)
        }

        btnCleanRam.setOnClickListener {
            cleanMemory(tvStatus)
        }

        btnCalcSensi.setOnClickListener {
            generatePixelSensitivity(widthPx, heightPx, dpi, tvSensiResult)
        }

        btnClose.setOnClickListener {
            stopSelf()
        }

        btnBubble.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        return false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = initialX + (event.rawX - initialTouchX).toInt()
                        params.y = initialY + (event.rawY - initialTouchY).toInt()
                        windowManager.updateViewLayout(floatingView, params)
                        return true
                    }
                }
                return false
            }
        })
    }

    private fun generatePixelSensitivity(widthPx: Int, heightPx: Int, dpi: Int, tvResult: TextView) {
        val model = Build.MODEL.lowercase()
        val isRealmeC65 = model.contains("rmx3910") || model.contains("c65")

        val profileTitle: String
        val geral: Int
        val redDot: Int
        val mira2x: Int
        val mira4x: Int
        val botaoAtirar: Int

        when {
            isRealmeC65 || (widthPx <= 720 && heightPx >= 1600) -> {
                profileTitle = "Perfil HD+ (Realme C65 / 720p)"
                geral = 89
                redDot = 84
                mira2x = 91
                mira4x = 87
                botaoAtirar = 46
            }
            widthPx <= 720 -> {
                profileTitle = "Perfil HD+ Padrão (${widthPx}x${heightPx})"
                geral = 91
                redDot = 86
                mira2x = 93
                mira4x = 88
                botaoAtirar = 48
            }
            widthPx in 721..1080 -> {
                profileTitle = "Perfil FHD+ (${widthPx}x${heightPx})"
                geral = 96
                redDot = 92
                mira2x = 95
                mira4x = 91
                botaoAtirar = 50
            }
            else -> {
                profileTitle = "Perfil QHD+ (${widthPx}x${heightPx})"
                geral = 99
                redDot = 95
                mira2x = 98
                mira4x = 94
                botaoAtirar = 52
            }
        }

        val ajusteDpi = if (dpi > 440) -4 else if (dpi < 300) +2 else 0

        tvResult.text = """
            $profileTitle (Anti-Pinadeira)
            • Geral: ${(geral + ajusteDpi).coerceIn(50, 100)}
            • Ponto Vermelho: ${(redDot + ajusteDpi).coerceIn(50, 100)}
            • Mira 2x: ${(mira2x + ajusteDpi).coerceIn(50, 100)}
            • Mira 4x: ${(mira4x + ajusteDpi).coerceIn(50, 100)}
            • Botão Atirar: ${botaoAtirar}%
        """.trimIndent()
    }

    private fun applyMaxRefreshRate(enable: Boolean, button: Button) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            }

            val modes = display?.supportedModes
            val maxMode = modes?.maxByOrNull { it.refreshRate }

            if (enable && maxMode != null) {
                params.preferredDisplayModeId = maxMode.modeId
                windowManager.updateViewLayout(floatingView, params)
                button.text = "Tela: ${maxMode.refreshRate.toInt()}Hz (Ativo)"
                Toast.makeText(this, "Taxa de ${maxMode.refreshRate.toInt()}Hz ativada!", Toast.LENGTH_SHORT).show()
            } else {
                params.preferredDisplayModeId = 0
                windowManager.updateViewLayout(floatingView, params)
                button.text = "Ativar Hz Máximo"
            }
        }
    }

    private fun cleanMemory(tvStatus: TextView) {
        val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val beforeMem = getAvailableRamMB(activityManager)

        val runningApps = activityManager.runningAppProcesses
        runningApps?.forEach { processInfo ->
            if (processInfo.processName != packageName && !processInfo.processName.contains("freefire")) {
                @Suppress("DEPRECATION")
                activityManager.killBackgroundProcesses(processInfo.processName)
            }
        }
        System.gc()

        val afterMem = getAvailableRamMB(activityManager)
        val freed = (afterMem - beforeMem).coerceAtLeast(0)
        tvStatus.text = "RAM Livre: ${afterMem}MB (+${freed}MB liberados)"
        Toast.makeText(this, "RAM otimizada!", Toast.LENGTH_SHORT).show()
    }

    private fun updateRamInfo(tvStatus: TextView) {
        val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val freeRam = getAvailableRamMB(activityManager)
        tvStatus.text = "RAM Livre: ${freeRam}MB"
    }

    private fun getAvailableRamMB(activityManager: ActivityManager): Long {
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        return memoryInfo.availMem / (1024 * 1024)
    }

    private fun startForegroundNotification() {
        val channelId = "game_booster_overlay"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Painel Game Booster",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Game Booster Pro Ativo")
            .setContentText("Toque no botão flutuante durante o jogo")

            .setSmallIcon(android.R.drawable.ic_media_play)
            .build()

        startForeground(1, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::floatingView.isInitialized) {
            windowManager.removeView(floatingView)
        }
    }
}
