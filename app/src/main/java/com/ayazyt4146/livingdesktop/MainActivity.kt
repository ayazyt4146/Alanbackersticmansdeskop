package com.ayazyt4146.livingdesktop

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Switch
import android.widget.ScrollView
import android.content.Context

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 20)
            setBackgroundColor(Color.rgb(18, 20, 30))
        }
        root.addView(TextView(this).apply {
            text = "Living Desktop"
            textSize = 28f
            setTextColor(Color.WHITE)
        })
        root.addView(TextView(this).apply {
            text = "Canlı karakterlerin için küçük bir masaüstü dünyası"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, 6, 0, 16)
        })
        root.addView(StickWorldView(this), LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply {
            text = "AYARLAR"
            textSize = 13f
            setTextColor(Color.rgb(130, 190, 255))
            setPadding(0, 18, 0, 8)
        })
        root.addView(makeSwitch("Uygulama yeri değiştirme", false))
        root.addView(makeSwitch("Yan sayfaya gidince ekran gitsin", true))
        root.addView(TextView(this).apply {
            text = "İlk prototip: karakter dünyası ve temel ayarlar. Uygulamalarla etkileşim ve AI modları sonraki aşamalarda eklenecek."
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(0, 14, 0, 0)
        })
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun makeSwitch(label: String, checked: Boolean): Switch =
        Switch(this).apply {
            text = label
            isChecked = checked
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(0, 8, 0, 8)
        }
}

private class StickWorldView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.rgb(31, 37, 54))
        val w = width.toFloat()
        val h = height.toFloat()
        paint.color = Color.rgb(70, 83, 112)
        canvas.drawRoundRect(18f, 18f, w - 18f, h - 18f, 24f, 24f, paint)
        paint.color = Color.rgb(255, 205, 70)
        canvas.drawCircle(w * .5f, h * .34f, 24f, paint)
        paint.color = Color.WHITE
        paint.strokeWidth = 7f
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(w*.5f, h*.39f, w*.5f, h*.62f, paint)
        canvas.drawLine(w*.5f, h*.45f, w*.39f, h*.54f, paint)
        canvas.drawLine(w*.5f, h*.45f, w*.61f, h*.54f, paint)
        canvas.drawLine(w*.5f, h*.62f, w*.42f, h*.76f, paint)
        canvas.drawLine(w*.5f, h*.62f, w*.58f, h*.76f, paint)
        paint.textSize = 13f
        paint.strokeWidth = 1f
        canvas.drawText("Karakter dünyası • Sayfa 1", 34f, h - 34f, paint)
    }
}
