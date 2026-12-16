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

    companion object {
        const val DEFAULT_MODEL = "Claude Haiku 5.5"
        val MODELS = listOf("Claude Haiku 5.5", "GPT-6 Luna", "GLM 5.3 Flash", "DeepSeek V4.1 Flash", "GLM 5.2")
    }
}
