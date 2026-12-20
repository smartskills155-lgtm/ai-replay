package com.example.autoreply

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        val pad = (16 * resources.displayMetrics.density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        fun label(t: String) = TextView(this).apply {
            text = t
            textSize = 16f
            setPadding(0, pad, 0, pad / 2)
        }

        fun field(hintText: String, value: String, password: Boolean = false, lines: Int = 1) =
            EditText(this).apply {
                hint = hintText
                setText(value)
                minLines = lines
                gravity = Gravity.TOP or Gravity.START
                if (password) inputType =
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            }

        status = TextView(this).apply { textSize = 15f }

        val sw = Switch(this).apply {
            text = "تفعيل الرد التلقائي"
            isChecked = prefs.enabled
            setOnCheckedChangeListener { _, c -> prefs.enabled = c }
        }

        fun installed(pkg: String) = try {
            packageManager.getPackageInfo(pkg, 0); true
        } catch (e: Exception) {
            false
        }

        fun appBox(title: String, pkg: String) = CheckBox(this).apply {
            text = title + if (installed(pkg)) "" else " (غير مثبّت)"
            isChecked = pkg in prefs.apps
            setOnCheckedChangeListener { _, c ->
                val set = prefs.apps.toMutableSet()
                if (c) set.add(pkg) else set.remove(pkg)
                if (set.isEmpty()) {
                    isChecked = true
                    Toast.makeText(this@MainActivity, "لازم تختار تطبيق واحد على الأقل", Toast.LENGTH_SHORT).show()
                } else {
                    prefs.apps = set
                }
            }
        }

        val msg = field("نص الرد الثابت", prefs.message, lines = 3)
        val cd = field("دقائق", prefs.cooldownMin.toString()).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
        }

        // ---- إعدادات الذكاء الاصطناعي ----
        val aiSwitch = Switch(this).apply {
            text = "الرد بالذكاء الاصطناعي (بدل النص الثابت)"
            isChecked = prefs.aiEnabled
            setOnCheckedChangeListener { _, c -> prefs.aiEnabled = c }
        }

        val rg = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        val rbClaude = RadioButton(this).apply {
            text = "Claude (Anthropic)"; id = View.generateViewId()
        }
        val rbOpenAi = RadioButton(this).apply {
            text = "OpenAI أو خدمة متوافقة (Gemini / OpenRouter / Groq)"; id = View.generateViewId()
        }
        rg.addView(rbClaude)
        rg.addView(rbOpenAi)

        val apiKey = field("API Key", prefs.apiKey, password = true)
        val model = field("اسم الموديل", prefs.model)
        val baseUrl = field("Base URL", prefs.baseUrl)
        val prompt = field("تعليمات الذكاء الاصطناعي", prefs.systemPrompt, lines = 5)

        fun applyProvider(claude: Boolean) {
            baseUrl.visibility = if (claude) View.GONE else View.VISIBLE
            val cur = model.text.toString().trim()
            if (cur.isEmpty() || cur == Prefs.CLAUDE_MODEL || cur == Prefs.OPENAI_MODEL) {
                model.setText(if (claude) Prefs.CLAUDE_MODEL else Prefs.OPENAI_MODEL)
            }
        }
        if (prefs.provider == "claude") rbClaude.isChecked = true else rbOpenAi.isChecked = true
        baseUrl.visibility = if (prefs.provider == "claude") View.GONE else View.VISIBLE
        rg.setOnCheckedChangeListener { _, id -> applyProvider(id == rbClaude.id) }

        fun saveAll() {
            prefs.message = msg.text.toString().trim()
            prefs.cooldownMin = cd.text.toString().toIntOrNull() ?: 30
            prefs.provider = if (rbClaude.isChecked) "claude" else "openai"
            prefs.apiKey = apiKey.text.toString().trim()
            prefs.model = model.text.toString().trim()
            prefs.baseUrl = baseUrl.text.toString().trim()
            prefs.systemPrompt = prompt.text.toString().trim()
        }

        val save = Button(this).apply {
            text = "حفظ"
            setOnClickListener {
                saveAll()
                Toast.makeText(this@MainActivity, "تم الحفظ", Toast.LENGTH_SHORT).show()
            }
        }

        val test = Button(this).apply {
            text = "جرّب الـ API"
            setOnClickListener {
                saveAll()
                Toast.makeText(this@MainActivity, "بجرّب...", Toast.LENGTH_SHORT).show()
                Thread {
                    val result = try {
                        "✅ " + AiClient.reply(prefs, listOf("user" to "قول مرحبا في جملة واحدة"))
                    } catch (e: Exception) {
                        "❌ " + (e.message ?: e.toString())
                    }
                    runOnUiThread {
                        Toast.makeText(this@MainActivity, result, Toast.LENGTH_LONG).show()
                    }
                }.start()
            }
        }

        val access = Button(this).apply {
            text = "فتح إذن قراءة الإشعارات"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        }

        root.addView(status)
        root.addView(access)
        root.addView(label("الحالة"))
        root.addView(sw)
        root.addView(label("يشتغل على أنهي حساب؟"))
        root.addView(appBox("واتساب", "com.whatsapp"))
        root.addView(appBox("واتساب بيزنس", "com.whatsapp.w4b"))
        root.addView(label("نص الرد الثابت"))
        root.addView(msg)
        root.addView(label("مدة الانتظار قبل الرد على نفس الشخص (بالدقائق). مع الذكاء الاصطناعي خليها 0"))
        root.addView(cd)
        root.addView(label("──── الذكاء الاصطناعي ────"))
        root.addView(aiSwitch)
        root.addView(label("الخدمة"))
        root.addView(rg)
        root.addView(label("مفتاح الـ API"))
        root.addView(apiKey)
        root.addView(label("الموديل"))
        root.addView(model)
        root.addView(baseUrl)
        root.addView(label("تعليمات الرد"))
        root.addView(prompt)
        root.addView(save)
        root.addView(test)

        setContentView(ScrollView(this).apply { addView(root) })
    }

    override fun onResume() {
        super.onResume()
        val on = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
            ?.contains(packageName) == true
        val perm = if (on) "✅ إذن الإشعارات مفعّل" else "⚠️ لازم تفعّل إذن الإشعارات للتطبيق"
        val err = prefs.lastError
        status.text = if (err.isEmpty()) perm else "$perm\nآخر خطأ: $err"
    }
}
