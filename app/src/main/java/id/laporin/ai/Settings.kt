package id.laporin.ai

import android.content.Context

/** Pengaturan yang hanya tersimpan di HP (tidak pernah ikut repo atau sinkron). */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("laporin_settings", Context.MODE_PRIVATE)

    var apiKey: String
        get() = prefs.getString("enrai_key", "") ?: ""
        set(v) = prefs.edit().putString("enrai_key", v.trim()).apply()

    var model: String
        get() = prefs.getString("enrai_model", DEFAULT_MODEL) ?: DEFAULT_MODEL
        set(v) = prefs.edit().putString("enrai_model", v.trim().ifEmpty { DEFAULT_MODEL }).apply()

    var reminderReport: Boolean
        get() = prefs.getBoolean("reminder_report", true)
        set(v) = prefs.edit().putBoolean("reminder_report", v).apply()

    var reminderDue: Boolean
        get() = prefs.getBoolean("reminder_due", true)
        set(v) = prefs.edit().putBoolean("reminder_due", v).apply()

    var onboarded: Boolean
        get() = prefs.getBoolean("onboarded", false)
        set(v) = prefs.edit().putBoolean("onboarded", v).apply()

    var sttKey: String
        get() = prefs.getString("stt_key", "") ?: ""
        set(v) = prefs.edit().putString("stt_key", v.trim()).apply()

    companion object {
        const val DEFAULT_MODEL = "Claude Haiku 5.5"
        val MODELS = listOf("Claude Haiku 5.5", "GPT-6 Luna", "GLM 5.3 Flash", "DeepSeek V4.1 Flash", "GLM 5.2")
    }
}
