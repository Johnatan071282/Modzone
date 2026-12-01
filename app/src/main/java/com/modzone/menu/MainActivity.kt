package com.modzone.menu

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import rikka.shizuku.Shizuku
import java.io.File

class MainActivity : AppCompatActivity() {
    private val backgroundColor = Color.rgb(10, 10, 10)
    private val redColor = Color.rgb(255, 30, 30)
    private val mutedTextColor = Color.rgb(170, 170, 170)

    private lateinit var overlayStatus: TextView
    private lateinit var shizukuStatus: TextView
    private lateinit var rootStatus: TextView
    private lateinit var nativeStatus: TextView

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == SHIZUKU_REQUEST_CODE) {
                updateAccessStatus(requestShizukuPermission = false)
                val message = if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    "Permissão do Shizuku concedida."
                } else {
                    "Permissão do Shizuku não concedida."
                }
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor
        window.decorView.systemUiVisibility = 0

        Shizuku.addRequestPermissionResultListener(permissionResultListener)
        setContentView(buildScreen())
        updateAccessStatus(requestShizukuPermission = false)
        initializeNativeDemo()
    }

    override fun onResume() {
        super.onResume()
        if (::overlayStatus.isInitialized) {
            updateAccessStatus(requestShizukuPermission = false)
        }
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        super.onDestroy()
    }

    private fun buildScreen(): android.view.View {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(32), dp(24), dp(24))
            setBackgroundColor(backgroundColor)
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(
                page,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ),
            )
        }

        page.addView(
            TextView(this).apply {
                text = "MODZONE"
                textSize = 32f
                letterSpacing = 0.12f
                setTextColor(redColor)
                typeface = Typeface.DEFAULT_BOLD
            },
        )
        page.addView(
            TextView(this).apply {
                text = "PAINEL FLUTUANTE"
                textSize = 12f
                letterSpacing = 0.18f
                setTextColor(mutedTextColor)
            },
            marginParams(top = 4, bottom = 28),
        )

        overlayStatus = addStatus(page, "Sobreposição: verificando…")
        shizukuStatus = addStatus(page, "Shizuku: verificando…")
        rootStatus = addStatus(page, "Root: verificando…")
        nativeStatus = addStatus(page, "Motor nativo: verificando…")

        page.addView(
            actionButton("Conceder permissão de sobreposição") {
                requestOverlayPermission()
            },
            marginParams(top = 24),
        )
        page.addView(
            actionButton("Verificar Shizuku / Root", secondary = true) {
                updateAccessStatus(requestShizukuPermission = true)
            },
            marginParams(top = 12),
        )
        page.addView(
            actionButton("Iniciar ModZone Overlay") {
                startOverlay()
            },
            marginParams(top = 12),
        )

        page.addView(
            TextView(this).apply {
                text = "O painel é uma demonstração visual. Os controles não alteram outros apps ou jogos."
                textSize = 12f
                setTextColor(mutedTextColor)
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(20), dp(12), dp(4))
            },
            marginParams(top = 10),
        )
        return scroll
    }

    private fun addStatus(parent: LinearLayout, initialText: String): TextView {
        val status = TextView(this).apply {
            text = initialText
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = roundedBackground(Color.rgb(24, 24, 24), 12)
        }
        parent.addView(status, marginParams(top = 8))
        return status
    }

    private fun actionButton(
        label: String,
        secondary: Boolean = false,
        onClick: () -> Unit,
    ): MaterialButton {
        return MaterialButton(this).apply {
            text = label
            isAllCaps = false
            textSize = 14f
            setTextColor(Color.WHITE)
            backgroundTintList = android.content.res.ColorStateList.valueOf(
                if (secondary) Color.rgb(45, 45, 45) else redColor,
            )
            cornerRadius = dp(12)
            minHeight = dp(54)
            setOnClickListener { onClick() }
        }
    }

    private fun requestOverlayPermission() {
        if (Settings.canDrawOverlays(this)) {
            updateAccessStatus(requestShizukuPermission = false)
            return
        }
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName"),
        )
        startActivity(intent)
    }

    private fun updateAccessStatus(requestShizukuPermission: Boolean) {
        val canDraw = Settings.canDrawOverlays(this)
        overlayStatus.text = if (canDraw) {
            "Sobreposição: permitida"
        } else {
            "Sobreposição: permissão necessária"
        }
        overlayStatus.setTextColor(if (canDraw) Color.rgb(120, 220, 140) else Color.WHITE)

        val shizukuAvailable = try {
            Shizuku.pingBinder()
        } catch (_: Exception) {
            false
        }
        shizukuStatus.text = when {
            !shizukuAvailable -> "Shizuku: serviço não iniciado"
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED ->
                "Shizuku: conectado e autorizado"
            requestShizukuPermission -> {
                try {
                    Shizuku.requestPermission(SHIZUKU_REQUEST_CODE)
                    "Shizuku: solicitação de permissão enviada"
                } catch (_: Exception) {
                    "Shizuku: não foi possível solicitar permissão"
                }
            }
            else -> "Shizuku: conectado, autorização necessária"
        }
        shizukuStatus.setTextColor(
            if (shizukuAvailable && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                Color.rgb(120, 220, 140)
            } else {
                Color.WHITE
            },
        )

        rootStatus.text = if (hasSuBinary()) {
            "Root: binário su encontrado"
        } else {
            "Root: binário su não encontrado"
        }
    }

    private fun hasSuBinary(): Boolean {
        val knownPaths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/system/sbin/su",
            "/vendor/bin/su",
            "/su/bin/su",
        )
        return knownPaths.any { path -> File(path).canExecute() }
    }

    private fun initializeNativeDemo() {
        try {
            System.loadLibrary("modzone_native")
            nativeStatus.text = if (nativeInit()) {
                "Motor nativo: demonstração carregada"
            } else {
                "Motor nativo: funções de memória desativadas"
            }
        } catch (_: UnsatisfiedLinkError) {
            nativeStatus.text = "Motor nativo: biblioteca indisponível"
        }
    }

    private fun startOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Conceda primeiro a permissão de sobreposição.", Toast.LENGTH_LONG)
                .show()
            requestOverlayPermission()
            return
        }
        try {
            ContextCompat.startForegroundService(
                this,
                Intent(this, OverlayService::class.java),
            )
        } catch (exception: Exception) {
            Toast.makeText(
                this,
                "Não foi possível iniciar o painel: ${exception.localizedMessage ?: "erro desconhecido"}",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    private fun roundedBackground(color: Int, radiusDp: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
        }
    }

    private fun marginParams(
        top: Int = 0,
        bottom: Int = 0,
    ): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = dp(top)
            bottomMargin = dp(bottom)
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private external fun nativeInit(): Boolean

    @Suppress("unused")
    private external fun nativeReadInt(processId: Int, address: Long): Int

    @Suppress("unused")
    private external fun nativeWriteInt(processId: Int, address: Long, value: Int): Boolean

    private companion object {
        const val SHIZUKU_REQUEST_CODE = 4102
    }
}
