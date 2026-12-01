package com.modzone.menu

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.android.material.switchmaterial.SwitchMaterial

class OverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var floatingIcon: TextView? = null
    private var panelView: View? = null
    private var panelBody: LinearLayout? = null
    private var activeTab = "Jogador"

    private val red = Color.rgb(255, 30, 30)
    private val panelBackground = Color.rgb(18, 18, 18)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        showFloatingIcon()
        return START_STICKY
    }

    override fun onDestroy() {
        removeOverlay(panelView)
        removeOverlay(floatingIcon)
        panelView = null
        floatingIcon = null
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "ModZone Overlay",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Notificação necessária enquanto o painel flutuante está ativo."
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, OverlayService::class.java).setAction(ACTION_STOP)
        val stopPendingIntent = PendingIntent.getService(
            this,
            0,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("ModZone está ativo")
            .setContentText("Toque no botão flutuante para abrir o painel.")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .addAction(
                Notification.Action.Builder(
                    null,
                    "Parar",
                    stopPendingIntent,
                ).build(),
            )
            .build()
    }

    private fun showFloatingIcon() {
        if (floatingIcon != null) return
        val icon = TextView(this).apply {
            text = "M"
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(red)
                setStroke(dp(2), Color.WHITE)
            }
        }
        val params = overlayParams(dp(58), dp(58)).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(18)
            y = dp(180)
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false
        icon.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val deltaX = (event.rawX - touchX).toInt()
                    val deltaY = (event.rawY - touchY).toInt()
                    if (kotlin.math.abs(deltaX) > dp(5) || kotlin.math.abs(deltaY) > dp(5)) {
                        moved = true
                    }
                    params.x = initialX + deltaX
                    params.y = initialY + deltaY
                    updateOverlay(icon, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) togglePanel()
                    true
                }
                else -> true
            }
        }
        floatingIcon = icon
        windowManager.addView(icon, params)
    }

    private fun togglePanel() {
        val existing = panelView
        if (existing != null) {
            removeOverlay(existing)
            panelView = null
            panelBody = null
            return
        }
        showPanel()
    }

    private fun showPanel() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = GradientDrawable().apply {
                setColor(panelBackground)
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.rgb(62, 62, 62))
            }
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "MODZONE"
            textSize = 18f
            letterSpacing = 0.08f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(red)
        }
        header.addView(
            title,
            LinearLayout.LayoutParams(0, dp(42), 1f),
        )
        val close = TextView(this).apply {
            text = "×"
            textSize = 26f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setOnClickListener { togglePanel() }
        }
        header.addView(close, LinearLayout.LayoutParams(dp(42), dp(42)))
        container.addView(header)

        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(4), 0, dp(10))
        }
        listOf("Jogador", "Recursos", "IA Hacker", "Comunidade").forEach { tab ->
            val tabView = TextView(this).apply {
                text = when (tab) {
                    "IA Hacker" -> "IA\nHacker"
                    "Comunidade" -> "Comunidade"
                    else -> tab
                }
                textSize = 10f
                gravity = Gravity.CENTER
                setTextColor(if (tab == activeTab) Color.WHITE else Color.LTGRAY)
                setPadding(dp(3), dp(5), dp(3), dp(5))
                if (tab == activeTab) {
                    background = roundedDrawable(Color.rgb(82, 22, 22), 8)
                }
                setOnClickListener {
                    activeTab = tab
                    refreshTabStyles(tabs)
                    populateTab(tab)
                }
            }
            tabs.addView(tabView, LinearLayout.LayoutParams(0, dp(44), 1f))
        }
        container.addView(tabs)

        val scroll = ScrollView(this)
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(body)
        panelBody = body
        container.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(250),
            ),
        )

        val footer = Button(this).apply {
            text = "Fechar painel"
            isAllCaps = false
            setTextColor(Color.WHITE)
            backgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(48, 48, 48))
            setOnClickListener { togglePanel() }
        }
        container.addView(
            footer,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48),
            ).apply { topMargin = dp(8) },
        )
        populateTab(activeTab)
        panelView = container
        windowManager.addView(
            container,
            overlayParams(dp(320), WindowManager.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER
            },
        )
    }

    private fun refreshTabStyles(tabs: LinearLayout) {
        for (index in 0 until tabs.childCount) {
            val tabView = tabs.getChildAt(index) as? TextView ?: continue
            val label = tabView.text.toString().replace("\n", " ")
            val selected = label == activeTab
            tabView.setTextColor(if (selected) Color.WHITE else Color.LTGRAY)
            tabView.background = if (selected) {
                roundedDrawable(Color.rgb(82, 22, 22), 8)
            } else {
                null
            }
        }
    }

    private fun populateTab(tab: String) {
        val body = panelBody ?: return
        body.removeAllViews()
        val (description, switches) = when (tab) {
            "Jogador" -> "Opções visuais locais." to listOf(
                "Atalhos visuais",
                "Indicadores de treino",
                "Modo compacto",
            )
            "Recursos" -> "Preferências demonstrativas do painel." to listOf(
                "Tema vermelho",
                "Avisos do painel",
                "Layout compacto",
            )
            "IA Hacker" -> "Demonstração de interface. Não acessa jogos nem processos." to listOf(
                "Assistente demonstrativo",
                "Sugestões locais",
            )
            else -> "Área informativa da comunidade ModZone." to listOf(
                "Mostrar novidades",
                "Dicas de uso",
            )
        }
        body.addView(TextView(this).apply {
            text = description
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(dp(4), dp(4), dp(4), dp(8))
        })
        switches.forEach { label ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(3), dp(4), dp(3))
            }
            row.addView(
                TextView(this).apply {
                    text = label
                    textSize = 13f
                    setTextColor(Color.WHITE)
                },
                LinearLayout.LayoutParams(0, dp(46), 1f),
            )
            row.addView(SwitchMaterial(this).apply {
                contentDescription = label
                thumbTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
                trackTintList = android.content.res.ColorStateList.valueOf(red)
            })
            body.addView(row)
        }
    }

    private fun overlayParams(width: Int, height: Int): WindowManager.LayoutParams {
        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        return WindowManager.LayoutParams(
            width,
            height,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )
    }

    private fun updateOverlay(view: View, params: WindowManager.LayoutParams) {
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: IllegalArgumentException) {
            // The overlay may already have been removed during service shutdown.
        }
    }

    private fun removeOverlay(view: View?) {
        if (view == null) return
        try {
            windowManager.removeViewImmediate(view)
        } catch (_: IllegalArgumentException) {
            // It may already be detached.
        }
    }

    private fun roundedDrawable(color: Int, radiusDp: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val CHANNEL_ID = "modzone_overlay"
        const val NOTIFICATION_ID = 3801
        const val ACTION_STOP = "com.modzone.menu.action.STOP_OVERLAY"
    }
}
