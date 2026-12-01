package com.ultron.ai.gemini

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.ultron.ai.security.SecureKeyStore

class GeminiSettingsActivity : Activity() {

    private lateinit var keyStore: SecureKeyStore
    private lateinit var keyInput: EditText
    private lateinit var modelInput: EditText
    private lateinit var statusText: TextView

    private var geminiClient: GeminiClient? = null

    private val backgroundColor = Color.rgb(8, 10, 16)
    private val accentColor = Color.rgb(255, 183, 64)
    private val textColor = Color.rgb(225, 225, 230)

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun makeLabel(value: String, size: Float): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(textColor)
            gravity = Gravity.CENTER_VERTICAL
        }
    }

    private fun makeButton(
        value: String,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = value
            setOnClickListener { action() }
        }
    }

    private fun showStatus(
        message: String,
        success: Boolean = false
    ) {
        statusText.text = message
        statusText.setTextColor(
            if (success) Color.rgb(100, 220, 140)
            else Color.rgb(255, 175, 100)
        )
    }

    private fun saveSettings(): Boolean {
        val model = modelInput.text.toString().trim()

        if (!model.matches(Regex("[A-Za-z0-9._-]+"))) {
            showStatus("Model name invalid hai.")
            return false
        }

        val enteredKey = keyInput.text.toString().trim()

        if (enteredKey.isNotEmpty()) {
            if (!keyStore.saveApiKey(enteredKey)) {
                showStatus("API key securely save nahi ho payi.")
                return false
            }
        }

        val saved = getSharedPreferences(
            "ultron_gemini_settings",
            MODE_PRIVATE
        ).edit()
            .putString("selected_model", model)
            .commit()

        if (!saved) {
            showStatus("Model setting save nahi ho payi.")
            return false
        }

        keyInput.text.clear()
        showStatus("Gemini settings securely saved.", true)
        return true
    }

    private fun testConnection() {
        if (!saveSettings()) return

        if (!keyStore.hasApiKey()) {
            showStatus("Pehle Gemini API key enter karein.")
            return
        }

        val model = modelInput.text.toString().trim()

        showStatus("Gemini connection test ho raha hai...")

        val client = GeminiClient(keyStore)
        geminiClient = client

        client.generateResponse(
            prompt = "Reply with only: ULTRON CONNECTION OK",
            model = model
        ) { result ->

            if (isFinishing || isDestroyed) return@generateResponse

            when (result) {
                is GeminiResult.Success -> {
                    showStatus(
                        "Connection successful: ${result.text.take(120)}",
                        true
                    )
                }

                is GeminiResult.Failure -> {
                    showStatus("Test failed: ${result.message}")
                }
            }

            if (geminiClient === client) {
                geminiClient = null
            }

            client.close()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        keyStore = SecureKeyStore(applicationContext)

        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(24))
            setBackgroundColor(backgroundColor)
        }

        root.addView(
            makeLabel("GEMINI SETTINGS", 25f).apply {
                setTextColor(accentColor)
                gravity = Gravity.CENTER
            },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(58)
            )
        )

        root.addView(
            makeLabel("Configure your ULTRON AI Brain", 14f),
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(42)
            )
        )

        root.addView(
            makeLabel("GEMINI API KEY", 13f),
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(38)
            )
        )

        keyInput = EditText(this).apply {
            hint = "Paste your Gemini API key"
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            textSize = 14f
            inputType =
                InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_PASSWORD
            setSingleLine(true)
        }

        root.addView(
            keyInput,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(58)
            )
        )

        root.addView(
            makeLabel(
                "API key encrypted storage mein save hogi. " +
                    "Saved key dobara screen par display nahi hogi.",
                11f
            ),
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(48)
            )
        )

        root.addView(
            makeLabel("GEMINI MODEL", 13f),
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(38)
            )
        )

        val savedModel = getSharedPreferences(
            "ultron_gemini_settings",
            MODE_PRIVATE
        ).getString(
            "selected_model",
            GeminiClient.DEFAULT_MODEL
        ) ?: GeminiClient.DEFAULT_MODEL

        modelInput = EditText(this).apply {
            setText(savedModel)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            textSize = 14f
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT
        }

        root.addView(
            modelInput,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(58)
            )
        )

        root.addView(
            makeButton("SAVE SETTINGS") {
                saveSettings()
            },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(58)
            ).apply {
                topMargin = dp(16)
            }
        )

        root.addView(
            makeButton("TEST GEMINI CONNECTION") {
                testConnection()
            },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(58)
            ).apply {
                topMargin = dp(8)
            }
        )

        root.addView(
            makeButton("CLEAR SAVED API KEY") {
                val cleared = keyStore.clearApiKey()

                if (cleared) {
                    keyInput.text.clear()
                    showStatus("Saved API key cleared.", true)
                } else {
                    showStatus("API key clear nahi ho payi.")
                }
            },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(58)
            ).apply {
                topMargin = dp(8)
            }
        )

        statusText = makeLabel(
            "STATUS: Waiting for configuration",
            13f
        )

        root.addView(
            statusText,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(75)
            ).apply {
                topMargin = dp(12)
            }
        )

        root.addView(
            makeButton("BACK TO ULTRON") {
                finish()
            },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(54)
            )
        )

        val scrollView = ScrollView(this).apply {
            setBackgroundColor(backgroundColor)
            addView(root)
        }

        setContentView(scrollView)
    }

    override fun onDestroy() {
        geminiClient?.close()
        geminiClient = null
        super.onDestroy()
    }
}
