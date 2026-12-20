package com.example.autoreply

import android.content.Context

class Prefs(ctx: Context) {
    companion object {
        const val CLAUDE_MODEL = "claude-haiku-5-5"
        const val OPENAI_MODEL = "gpt-4o-mini"
        const val DEFAULT_PROMPT =
            "إنت بترد على رسائل واتساب بالنيابة عن صاحب الرقم. " +
            "ردّ باختصار (جملة أو اتنين) وبنفس لغة ولهجة المرسل. " +
            "لو مش متأكد من حاجة قول إن صاحب الرقم هيرجع له قريب. " +
            "لو حد سأل إنت مين، قول إنك مساعد آلي بيرد بالنيابة عنه."
    }

    private val p = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private fun s(k: String, d: String) = p.getString(k, d) ?: d
    private fun put(k: String, v: String) = p.edit().putString(k, v).apply()

    var apps: Set<String>
        get() = p.getStringSet("apps", setOf("com.whatsapp", "com.whatsapp.w4b")) ?: emptySet()
        set(v) = p.edit().putStringSet("apps", v).apply()

    var enabled: Boolean
        get() = p.getBoolean("enabled", false)
        set(v) = p.edit().putBoolean("enabled", v).apply()

    var message: String
        get() = s("message", "أنا مش متاح دلوقتي، هرد عليك أول ما أقدر.")
        set(v) = put("message", v)

    var cooldownMin: Int
        get() = p.getInt("cooldown", 30)
        set(v) = p.edit().putInt("cooldown", v).apply()

    var aiEnabled: Boolean
        get() = p.getBoolean("ai", false)
        set(v) = p.edit().putBoolean("ai", v).apply()

    var provider: String
        get() = s("provider", "claude")
        set(v) = put("provider", v)

    var apiKey: String
        get() = s("apiKey", "")
        set(v) = put("apiKey", v)

    var model: String
        get() = s("model", CLAUDE_MODEL)
        set(v) = put("model", v)

    var baseUrl: String
        get() = s("baseUrl", "https://api.openai.com/v1")
        set(v) = put("baseUrl", v)

    var systemPrompt: String
        get() = s("prompt", DEFAULT_PROMPT)
        set(v) = put("prompt", v)

    var lastError: String
        get() = s("lastError", "")
        set(v) = put("lastError", v)
}
