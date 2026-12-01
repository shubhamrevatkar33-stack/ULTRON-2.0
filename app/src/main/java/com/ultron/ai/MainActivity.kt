package com.ultron.ai

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private fun makeText(
        value: String,
        size: Float,
        color: Int
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.rgb(8, 10, 16)
        window.navigationBarColor = Color.rgb(8, 10, 16)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(Color.rgb(8, 10, 16))
        }

        root.addView(
            makeText("ULTRON AI", 30f, Color.rgb(255, 183, 64)),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 55
            )
        )

        root.addView(
            makeText("ADVANCED PERSONAL AI SYSTEM", 11f, Color.LTGRAY),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 30
            )
        )

        root.addView(
            CoreView(this),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 280
            )
        )

        root.addView(
            makeText("CORE INTERFACE READY", 16f, Color.rgb(255, 190, 75)),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 42
            )
        )

        root.addView(
            makeText(
                "VOICE ENGINE: NOT CONNECTED",
                12f,
                Color.rgb(180, 180, 190)
            ),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 30
            )
        )

        root.addView(
            makeText(
                "GEMINI BRAIN: NOT CONNECTED",
                12f,
                Color.rgb(180, 180, 190)
            ),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 30
            )
        )

        val voiceButton = Button(this).apply {
            text = "VOICE ENGINE  •  COMING NEXT"
            isEnabled = false
        }

        root.addView(
            voiceButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 58
            ).apply {
                topMargin = 18
            }
        )

        val settingsButton = Button(this).apply {
            text = "GEMINI SETTINGS"
            isEnabled = true
            setOnClickListener {
                startActivity(
                    android.content.Intent(
                        this@MainActivity,
                        com.ultron.ai.gemini.GeminiSettingsActivity::class.java
                    )
                )
            }
        }

        root.addView(
            settingsButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 58
            ).apply {
                topMargin = 8
            }
        )

        root.addView(
            makeText(
                "DEVELOPER  •  SHUBHAM REVATKAR",
                11f,
                Color.GRAY
            ),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 55
            ).apply {
                topMargin = 18
            }
        )

        setContentView(root)
    }

    private class CoreView : View {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        constructor(activity: Activity) : super(activity)

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val cx = width / 2f
            val cy = height / 2f

            paint.shader = RadialGradient(
                cx, cy, 115f,
                intArrayOf(
                    Color.rgb(255, 210, 120),
                    Color.rgb(255, 135, 25),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.35f, 1f),
                Shader.TileMode.CLAMP
            )

            canvas.drawCircle(cx, cy, 115f, paint)
            paint.shader = null

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            paint.color = Color.rgb(255, 177, 55)

            canvas.drawCircle(cx, cy, 75f, paint)
            canvas.drawCircle(cx, cy, 95f, paint)
            canvas.drawCircle(cx, cy, 115f, paint)

            paint.strokeWidth = 1f
            paint.color = Color.rgb(255, 220, 150)
            canvas.drawCircle(cx, cy, 48f, paint)

            paint.style = Paint.Style.FILL
            paint.color = Color.rgb(255, 205, 115)
            canvas.drawCircle(cx, cy, 12f, paint)

            paint.color = Color.WHITE
            paint.textSize = 12f
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("ULTRON CORE", cx, cy + 145f, paint)

            paint.style = Paint.Style.FILL
        }
    }
}
