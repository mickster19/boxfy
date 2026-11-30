package com.mickster19.boxfy

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#121212"))
            setPadding(48, 48, 48, 48)
        }

        val title = TextView(this).apply {
            text = "BOXFY"
            textSize = 32f
            setTextColor(Color.parseColor("#FF5F00"))
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "Media • Share • Overlay • Device Info"
            textSize = 15f
            setTextColor(Color.parseColor("#E5E5E5"))
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 0)
        }

        root.addView(title)
        root.addView(subtitle)
        setContentView(root)
    }
}
