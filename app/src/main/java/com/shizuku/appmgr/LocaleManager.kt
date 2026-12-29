package com.shizuku.appmgr

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import java.util.Locale

/**
 * 应用内语言持久化与上下文包装。
 * 支持：简体中文（zh）、English（en）、繁體中文（zh-TW）。
 */
object LocaleManager {

    const val LANG_ZH = "zh"
    const val LANG_EN = "en"
    const val LANG_ZH_TW = "zh-TW"

    val supported: List<String> = listOf(LANG_ZH, LANG_EN, LANG_ZH_TW)

    private const val PREFS = "app_settings"
    private const val KEY_LANG = "language"

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun language(ctx: Context): String =
        prefs(ctx).getString(KEY_LANG, LANG_ZH) ?: LANG_ZH

    fun setLanguage(ctx: Context, code: String) {
        prefs(ctx).edit().putString(KEY_LANG, code).apply()
    }

    /** 返回套用当前语言的 Context；需在 Activity.attachBaseContext 与 Application.attachBaseContext 中使用。 */
    fun wrap(base: Context): Context {
        val code = language(base)
        val tag = if (code == LANG_ZH) "zh-CN" else code
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
