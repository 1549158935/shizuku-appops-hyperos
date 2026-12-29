package com.shizuku.appmgr

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

/**
 * 设置页：外观（主题色）、语言、关于 三个分区。
 * 不包含广告、统计、登录、内购、自动更新检查或联网公告。
 */
class SettingsActivity : Activity() {

    private lateinit var swatchContainer: LinearLayout
    private lateinit var langContainer: LinearLayout
    private lateinit var headerBar: View
    private lateinit var licenseFull: TextView
    private lateinit var licenseToggle: TextView
    private var licenseExpanded = false

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleManager.wrap(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        swatchContainer = findViewById(R.id.swatchContainer)
        langContainer = findViewById(R.id.langContainer)
        headerBar = findViewById(R.id.headerBar)
        licenseFull = findViewById(R.id.licenseFull)
        licenseToggle = findViewById(R.id.licenseToggle)

        findViewById<Button>(R.id.customColorButton).setOnClickListener { showCustomColorDialog() }
        findViewById<Button>(R.id.resetColorButton).setOnClickListener {
            ThemeManager.resetAccent(this)
            refreshSwatches()
            applyHeaderColor()
            UiTheme.apply(this)
        }
        findViewById<Button>(R.id.licenseLinkButton).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.about_license_url))))
        }
        licenseToggle.setOnClickListener { toggleLicense() }

        fillAboutValues()
        refreshSwatches()
        buildLanguageRows()
        applyHeaderColor()
        UiTheme.apply(this)
    }

    // ---------- 外观：主题色 ----------

    private fun applyHeaderColor() {
        headerBar.background = UiTheme.roundedRect(
            this, ThemeManager.accentContainer(this), 16, 0, 0
        )
    }

    private fun refreshSwatches() {
        swatchContainer.removeAllViews()
        val current = ThemeManager.accent(this)
        ThemeManager.presets.forEach { color ->
            val size = dp(40)
            val lp = LinearLayout.LayoutParams(size, size).apply {
                marginEnd = dp(12)
            }
            val swatch = View(this).apply {
                layoutParams = lp
                val bg = GradientDrawable()
                bg.shape = GradientDrawable.OVAL
                bg.setColor(color)
                val selected = color == current
                val strokeColor = if (selected) ThemeManager.accent(this@SettingsActivity)
                else resources.getColor(R.color.stroke, theme)
                bg.setStroke(dp(if (selected) 3 else 1), strokeColor)
                background = bg
            }
            swatch.setOnClickListener {
                ThemeManager.setAccent(this, color)
                refreshSwatches()
                applyHeaderColor()
                UiTheme.apply(this)
            }
            swatchContainer.addView(swatch)
        }
    }

    private fun showCustomColorDialog() {
        val current = ThemeManager.accent(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(8))
        }

        val preview = View(this).apply {
            val size = dp(48)
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                bottomMargin = dp(16)
                gravity = Gravity.CENTER
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(current)
            }
        }
        root.addView(preview)

        val red = SeekBar(this).apply { max = 255; progress = Color.red(current) }
        val green = SeekBar(this).apply { max = 255; progress = Color.green(current) }
        val blue = SeekBar(this).apply { max = 255; progress = Color.blue(current) }
        val watcher = {
            val c = Color.argb(255, red.progress, green.progress, blue.progress)
            (preview.background as GradientDrawable).setColor(c)
        }
        red.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) = watcher()
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        green.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) = watcher()
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        blue.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) = watcher()
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        root.addView(red)
        root.addView(green)
        root.addView(blue)

        AlertDialog.Builder(this)
            .setTitle(R.string.accent_custom)
            .setView(root)
            .setPositiveButton(R.string.action_ok) { _, _ ->
                ThemeManager.setAccent(this, Color.argb(255, red.progress, green.progress, blue.progress))
                refreshSwatches()
                applyHeaderColor()
                UiTheme.apply(this)
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
            .also { it.window?.setBackgroundDrawableResource(R.drawable.dialog_bg) }
    }

    // ---------- 语言 ----------

    private fun buildLanguageRows() {
        langContainer.removeAllViews()
        val current = LocaleManager.language(this)
        val names = mapOf(
            LocaleManager.LANG_ZH to R.string.lang_name_zh,
            LocaleManager.LANG_EN to R.string.lang_name_en,
            LocaleManager.LANG_ZH_TW to R.string.lang_name_zh_tw
        )
        LocaleManager.supported.forEach { code ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(12), 0, dp(12))
            }
            val selected = code == current
            val label = TextView(this).apply {
                text = getString(names[code]!!)
                textSize = 15f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setTextColor(
                    if (selected) ThemeManager.accent(this@SettingsActivity)
                    else resources.getColor(R.color.text_primary, theme)
                )
            }
            val check = TextView(this).apply {
                text = if (selected) "✓" else ""
                setTextColor(ThemeManager.accent(this@SettingsActivity))
                textSize = 16f
            }
            row.addView(label)
            row.addView(check)
            row.setOnClickListener {
                if (code == current) return@setOnClickListener
                LocaleManager.setLanguage(this, code)
                recreate()
            }
            langContainer.addView(row)
        }
    }

    // ---------- 关于 ----------

    private fun fillAboutValues() {
        findViewById<TextView>(R.id.aboutProjectValue).text =
            "${getString(R.string.about_origin_project_label)}：${getString(R.string.about_origin_project)}"
        findViewById<TextView>(R.id.aboutAuthorValue).text =
            "${getString(R.string.about_origin_author_label)}：${getString(R.string.about_origin_author)}"
        findViewById<TextView>(R.id.aboutRepoValue).text = getString(R.string.about_origin_repo_url)
        findViewById<TextView>(R.id.aboutLicenseValue).text =
            "${getString(R.string.about_origin_license_label)}：${getString(R.string.about_origin_license)}"
    }

    private fun toggleLicense() {
        licenseExpanded = !licenseExpanded
        licenseFull.maxLines = if (licenseExpanded) Int.MAX_VALUE else 4
        licenseToggle.setText(
            if (licenseExpanded) R.string.about_license_show_less
            else R.string.about_license_show_more
        )
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()
}
