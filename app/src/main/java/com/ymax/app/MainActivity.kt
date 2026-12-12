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
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {
    private val bg = Color.rgb(8, 8, 10)
    private val panel = Color.rgb(19, 19, 23)
    private val white = Color.WHITE
    private val muted = Color.rgb(160, 160, 170)
    private val accent = Color.rgb(225, 225, 230)
    private var sessionToken: String? = null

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
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ymax_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        root.addView(logo, LinearLayout.LayoutParams(dp(180), dp(180)))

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
                val user = username.text.toString().trim()
                val pass = password.text.toString()

                if (user.isBlank() || pass.isBlank()) {
                    Toast.makeText(this@MainActivity, "Enter your login details", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                isEnabled = false
                text = "PLEASE WAIT"

                val body = JSONObject()
                    .put("username", user)
                    .put("password", pass)

                apiRequest("/api/ymax/login", "POST", body) { code, result ->
                    isEnabled = true
                    text = "LOGIN"

                    if (code == 200 && result?.optBoolean("success") == true) {
                        sessionToken = result.optString("token")
                        password.text.clear()
                        showAccount()
                    } else {
                        Toast.makeText(
                            this@MainActivity,
                            result?.optString("message") ?: "Connection failed",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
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


    private fun apiRequest(
        path: String,
        method: String,
        body: JSONObject? = null,
        callback: (Int, JSONObject?) -> Unit
    ) {
        Thread {
            var code = 0
            var result: JSONObject? = null
            var connection: HttpURLConnection? = null

            try {
                connection = (URL("http://127.0.0.1:3000" + path)
                    .openConnection() as HttpURLConnection)

                connection.requestMethod = method
                connection.connectTimeout = 7000
                connection.readTimeout = 7000
                connection.setRequestProperty("Content-Type", "application/json")

                if (sessionToken != null) {
                    connection.setRequestProperty(
                        "Authorization",
                        "Bearer $sessionToken"
                    )
                }

                if (body != null) {
                    connection.doOutput = true
                    connection.outputStream.use {
                        it.write(body.toString().toByteArray(Charsets.UTF_8))
                    }
                }

                code = connection.responseCode
                val stream = if (code in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }

                val response = stream?.bufferedReader()?.use { it.readText() }
                if (!response.isNullOrBlank()) {
                    result = JSONObject(response)
                }
            } catch (_: Exception) {
                code = 0
            } finally {
                connection?.disconnect()
            }

            runOnUiThread {
                if (!isFinishing) callback(code, result)
            }
        }.start()
    }

    private fun showAccount() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(26), dp(28), dp(26), dp(28))
            setBackgroundColor(bg)
        }

        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ymax_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        root.addView(logo, LinearLayout.LayoutParams(dp(180), dp(180)))

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(22))
            background = rounded(panel, Color.rgb(48, 48, 54))
        }
        root.addView(card, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        val heading = TextView(this).apply {
            text = "Y Max Account"
            textSize = 23f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
        }
        card.addView(heading)

        val change = Button(this).apply {
            text = "CHANGE PASSWORD"
            setTextColor(Color.BLACK)
            setBackground(rounded(accent))
            isAllCaps = false
            setOnClickListener { showChangePassword() }
        }
        card.addView(change, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
        ).apply { topMargin = dp(12) })

        val devices = Button(this).apply {
            text = "MANAGE DEVICES"
            setTextColor(Color.BLACK)
            setBackground(rounded(accent))
            isAllCaps = false
            setOnClickListener { showDevices() }
        }
        card.addView(devices, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
        ).apply { topMargin = dp(12) })

        setContentView(root)
    }

