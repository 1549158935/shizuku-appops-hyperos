package com.shizuku.appmgr

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Switch
import android.widget.TextView

/**
 * 运行时把 [ThemeManager] 中的强调色应用到界面：
 * 主按钮、次按钮、危险按钮、开关、强调文字、选中态与圆角背景。
 * 仅使用 framework View，不依赖主题引擎或外部库。
 */
object UiTheme {

    const val TAG_PRIMARY = "ui_primary"
    const val TAG_SECONDARY = "ui_secondary"
    const val TAG_DANGER = "ui_danger"
    const val TAG_ACCENT = "ui_accent"

    fun apply(activity: Activity) {
        recolor(activity, activity.window.decorView)
    }

    private fun recolor(activity: Activity, view: View) {
        when (view) {
            is Button -> recolorButton(activity, view)
            is Switch -> recolorSwitch(activity, view)
            is TextView -> {
                if (view.tag == TAG_ACCENT) {
                    view.setTextColor(ThemeManager.accent(activity))
                }
            }
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                recolor(activity, view.getChildAt(i))
            }
        }
    }

    private fun recolorButton(activity: Activity, button: Button) {
        val accent = ThemeManager.accent(activity)
        when (button.tag) {
            TAG_PRIMARY -> {
                button.background = roundedRect(activity, accent, 16, 0, 0)
                button.setTextColor(ThemeManager.onAccent(activity))
            }
            TAG_SECONDARY -> {
                val surfaceSoft = activity.resources.getColor(R.color.surface_soft, activity.theme)
                val stroke = activity.resources.getColor(R.color.stroke, activity.theme)
                button.background = roundedRect(activity, surfaceSoft, 16, stroke, 1)
                button.setTextColor(activity.resources.getColor(R.color.text_primary, activity.theme))
            }
            TAG_DANGER -> {
                // 危险按钮保持语义色，不跟随强调色
                val dangerContainer = activity.resources.getColor(R.color.danger_container, activity.theme)
                button.background = roundedRect(activity, dangerContainer, 16, 0, 0)
                button.setTextColor(activity.resources.getColor(R.color.danger, activity.theme))
            }
        }
    }

    private fun recolorSwitch(activity: Activity, sw: Switch) {
        val accent = ThemeManager.accent(activity)
        val trackOff = activity.resources.getColor(R.color.switch_track_off, activity.theme)
        val thumbOff = activity.resources.getColor(R.color.switch_thumb_off, activity.theme)
        sw.trackTintList = ColorStateList(
            arrayOf(
                intArrayOf(android.R.attr.state_checked),
                intArrayOf()
            ),
            intArrayOf(accent, trackOff)
        )
        sw.thumbTintList = ColorStateList(
            arrayOf(
                intArrayOf(android.R.attr.state_checked),
                intArrayOf()
            ),
            intArrayOf(Color.WHITE, thumbOff)
        )
    }

    fun roundedRect(
        activity: Activity,
        fill: Int,
        radiusDp: Int,
        strokeColor: Int,
        strokeWidthDp: Int
    ): GradientDrawable {
        val drawable = GradientDrawable()
        drawable.shape = GradientDrawable.RECTANGLE
        drawable.setColor(fill)
        drawable.cornerRadius = dp(activity, radiusDp).toFloat()
        if (strokeColor != 0 && strokeWidthDp > 0) {
            drawable.setStroke(dp(activity, strokeWidthDp), strokeColor)
        }
        return drawable
    }

    fun dp(activity: Activity, value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        activity.resources.displayMetrics
    ).toInt()
}
