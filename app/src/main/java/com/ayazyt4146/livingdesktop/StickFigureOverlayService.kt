package com.ayazyt4146.livingdesktop

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import kotlin.math.sin

class StickFigureOverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var overlayView: StickFigureView? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            // Remove the overlay immediately; the notification action stays usable.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
            stopSelf()
            return START_NOT_STICKY
        }

        if (!android.provider.Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (overlayView == null) {
            windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                // Never receive taps: Android must dispatch all touches underneath.
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                title = "Living Desktop characters"
            }

            overlayView = StickFigureView(this)
            try {
                windowManager.addView(overlayView, params)
            } catch (_: Exception) {
                overlayView = null
                stopSelf()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        overlayView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
                // The system may already have removed the overlay.
            }
        }
        overlayView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Living Desktop karakterleri",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Ekranda dolaşan karakterlerin çalıştığını bildirir."
            }
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, StickFigureOverlayService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setContentTitle("Living Desktop aktif")
            .setContentText("Çöp adamlar ekranında dolaşıyor.")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "Durdur", stopPendingIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "living_desktop_overlay"
        private const val NOTIFICATION_ID = 4146
        private const val ACTION_STOP = "com.ayazyt4146.livingdesktop.STOP_OVERLAY"
    }
}

private class StickFigureView(context: android.content.Context) : View(context) {
    private data class Walker(
        var x: Float,
        val yRatio: Float,
        val speed: Float,
        val color: Int,
        val phase: Float
    )

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        style = Paint.Style.STROKE
        strokeWidth = 5.5f
    }

    private val walkers = mutableListOf(
        Walker(80f, 0.34f, 2.0f, Color.rgb(255, 205, 75), 0f),
        Walker(260f, 0.58f, 1.45f, Color.rgb(100, 210, 255), 1.8f),
        Walker(150f, 0.78f, 1.8f, Color.rgb(255, 125, 160), 3.2f)
    )

    private var tick = 0f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
        if (width <= 0 || height <= 0) return

        tick += 0.12f
        val minX = 35f
        val maxX = (width - 35).coerceAtLeast(36).toFloat()

        walkers.forEachIndexed { index, walker ->
            walker.x += walker.speed
            if (walker.x > maxX) walker.x = minX
            val y = height * walker.yRatio
            drawWalker(canvas, walker, y, tick + walker.phase, index)
        }
        postInvalidateDelayed(16)
    }

    private fun drawWalker(canvas: Canvas, walker: Walker, floorY: Float, time: Float, index: Int) {
        val x = walker.x
        val step = sin(time.toDouble()).toFloat() * 10f
        val bob = sin((time * 2).toDouble()).toFloat() * 2.5f
        val headY = floorY - 48f + bob
        val bodyTop = headY + 15f
        val bodyBottom = floorY - 17f

        paint.color = walker.color
        paint.strokeWidth = 5.5f
        canvas.drawCircle(x, headY, 11f, paint)
        canvas.drawLine(x, bodyTop, x, bodyBottom, paint)
        canvas.drawLine(x, bodyTop + 9f, x - 15f, bodyTop + 23f + step * 0.35f, paint)
        canvas.drawLine(x, bodyTop + 9f, x + 15f, bodyTop + 23f - step * 0.35f, paint)
        canvas.drawLine(x, bodyBottom, x - 12f + step, floorY, paint)
        canvas.drawLine(x, bodyBottom, x + 12f - step, floorY, paint)

        paint.style = Paint.Style.FILL
        paint.textSize = 12f
        paint.color = Color.WHITE
        val message = when (index) {
            0 -> "Selam!"
            1 -> "Nereye?"
            else -> "Hehe"
        }
        if ((tick.toInt() + index * 3) % 90 < 35) {
            canvas.drawText(message, x - 17f, headY - 20f, paint)
        }
        paint.style = Paint.Style.STROKE
    }
}
