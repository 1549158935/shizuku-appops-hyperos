package com.shizuku.appmgr

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import kotlin.math.pow

/**
 * 主题色（强调色）持久化与派生配色。
 * 仅使用 SharedPreferences 与 Android framework，不引入外部色盘库。
 */
object ThemeManager {

    private const val PREFS = "app_settings"
    private const val KEY_ACCENT = "accent_color"

    /** 默认强调色（与 colors.xml 中的 primary 保持一致） */
    const val DEFAULT_ACCENT: Int = 0xFF3577E8.toInt()

    /** 预设强调色 */
    val presets: List<Int> = listOf(
        0xFF3577E8.toInt(), // 蓝（默认）
        0xFF2EA44F.toInt(), // 绿
        0xFFD9822B.toInt(), // 橙
        0xFFE5484D.toInt(), // 红
        0xFF8A5CF6.toInt(), // 紫
        0xFF12A594.toInt(), // 青
        0xFFE5487A.toInt(), // 粉
        0xFF4C6EF5.toInt()  // 靛蓝
    )

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun accent(ctx: Context): Int =
        prefs(ctx).getInt(KEY_ACCENT, DEFAULT_ACCENT)

    fun setAccent(ctx: Context, color: Int) {
        prefs(ctx).edit().putInt(KEY_ACCENT, color).apply()
    }

    fun resetAccent(ctx: Context) {
        prefs(ctx).edit().remove(KEY_ACCENT).apply()
    }

    fun isDefault(ctx: Context): Boolean = accent(ctx) == DEFAULT_ACCENT

    /** 强调色上的文字颜色：按亮度选择白或近黑，保证对比度可读。 */
    fun onAccent(ctx: Context): Int {
        return if (luminance(accent(ctx)) < 0.55) Color.WHITE else 0xFF1B2230.toInt()
    }

    /** 强调色的浅底色（用于卡片选中态、头部背景、圆角背景等）。 */
    fun accentContainer(ctx: Context, alpha: Int = 31): Int {
        val c = accent(ctx)
        return Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c))
    }

    /** 相对亮度（WCAG 简化计算），范围 0..1。 */
    fun luminance(c: Int): Double {
        val r = Color.red(c) / 255.0
        val g = Color.green(c) / 255.0
        val b = Color.blue(c) / 255.0
        fun lin(x: Double): Double =
            if (x <= 0.03928) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
        return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
    }
}
