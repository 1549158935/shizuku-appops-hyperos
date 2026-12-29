package com.shizuku.appmgr

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.TextWatcher
import android.util.TypedValue
import android.view.View
import android.widget.AdapterView
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var statusText: TextView
    private lateinit var permissionButton: Button
    private lateinit var settingsButton: Button
    private lateinit var appList: ListView
    private lateinit var permList: ListView
    private lateinit var tabList: Button
    private lateinit var tabPerm: Button
    private lateinit var chipsContainer: LinearLayout
    private lateinit var searchBox: EditText

    private lateinit var appAdapter: AppListAdapter
    private lateinit var permAdapter: PermissionIndexAdapter

    private var fullApps: List<AppInfo> = emptyList()
    private var permIndex: List<PermissionIndexRow> = emptyList()
    private var currentTab = 0
    private var filter = Filter.ALL
    private var searchText = ""
    private var permissionFilter: String? = null

    private var statusDialogShowing = false
    private var autoServiceDialogShown = false
    private var autoPermissionDialogShown = false

    private enum class Filter(val labelRes: Int) {
        ALL(R.string.filter_all),
        USER(R.string.filter_user),
        SYSTEM(R.string.filter_system),
        DISABLED(R.string.filter_disabled),
        STOPPED(R.string.filter_stopped),
        PRIVILEGED(R.string.filter_privileged),
        SPECIAL(R.string.filter_special)
    }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleManager.wrap(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        permissionButton = findViewById(R.id.permissionButton)
        settingsButton = findViewById(R.id.settingsButton)
        appList = findViewById(R.id.appList)
        permList = findViewById(R.id.permList)
        tabList = findViewById(R.id.tabList)
        tabPerm = findViewById(R.id.tabPerm)
        chipsContainer = findViewById(R.id.chipsContainer)
        searchBox = findViewById(R.id.searchBox)

        settingsButton.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        permissionButton.tag = UiTheme.TAG_PRIMARY
        tabList.tag = UiTheme.TAG_PRIMARY
        tabPerm.tag = UiTheme.TAG_SECONDARY
        UiTheme.apply(this)

        appAdapter = AppListAdapter(this, emptyList())
        appList.adapter = appAdapter
        permAdapter = PermissionIndexAdapter(this, emptyList())
        permList.adapter = permAdapter

        appList.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            val pkg = appAdapter.getItem(position).packageName
            startActivity(
                Intent(this, DetailActivity::class.java)
                    .putExtra(EXTRA_PACKAGE, pkg)
            )
        }
        permList.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            permissionFilter = permAdapter.getItem(position).name
            switchTab(0)
            refreshList()
        }

        Filter.values().forEach { f ->
            val chip = Button(this).apply {
                text = getString(f.labelRes)
                tag = f.name
                setBackgroundResource(R.drawable.chip_bg)
                setTextColor(resources.getColor(R.color.text_primary, theme))
                textSize = 12.5f
                val padH = dp(12)
                val padV = dp(8)
                setPadding(padH, padV, padH, padV)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = dp(8)
                }
                setOnClickListener {
                    filter = f
                    permissionFilter = null
                    refreshList()
                }
            }
            chipsContainer.addView(chip)
        }

        tabList.setOnClickListener { switchTab(0) }
        tabPerm.setOnClickListener { switchTab(1) }

        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchText = s?.toString() ?: ""
                refreshList()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        permissionButton.setOnClickListener { showNeedPermissionDialog(automatic = false) }

        ShizukuBridge.register()
        ShizukuBridge.onStateChange = { runOnUiThread { refreshStatus() } }
        ShizukuBridge.onPermissionResult = { granted ->
            runOnUiThread {
                refreshStatus()
                if (granted) loadApps()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        UiTheme.apply(this)
        applyTabStyle()
        refreshStatus()
        loadApps()
    }

    override fun onDestroy() {
        ShizukuBridge.unregister()
        super.onDestroy()
    }

    private fun switchTab(tab: Int) {
        currentTab = tab
        appList.visibility = if (tab == 0) View.VISIBLE else View.GONE
        permList.visibility = if (tab == 1) View.VISIBLE else View.GONE
        applyTabStyle()
        refreshList()
    }

    private fun applyTabStyle() {
        val accent = ThemeManager.accent(this)
        val onAccent = ThemeManager.onAccent(this)
        val surfaceSoft = resources.getColor(R.color.surface_soft, theme)
        val stroke = resources.getColor(R.color.stroke, theme)
        fun primary(b: Button) {
            b.background = UiTheme.roundedRect(this, accent, 16, 0, 0)
            b.setTextColor(onAccent)
        }
        fun secondary(b: Button) {
            b.background = UiTheme.roundedRect(this, surfaceSoft, 16, stroke, 1)
            b.setTextColor(resources.getColor(R.color.text_primary, theme))
        }
        if (currentTab == 0) {
            primary(tabList)
            secondary(tabPerm)
        } else {
            secondary(tabList)
            primary(tabPerm)
        }
    }

    private fun refreshChips() {
        val accent = ThemeManager.accent(this)
        val onAccent = ThemeManager.onAccent(this)
        val surfaceSoft = resources.getColor(R.color.surface_soft, theme)
        val stroke = resources.getColor(R.color.stroke, theme)
        for (i in 0 until chipsContainer.childCount) {
            val chip = chipsContainer.getChildAt(i) as Button
            val active = chip.tag as? String == filter.name
            if (active) {
                chip.background = UiTheme.roundedRect(this, accent, 16, 0, 0)
                chip.setTextColor(onAccent)
            } else {
                chip.background = UiTheme.roundedRect(this, surfaceSoft, 16, stroke, 1)
                chip.setTextColor(resources.getColor(R.color.text_primary, theme))
            }
        }
    }

    private fun refreshStatus() {
        when (ShizukuBridge.statusLevel()) {
            0 -> {
                statusText.text = getString(R.string.status_not_running)
                statusText.setTextColor(resources.getColor(R.color.danger, theme))
                permissionButton.visibility = View.GONE
                showServiceMissingDialog()
            }
            1 -> {
                statusText.text = getString(R.string.status_no_permission)
                statusText.setTextColor(resources.getColor(R.color.warning, theme))
                permissionButton.visibility = View.VISIBLE
                showNeedPermissionDialog(automatic = true)
            }
            else -> {
                statusText.text = getString(R.string.status_granted)
                statusText.setTextColor(resources.getColor(R.color.success, theme))
                permissionButton.visibility = View.GONE
                ShizukuBridge.bindService()
            }
        }
    }

    private fun showServiceMissingDialog() {
        if (statusDialogShowing || autoServiceDialogShown) return
        autoServiceDialogShown = true
        statusDialogShowing = true
        AlertDialog.Builder(this)
            .setMessage(R.string.status_not_running)
            .setPositiveButton(R.string.action_ok) { dialog, _ -> dialog.dismiss() }
            .setOnDismissListener { statusDialogShowing = false }
            .show()
            .also { styleDialog(it) }
    }

    private fun showNeedPermissionDialog(automatic: Boolean) {
        if (statusDialogShowing) return
        if (automatic) {
            if (autoPermissionDialogShown) return
            autoPermissionDialogShown = true
        }
        statusDialogShowing = true
        AlertDialog.Builder(this)
            .setMessage(R.string.status_no_permission)
            .setPositiveButton(R.string.action_ok) { _, _ -> ShizukuBridge.requestPermission() }
            .setNegativeButton(R.string.action_cancel) { dialog, _ -> dialog.dismiss() }
            .setOnDismissListener { statusDialogShowing = false }
            .show()
            .also { styleDialog(it) }
    }

    private fun styleDialog(dialog: AlertDialog) {
        dialog.window?.setBackgroundDrawableResource(R.drawable.dialog_bg)
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

    private fun loadApps() {
        Thread {
            fullApps = AppRepository.loadApps(this, packageManager)
            permIndex = AppRepository.loadPermissionIndex(fullApps)
            runOnUiThread { refreshList() }
        }.start()
    }

    private fun refreshList() {
        val q = searchText.trim()
        val filtered = fullApps.filter { app ->
            (permissionFilter == null || app.declaredPermissions.contains(permissionFilter)) &&
                matchesFilter(app) &&
                (q.isEmpty() || app.label.contains(q, true) || app.packageName.contains(q, true))
        }
        appAdapter.setData(filtered)
        permAdapter.setData(permIndex)
        refreshChips()
    }

    private fun matchesFilter(app: AppInfo): Boolean = when (filter) {
        Filter.ALL -> true
        Filter.USER -> !app.isSystem
        Filter.SYSTEM -> app.isSystem
        Filter.DISABLED -> !app.enabled
        Filter.STOPPED -> app.stopped
        Filter.PRIVILEGED -> app.privileged
        Filter.SPECIAL -> app.batteryWhitelist || app.notifyListener
    }

    companion object {
        const val EXTRA_PACKAGE = "package"
    }
}
