package com.ayazyt4146.livingdesktop

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    override fun onResume() {
        super.onResume()
        if (::statusText.isInitialized) updateStatus()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 32, 24, 24)
            setBackgroundColor(Color.rgb(18, 20, 30))
        }

        root.addView(TextView(this).apply {
            text = "Living Desktop"
            textSize = 30f
            setTextColor(Color.WHITE)
        })
        root.addView(TextView(this).apply {
            text = "Çöp adamların telefon ekranında dolaşsın!"
            textSize = 15f
            setTextColor(Color.LTGRAY)
            setPadding(0, 8, 0, 22)
        })

        statusText = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.rgb(255, 210, 90))
            setPadding(0, 12, 0, 18)
        }
        root.addView(statusText)

        root.addView(makeButton("Çöp adamları ekranda başlat") {
            if (Settings.canDrawOverlays(this)) {
                startOverlay()
            } else {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                @Suppress("DEPRECATION")
                startActivityForResult(intent, REQUEST_OVERLAY)
            }
        })

        root.addView(makeButton("Çöp adamları durdur") {
            stopService(Intent(this, StickFigureOverlayService::class.java))
            updateStatus()
        })

        root.addView(TextView(this).apply {
            text = "İlk kullanımda Android'in 'Diğer uygulamaların üzerinde göster' iznini aç. Sonra uygulamadan geri dönüp başlat düğmesine bas. Karakterler diğer uygulamaların üstünde görünür; durdurmak için bu ekrana dön."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(0, 22, 0, 0)
        })

        setContentView(ScrollView(this).apply { addView(root) })
        updateStatus()
    }

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 15f
            setOnClickListener { action() }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.bottomMargin = 10
            layoutParams = params
        }

    private fun startOverlay() {
        val intent = Intent(this, StickFigureOverlayService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent)
        else startService(intent)
        updateStatus()
    }

    private fun updateStatus() {
        val allowed = Settings.canDrawOverlays(this)
        statusText.text = if (allowed) {
            "İzin hazır. Çöp adamları başlatabilirsin."
        } else {
            "Durum: Ekranın üstünde görünme izni henüz verilmedi."
        }
    }

    @Deprecated("Deprecated by Android, retained for compatibility with older devices")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_OVERLAY && Settings.canDrawOverlays(this)) {
            startOverlay()
        } else {
            updateStatus()
        }
    }

    companion object {
        private const val REQUEST_OVERLAY = 4102
    }
}