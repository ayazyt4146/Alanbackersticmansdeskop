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
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import kotlin.math.sin
import kotlin.random.Random

/**
 * Shimeji-like desktop pets. Each pet has its own small touchable window;
 * the rest of the screen is not covered and remains usable.
 */
class StickFigureOverlayService : Service() {
    private lateinit var wm: WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private val pets = mutableListOf<Pet>()
    private var screenW = 0
    private var screenH = 0
    private var frame = 0

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }
        if (!android.provider.Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (pets.isEmpty()) startPets()
        return START_NOT_STICKY
    }

    private fun startPets() {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val metrics = resources.displayMetrics
        screenW = metrics.widthPixels
        screenH = metrics.heightPixels
        val colors = intArrayOf(Color.rgb(255, 205, 75), Color.rgb(100, 210, 255), Color.rgb(255, 125, 160))
        repeat(3) { i ->
            val view = PetView(this, colors[i])
            val size = (96 * metrics.density).toInt()
            val params = WindowManager.LayoutParams(
                size, size,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 30 + i * (size + 24)
                y = screenH / 3 + i * 90
                title = "Living Desktop pet"
            }
            val pet = Pet(view, params, size, i)
            view.onPetTouch = { event -> handlePetTouch(pet, event) }
            try {
                wm.addView(view, params)
                pets.add(pet)
            } catch (_: Exception) {
                // If Android rejects an overlay, don't crash the service.
            }
        }
        handler.post(tick)
    }

    private fun handlePetTouch(pet: Pet, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pet.dragging = true
                pet.downRawX = event.rawX
                pet.downRawY = event.rawY
                pet.startX = pet.params.x
                pet.startY = pet.params.y
                pet.dragMoved = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - pet.downRawX).toInt()
                val dy = (event.rawY - pet.downRawY).toInt()
                if (kotlin.math.abs(dx) + kotlin.math.abs(dy) > 8) pet.dragMoved = true
                if (pet.dragMoved) {
                    pet.params.x = (pet.startX + dx).coerceIn(0, (screenW - pet.size).coerceAtLeast(0))
                    pet.params.y = (pet.startY + dy).coerceIn(0, (screenH - pet.size).coerceAtLeast(0))
                    safeUpdate(pet)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                pet.dragging = false
                if (!pet.dragMoved) {
                    pet.mode = when (pet.mode) {
                        Mode.SLEEP -> Mode.SIT
                        Mode.SIT -> Mode.WALK
                        else -> Mode.JUMP
                    }
                    pet.modeUntil = System.currentTimeMillis() + 1200
                    pet.view.invalidate()
                }
                return true
            }
        }
        return true
    }

    private val tick = object : Runnable {
        override fun run() {
            if (pets.isEmpty()) return
            frame++
            val now = System.currentTimeMillis()
            pets.forEach { pet ->
                if (!pet.dragging) {
                    if (now > pet.modeUntil) chooseNextMode(pet, now)
                    val step = (3 + pet.index).toInt()
                    when (pet.mode) {
                        Mode.WALK -> {
                            pet.params.x += pet.direction * step
                            if (pet.params.x <= 0 || pet.params.x >= screenW - pet.size) {
                                pet.direction *= -1
                                pet.mode = Mode.CLIMB
                                pet.modeUntil = now + 1800
                            }
                        }
                        Mode.CLIMB -> {
                            pet.params.y -= 2
                            if (pet.params.y <= 8) {
                                pet.params.y = 8
                                pet.mode = Mode.HANG
                                pet.modeUntil = now + 1600
                            }
                        }
                        Mode.HANG -> {
                            pet.params.y += if (frame % 2 == 0) 1 else 0
                        }
                        Mode.JUMP -> {
                            pet.params.y = (pet.params.y - 5).coerceAtLeast(12)
                        }
                        Mode.SIT, Mode.SLEEP -> Unit
                    }
                    pet.params.x = pet.params.x.coerceIn(0, (screenW - pet.size).coerceAtLeast(0))
                    pet.params.y = pet.params.y.coerceIn(0, (screenH - pet.size).coerceAtLeast(0))
                    safeUpdate(pet)
                    pet.view.mode = pet.mode
                    pet.view.frame = frame
                    pet.view.invalidate()
                }
            }
            handler.postDelayed(this, 45)
        }
    }

    private fun chooseNextMode(pet: Pet, now: Long) {
        pet.mode = when (Random.nextInt(6)) {
            0 -> Mode.WALK
            1 -> Mode.CLIMB
            2 -> Mode.HANG
            3 -> Mode.SIT
            4 -> Mode.SLEEP
            else -> Mode.JUMP
        }
        pet.direction = if (Random.nextBoolean()) 1 else -1
        pet.modeUntil = now + Random.nextLong(1800, 4200)
    }

    private fun safeUpdate(pet: Pet) {
        try { wm.updateViewLayout(pet.view, pet.params) } catch (_: Exception) { }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        pets.forEach { pet ->
            try { wm.removeView(pet.view) } catch (_: Exception) { }
        }
        pets.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Living Desktop", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, StickFigureOverlayService::class.java).apply { action = ACTION_STOP }
        val pending = PendingIntent.getService(this, 1, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(this, CHANNEL_ID) else @Suppress("DEPRECATION") Notification.Builder(this)
        return builder.setContentTitle("Living Desktop aktif")
            .setContentText("Karakterlere dokunup sürükleyebilirsin.")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "Durdur", pending)
            .build()
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) stopForeground(STOP_FOREGROUND_REMOVE)
        else @Suppress("DEPRECATION") stopForeground(true)
    }

    private data class Pet(
        val view: PetView,
        val params: WindowManager.LayoutParams,
        val size: Int,
        val index: Int,
        var mode: Mode = Mode.WALK,
        var direction: Int = 1,
        var modeUntil: Long = 0,
        var dragging: Boolean = false,
        var dragMoved: Boolean = false,
        var downRawX: Float = 0f,
        var downRawY: Float = 0f,
        var startX: Int = 0,
        var startY: Int = 0
    )

    private enum class Mode { WALK, CLIMB, HANG, SIT, SLEEP, JUMP }

    private class PetView(context: android.content.Context, private val color: Int) : View(context) {
        var onPetTouch: ((MotionEvent) -> Boolean)? = null
        var mode: Mode = Mode.WALK
        var frame: Int = 0
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            style = Paint.Style.STROKE
        }

        override fun onTouchEvent(event: MotionEvent): Boolean = onPetTouch?.invoke(event) ?: false

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val bob = sin(frame / 5.0).toFloat() * if (mode == Mode.WALK) 3f else 0f
            val head = 24f + bob
            p.color = color
            p.style = Paint.Style.STROKE
            canvas.drawCircle(cx, head, 10f, p)
            when (mode) {
                Mode.SLEEP -> {
                    canvas.drawLine(cx, head + 12, cx, head + 42, p)
                    canvas.drawLine(cx, head + 28, cx - 18, head + 40, p)
                    canvas.drawLine(cx, head + 28, cx + 18, head + 40, p)
                    canvas.drawLine(cx, head + 42, cx - 16, head + 49, p)
                    canvas.drawLine(cx, head + 42, cx + 16, head + 49, p)
                    p.style = Paint.Style.FILL; p.color = Color.WHITE; p.textSize = 13f
                    canvas.drawText("Zzz", cx + 13, head - 7, p)
                }
                Mode.SIT -> {
                    canvas.drawLine(cx, head + 12, cx, head + 37, p)
                    canvas.drawLine(cx, head + 22, cx - 17, head + 34, p)
                    canvas.drawLine(cx, head + 22, cx + 17, head + 34, p)
                    canvas.drawLine(cx, head + 37, cx - 18, head + 43, p)
                    canvas.drawLine(cx - 18, head + 43, cx + 7, head + 43, p)
                    canvas.drawLine(cx, head + 37, cx + 18, head + 43, p)
                }
                Mode.HANG, Mode.CLIMB -> {
                    canvas.drawLine(cx, head + 12, cx, head + 42, p)
                    canvas.drawLine(cx, head + 19, cx - 20, head + 2, p)
                    canvas.drawLine(cx, head + 19, cx + 20, head + 2, p)
                    canvas.drawLine(cx, head + 42, cx - 14, head + 52, p)
                    canvas.drawLine(cx, head + 42, cx + 14, head + 52, p)
                }
                else -> {
                    val swing = sin(frame / 3.0).toFloat() * 12f
                    canvas.drawLine(cx, head + 12, cx, head + 43, p)
                    canvas.drawLine(cx, head + 20, cx - 17, head + 31 + swing, p)
                    canvas.drawLine(cx, head + 20, cx + 17, head + 31 - swing, p)
                    canvas.drawLine(cx, head + 43, cx - 14 - swing, head + 59, p)
                    canvas.drawLine(cx, head + 43, cx + 14 + swing, head + 59, p)
                }
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = "living_desktop_shimeji"
        private const val NOTIFICATION_ID = 4146
        private const val ACTION_STOP = "com.ayazyt4146.livingdesktop.STOP_OVERLAY"
    }
}