private fun showDevices() {
    val root = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(24), dp(20), dp(24))
        setBackgroundColor(bg)
    }

    val heading = TextView(this).apply {
        text = "Manage Devices"
        textSize = 24f
        setTextColor(white)
        typeface = Typeface.DEFAULT_BOLD
    }
    root.addView(heading)

    val codeInput = field("Enter device code")
    root.addView(label("DEVICE CODE"))
    root.addView(codeInput, fieldParams())

    val list = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }
    root.addView(list, matchWrap())

    fun loadDevices() {
        list.removeAllViews()
        apiRequest("/api/devices", "GET") { status, result ->
            list.removeAllViews()
            val devices = result?.optJSONArray("devices")
            if (status != 200 || devices == null) {
                list.addView(TextView(this).apply {
                    text = "Could not load devices"
                    setTextColor(white)
                })
                return@apiRequest
            }

            for (i in 0 until devices.length()) {
                val item = devices.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val deviceCode = item.optString("code")
                val active = item.optBoolean("active", true)

                val toggle = Button(this).apply {
                    text = deviceCode + if (active) " - DEACTIVATE" else " - ACTIVATE"
                    setOnClickListener {
                        val body = JSONObject().put("active", active.not())
                        apiRequest("/api/devices/$id", "PATCH", body) { _, _ ->
                            loadDevices()
                        }
                    }
                }
                list.addView(toggle, matchWrap())
            }
        }
    }


    val add = Button(this).apply {
        text = "ADD DEVICE"
        setOnClickListener {
            val code = codeInput.text.toString().trim()
            if (code.isBlank()) {
                Toast.makeText(this@MainActivity, "Enter a device code", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            isEnabled = false
            apiRequest("/api/devices", "POST", JSONObject().put("code", code)) { status, result ->
                isEnabled = true
                if (status == 200 && result?.optBoolean("success") == true) {
                    codeInput.text.clear()
                    loadDevices()
                } else {
                    Toast.makeText(this@MainActivity, result?.optString("message") ?: "Add failed", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    root.addView(add, matchWrap())

    val back = Button(this).apply {
        text = "BACK"
        setOnClickListener { showAccount() }
    }
    root.addView(back, matchWrap())

    setContentView(root)
    loadDevices()
}

    private fun showChangePassword() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(26), dp(28), dp(26), dp(28))
            setBackgroundColor(bg)
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(22))
            background = rounded(panel, Color.rgb(48, 48, 54))
        }
        root.addView(card, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        val heading = TextView(this).apply {
            text = "Change Password"
            textSize = 23f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
        }
        card.addView(heading)

        fun passwordInput(hintText: String): EditText {
            return field(hintText).apply {
                inputType = android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
        }

        val current = passwordInput("Current password")
        val next = passwordInput("New password")
        val confirm = passwordInput("Confirm new password")

        card.addView(label("CURRENT PASSWORD"))
        card.addView(current, fieldParams())

        card.addView(label("NEW PASSWORD"), matchWrap().apply {
            topMargin = dp(16)
        })
        card.addView(next, fieldParams())

        card.addView(label("CONFIRM NEW PASSWORD"), matchWrap().apply {
            topMargin = dp(16)
        })
        card.addView(confirm, fieldParams())

        val save = Button(this).apply {
            text = "SAVE PASSWORD"
            setTextColor(Color.BLACK)
            setBackground(rounded(accent))
            isAllCaps = false
        }
        card.addView(save, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
        ).apply { topMargin = dp(24) })

        save.setOnClickListener {
            val oldPass = current.text.toString()
            val newPass = next.text.toString()
            val confirmPass = confirm.text.toString()

            if (oldPass.isBlank() || newPass.isBlank() || confirmPass.isBlank()) {
                Toast.makeText(this, "Fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (newPass.length < 12) {
                Toast.makeText(this, "New password must be at least 12 characters", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            if (newPass != confirmPass) {
                Toast.makeText(this, "New passwords do not match", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            save.isEnabled = false
            save.text = "PLEASE WAIT"

            val body = JSONObject()
                .put("currentPassword", oldPass)
                .put("newPassword", newPass)

            apiRequest("/api/ymax/change-password", "POST", body) { code, result ->
                save.isEnabled = true
                save.text = "SAVE PASSWORD"

                if (code == 200 && result?.optBoolean("success") == true) {
                    sessionToken = result.optString("token")
                    Toast.makeText(this, "Password changed successfully", Toast.LENGTH_LONG).show()
                    showAccount()
                } else {
                    Toast.makeText(
                        this,
                        result?.optString("message") ?: "Could not change password",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        val back = Button(this).apply {
            text = "BACK"
            setTextColor(white)
            setBackground(rounded(Color.rgb(35, 35, 41)))
            isAllCaps = false
            setOnClickListener { showAccount() }
        }
        card.addView(back, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(48)
        ).apply { topMargin = dp(12) })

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
