package com.ymax.app

import android.app.Activity
import android.os.Bundle
import android.os.Build
import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {

    private var pendingBubbleStart = false
    private val bg = Color.rgb(8, 8, 10)
    private val panel = Color.rgb(19, 19, 23)
    private val white = Color.WHITE
    private val muted = Color.rgb(160, 160, 170)
    private val accent = Color.rgb(225, 225, 230)
    private var sessionToken: String? = null
    private var sessionRole: String = ""
    private var currentUsername: String = ""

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

    private fun activateFloatingBubble() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            !Settings.canDrawOverlays(this)
        ) {
            pendingBubbleStart = true
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            return
        }
        startBubbleService()
    }

    private fun startBubbleService() {
        val intent = Intent(this, FloatingBubbleService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun stopBubbleService() {
        val intent = Intent(this, FloatingBubbleService::class.java)
        stopService(intent)
        Toast.makeText(this, "تم إخفاء فقاعة Y Max", Toast.LENGTH_SHORT).show()
    }

    override fun onResume() {
        super.onResume()
        if (pendingBubbleStart) {
            pendingBubbleStart = false
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
                Settings.canDrawOverlays(this)
            ) {
                startBubbleService()
            } else {
                Toast.makeText(
                    this,
                    "فعّل صلاحية الظهور فوق التطبيقات لتشغيل الفقاعة",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }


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
                    Toast.makeText(
                        this@MainActivity,
                        "Enter your login details",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                isEnabled = false
                text = "PLEASE WAIT"

                val body = JSONObject()
                    .put("username", user)
                    .put("password", pass)

                apiRequest("/api/ymax/login", "POST", body) { code, result ->
                    if (code == 200 && result?.optBoolean("success") == true) {
                        sessionToken = result.optString("token")
                        sessionRole = "admin"
                        currentUsername = result.optString("username", user)
                        isEnabled = true
                        text = "LOGIN"
                        password.text.clear()
                        showAccount()
                    } else if (code == 401) {
                        apiRequest("/api/ymax/user-login", "POST", body) { userCode, userResult ->
                            isEnabled = true
                            text = "LOGIN"

                            if (userCode == 200 && userResult?.optBoolean("success") == true) {
                                sessionToken = userResult.optString("token")
                                sessionRole = "user"
                                currentUsername = userResult.optString("username", user)
                                password.text.clear()
                                showUserHome()
                            } else {
                                Toast.makeText(
                                    this@MainActivity,
                                    userResult?.optString("message") ?: "بيانات الدخول غير صحيحة",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    } else {
                        isEnabled = true
                        text = "LOGIN"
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
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(bg)
        }

        val username = TextView(this).apply {
            text = currentUsername
            textSize = 16f
            setTextColor(white)
            gravity = Gravity.END
        }
        root.addView(username, matchWrap())

        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        root.addView(center, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ymax_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        center.addView(logo, LinearLayout.LayoutParams(dp(150), dp(150)))

        val activate = Button(this).apply {
            text = "انقر للتفعيل"
            textSize = 18f
            setTextColor(Color.BLACK)
            setBackground(rounded(accent))
            isAllCaps = false
        }
        activate.setOnClickListener { activateFloatingBubble() }
        center.addView(activate, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(58)
        ))

        val hideBubble = Button(this).apply {
            text = "إخفاء الفقاعة"
            textSize = 16f
            setTextColor(Color.WHITE)
            setBackground(rounded(Color.rgb(65, 65, 72)))
            isAllCaps = false
        }
        hideBubble.setOnClickListener { stopBubbleService() }
        val hideParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
        )
        hideParams.topMargin = dp(10)
        center.addView(hideBubble, hideParams)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            background = rounded(panel, Color.rgb(48, 48, 54))
        }
        root.addView(card, matchWrap())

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

        if (sessionRole == "admin") {
            val manageUsers = Button(this).apply {
                text = "MANAGE USERS"
                setTextColor(Color.BLACK)
                setBackground(rounded(accent))
                isAllCaps = false
                setOnClickListener { showUsers() }
            }
            card.addView(manageUsers, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
            ).apply { topMargin = dp(12) })
        }

        setContentView(root)
    }

    private fun showUsers() {
        if (sessionRole != "admin") {
            showUserHome()
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            setBackgroundColor(bg)
        }

        val heading = TextView(this).apply {
            text = "MANAGE USERS"
            textSize = 23f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
        }
        root.addView(heading, matchWrap())

        val formCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = rounded(panel, Color.rgb(48, 48, 54))
        }
        root.addView(formCard, matchWrap())

        formCard.addView(label("USERNAME"))
        val usernameInput = field("Username")
        formCard.addView(usernameInput, fieldParams())

        formCard.addView(label("PASSWORD"))
        val passwordInput = field("Password").apply {
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        formCard.addView(passwordInput, fieldParams())

        formCard.addView(label("DURATION IN DAYS"))
        val durationInput = field("Example: 7").apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        formCard.addView(durationInput, fieldParams())

        val createButton = Button(this).apply {
            text = "CREATE USER"
            setTextColor(Color.BLACK)
            setBackground(rounded(accent))
            isAllCaps = false
        }
        formCard.addView(createButton, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(50)
        ).apply { topMargin = dp(12) })

        val usersHeading = TextView(this).apply {
            text = "USER ACCOUNTS"
            textSize = 17f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
        }
        root.addView(usersHeading, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(18) })

        val usersList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val scroll = ScrollView(this).apply {
            addView(usersList)
        }
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        fun loadUsers() {
            usersList.removeAllViews()
            apiRequest("/api/admin/users", "GET", null) { code, result ->
                if (code != 200 || result?.optBoolean("success") != true) {
                    Toast.makeText(
                        this,
                        result?.optString("message") ?: "Could not load users",
                        Toast.LENGTH_LONG
                    ).show()
                    return@apiRequest
                }

                val users = result.optJSONArray("users")
                if (users == null || users.length() == 0) {
                    usersList.addView(TextView(this).apply {
                        text = "No user accounts yet"
                        setTextColor(muted)
                        textSize = 14f
                    }, matchWrap())
                    return@apiRequest
                }

                for (i in 0 until users.length()) {
                    val user = users.optJSONObject(i) ?: continue
                    val id = user.optString("id")
                    val name = user.optString("username")
                    val active = user.optBoolean("active")
                    val days = user.optInt("durationDays")
                    val expiry = user.optString("expiresAt", "")

                    val item = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(14), dp(14), dp(14), dp(14))
                        background = rounded(panel, Color.rgb(48, 48, 54))
                    }
                    usersList.addView(item, LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = dp(10) })

                    item.addView(TextView(this).apply {
                        text = name
                        textSize = 17f
                        setTextColor(white)
                        typeface = Typeface.DEFAULT_BOLD
                    })

                    item.addView(TextView(this).apply {
                        val status = if (active) "Active" else "Disabled"
                        val expiryText = if (expiry.isBlank() || expiry == "null") {
                            "Not started yet"
                        } else {
                            expiry.replace("T", " ").take(16)
                        }
                        text = "Status: $status\nDuration: $days days\nExpires: $expiryText"
                        textSize = 13f
                        setTextColor(muted)
                    }, LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = dp(6) })

                    val toggle = Button(this).apply {
                        text = if (active) "DISABLE USER" else "ACTIVATE USER"
                        setTextColor(Color.BLACK)
                        setBackground(rounded(accent))
                        isAllCaps = false
                        setOnClickListener {
                            isEnabled = false
                            val update = JSONObject().put("active", !active)
                            apiRequest("/api/admin/users/$id", "PATCH", update) { updateCode, updateResult ->
                                isEnabled = true
                                if (updateCode == 200 &&
                                    updateResult?.optBoolean("success") == true
                                ) {
                                    loadUsers()
                                } else {
                                    Toast.makeText(
                                        this@MainActivity,
                                        updateResult?.optString("message") ?: "Update failed",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    }
                    item.addView(toggle, LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(46)
                    ).apply { topMargin = dp(10) })

                    val editDuration = Button(this).apply {
                        text = "EDIT DURATION"
                        setTextColor(Color.BLACK)
                        setBackground(rounded(accent))
                        isAllCaps = false
                        setOnClickListener {
                            val input = EditText(this@MainActivity).apply {
                                hint = "Duration in days"
                                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                                setText(days.toString())
                            }
                            android.app.AlertDialog.Builder(this@MainActivity)
                                .setTitle("Edit duration for $name")
                                .setView(input)
                                .setNegativeButton("CANCEL", null)
                                .setPositiveButton("SAVE") { _, _ ->
                                    val newDays = input.text.toString().toIntOrNull()
                                    if (newDays == null || newDays !in 1..3650) {
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Enter a duration from 1 to 3650 days",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } else {
                                        val body = JSONObject().put("durationDays", newDays)
                                        apiRequest("/api/admin/users/$id", "PATCH", body) { c, r ->
                                            if (c == 200 && r?.optBoolean("success") == true) {
                                                loadUsers()
                                                Toast.makeText(
                                                    this@MainActivity,
                                                    "Duration updated",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            } else {
                                                Toast.makeText(
                                                    this@MainActivity,
                                                    r?.optString("message") ?: "Update failed",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    }
                                }
                                .show()
                        }
                    }
                    item.addView(editDuration, LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(46)
                    ).apply { topMargin = dp(8) })

                    val changeUserPassword = Button(this).apply {
                        text = "CHANGE USER PASSWORD"
                        setTextColor(Color.BLACK)
                        setBackground(rounded(accent))
                        isAllCaps = false
                        setOnClickListener {
                            val input = EditText(this@MainActivity).apply {
                                hint = "New password"
                                inputType = android.text.InputType.TYPE_CLASS_TEXT or
                                    android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                            }
                            android.app.AlertDialog.Builder(this@MainActivity)
                                .setTitle("Change password for $name")
                                .setView(input)
                                .setNegativeButton("CANCEL", null)
                                .setPositiveButton("SAVE") { _, _ ->
                                    val newPassword = input.text.toString()
                                    if (newPassword.length !in 12..128) {
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Password must be 12 to 128 characters",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } else {
                                        val body = JSONObject().put("password", newPassword)
                                        apiRequest("/api/admin/users/$id/password", "POST", body) { c, r ->
                                            if (c == 200 && r?.optBoolean("success") == true) {
                                                Toast.makeText(
                                                    this@MainActivity,
                                                    "Password updated",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            } else {
                                                Toast.makeText(
                                                    this@MainActivity,
                                                    r?.optString("message") ?: "Update failed",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    }
                                }
                                .show()
                        }
                    }
                    item.addView(changeUserPassword, LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(46)
                    ).apply { topMargin = dp(8) })

                    val deleteUser = Button(this).apply {
                        text = "DELETE USER"
                        setTextColor(Color.WHITE)
                        setBackground(rounded(Color.rgb(170, 45, 45)))
                        isAllCaps = false
                        setOnClickListener {
                            android.app.AlertDialog.Builder(this@MainActivity)
                                .setTitle("Delete $name?")
                                .setMessage("This account will be permanently deleted.")
                                .setNegativeButton("CANCEL", null)
                                .setPositiveButton("DELETE") { _, _ ->
                                    apiRequest("/api/admin/users/$id", "DELETE", JSONObject()) { c, r ->
                                        if (c == 200 && r?.optBoolean("success") == true) {
                                            loadUsers()
                                            Toast.makeText(
                                                this@MainActivity,
                                                "User deleted",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            Toast.makeText(
                                                this@MainActivity,
                                                r?.optString("message") ?: "Delete failed",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                }
                                .show()
                        }
                    }
                    item.addView(deleteUser, LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(46)
                    ).apply { topMargin = dp(8) })
                }
            }
        }

        createButton.setOnClickListener {
            val name = usernameInput.text.toString().trim()
            val password = passwordInput.text.toString()
            val days = durationInput.text.toString().toIntOrNull()

            if (name.isBlank() || password.isBlank() || days == null) {
                Toast.makeText(this, "Complete all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            createButton.isEnabled = false
            val body = JSONObject()
                .put("username", name)
                .put("password", password)
                .put("durationDays", days)

            apiRequest("/api/admin/users", "POST", body) { code, result ->
                createButton.isEnabled = true
                if (code == 200 && result?.optBoolean("success") == true) {
                    usernameInput.text.clear()
                    passwordInput.text.clear()
                    durationInput.text.clear()
                    Toast.makeText(this, "User created successfully", Toast.LENGTH_SHORT).show()
                    loadUsers()
                } else {
                    Toast.makeText(
                        this,
                        result?.optString("message") ?: "Could not create user",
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
        root.addView(back, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(48)
        ).apply { topMargin = dp(12) })

        setContentView(root)
        loadUsers()
    }

    private fun showUserHome() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(bg)
        }
        val username = TextView(this).apply {
            text = currentUsername
            textSize = 16f
            setTextColor(white)
            gravity = Gravity.END
        }
        root.addView(username, matchWrap())
        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        root.addView(center, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        val activate = Button(this).apply {
            text = "انقر للتفعيل"
            textSize = 18f
            setTextColor(Color.BLACK)
            setBackground(rounded(accent))
            isAllCaps = false
        }
        activate.setOnClickListener { activateFloatingBubble() }
        center.addView(activate, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(58)
        ))

        val hideBubble = Button(this).apply {
            text = "إخفاء الفقاعة"
            textSize = 16f
            setTextColor(Color.WHITE)
            setBackground(rounded(Color.rgb(65, 65, 72)))
            isAllCaps = false
        }
        hideBubble.setOnClickListener { stopBubbleService() }
        val hideParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
        )
        hideParams.topMargin = dp(10)
        center.addView(hideBubble, hideParams)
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
