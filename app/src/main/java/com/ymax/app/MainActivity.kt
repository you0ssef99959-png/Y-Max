package com.ymax.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val bg = Color.rgb(8, 8, 10)
    private val panel = Color.rgb(19, 19, 23)
    private val white = Color.WHITE
    private val muted = Color.rgb(160, 160, 170)
    private val accent = Color.rgb(225, 225, 230)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0
        showLogin()
    }

    private fun rounded(color: Int, stroke: Int = Color.TRANSPARENT): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(14).toFloat()
            if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun showLogin() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(26), dp(28), dp(26), dp(28))
            setBackgroundColor(bg)
        }

        val brand = TextView(this).apply {
            text = "Y MAX"
            textSize = 34f
            letterSpacing = 0.16f
            setTextColor(white)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        root.addView(brand, matchWrap())

        val subtitle = TextView(this).apply {
            text = "WELCOME BACK"
            textSize = 12f
            letterSpacing = 0.22f
            setTextColor(muted)
            gravity = Gravity.CENTER
        }
        val subParams = matchWrap().apply { topMargin = dp(10); bottomMargin = dp(34) }
        root.addView(subtitle, subParams)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(22))
            background = rounded(panel, Color.rgb(48, 48, 54))
        }
        root.addView(card, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        val heading = TextView(this).apply {
            text = "Sign in"
            textSize = 23f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
        }
        card.addView(heading)
        val hint = TextView(this).apply {
            text = "Enter your account details to continue."
            textSize = 13f
            setTextColor(muted)
        }
        card.addView(hint, matchWrap().apply { topMargin = dp(7); bottomMargin = dp(24) })

        val username = field("Username")
        card.addView(label("USERNAME"))
        card.addView(username, fieldParams())
        val password = field("Password").apply {
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        card.addView(label("PASSWORD"), matchWrap().apply { topMargin = dp(18) })
        card.addView(password, fieldParams())

        val login = Button(this).apply {
            text = "LOGIN"
            textSize = 14f
            letterSpacing = 0.12f
            setTextColor(Color.BLACK)
            setBackground(rounded(accent))
            isAllCaps = false
            setOnClickListener {
                Toast.makeText(
                    this@MainActivity,
                    "Login will be connected to your private server in the next stage.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
        card.addView(login, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
        ).apply { topMargin = dp(24) })

        val footer = TextView(this).apply {
            text = "Y Max  •  Secure access"
            textSize = 11f
            setTextColor(Color.rgb(105, 105, 115))
            gravity = Gravity.CENTER
        }
        root.addView(footer, matchWrap().apply { topMargin = dp(26) })
        setContentView(root)
    }

    private fun label(text: String) = TextView(this).apply {
        this.text = text
        textSize = 11f
        letterSpacing = 0.12f
        setTextColor(muted)
        typeface = Typeface.DEFAULT_BOLD
    }

    private fun field(hintText: String) = EditText(this).apply {
        hint = hintText
        textSize = 15f
        setTextColor(white)
        setHintTextColor(Color.rgb(105, 105, 115))
        setSingleLine(true)
        setPadding(dp(14), 0, dp(14), 0)
        background = rounded(Color.rgb(11, 11, 14), Color.rgb(55, 55, 62))
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun fieldParams() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
    ).apply { topMargin = dp(9) }
}
