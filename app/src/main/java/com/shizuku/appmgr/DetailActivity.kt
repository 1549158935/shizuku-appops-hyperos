package com.shizuku.appmgr

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DetailActivity : Activity() {

    private lateinit var pkg: String
    private var app: AppInfo? = null
    private var permissions: List<PermissionRow> = emptyList()
    private var appOps: Map<String, String> = emptyMap()
    private var opRows: List<OpRow> = emptyList()

    private lateinit var infoContainer: LinearLayout
    private lateinit var systemPermContainer: LinearLayout
    private lateinit var runtimePermContainer: LinearLayout
    private lateinit var opsContainer: LinearLayout
    private lateinit var batteryContainer: LinearLayout
    private lateinit var forceStopButton: Button
    private lateinit var clearDataButton: Button
    private lateinit var uninstallButton: Button
    private lateinit var openDetailsButton: Button
    private lateinit var toggleButton: Button

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleManager.wrap(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pkg = intent.getStringExtra(MainActivity.EXTRA_PACKAGE) ?: run {
            finish()
            return
        }
        setContentView(R.layout.activity_detail)

        infoContainer = findViewById(R.id.infoContainer)
        systemPermContainer = findViewById(R.id.systemPermContainer)
        runtimePermContainer = findViewById(R.id.runtimePermContainer)
        opsContainer = findViewById(R.id.opsContainer)
        batteryContainer = findViewById(R.id.batteryContainer)
        forceStopButton = findViewById(R.id.forceStopButton)
        clearDataButton = findViewById(R.id.clearDataButton)
        uninstallButton = findViewById(R.id.uninstallButton)
        openDetailsButton = findViewById(R.id.openDetailsButton)
        toggleButton = findViewById(R.id.toggleButton)

        forceStopButton.tag = UiTheme.TAG_DANGER
        clearDataButton.tag = UiTheme.TAG_DANGER
        uninstallButton.tag = UiTheme.TAG_DANGER
        openDetailsButton.tag = UiTheme.TAG_SECONDARY
        toggleButton.tag = UiTheme.TAG_PRIMARY
        UiTheme.apply(this)

        loadData()
    }

    private fun loadData() {
        Thread {
            val list = AppRepository.loadApps(this, packageManager)
            app = list.find { it.packageName == pkg }

            var ops: Map<String, String> = emptyMap()
            val svc = ShizukuBridge.service
            if (svc != null) {
                val res = AppRepository.parseShellResult(svc.exec("appops get $pkg"))
                ops = AppRepository.parseAppOps(res.output)
            }
            appOps = ops
            permissions = AppRepository.loadPermissions(packageManager, pkg, ops)
            opRows = OpCatalog.buildRows(ops)
            runOnUiThread { render() }
        }.start()
    }

    private fun render() {
        val info = app ?: return
        title = info.label
        infoContainer.removeAllViews()
        batteryContainer.removeAllViews()

        addInfoRow(infoContainer, R.string.app_name_title, info.label)
        addInfoRow(infoContainer, R.string.pkg_name, info.packageName)
        addInfoRow(infoContainer, R.string.uid, info.appInfo.uid.toString())
        val version = buildString {
            info.versionName?.let { append(it) }
            if (info.versionCode >= 0) append("（版本码 ${info.versionCode}）")
        }.ifBlank { getString(R.string.unavailable) }
        addInfoRow(infoContainer, R.string.version, version)
        addInfoRow(infoContainer, R.string.first_install, formatTime(info.firstInstallTime))
        addInfoRow(infoContainer, R.string.last_update, formatTime(info.lastUpdateTime))
        addInfoRow(
            infoContainer,
            R.string.system,
            if (info.isSystem) getString(R.string.system) else getString(R.string.third_party)
        )
        addInfoRow(infoContainer, R.string.info_storage, getString(R.string.storage_unavailable))

        addInfoRow(
            batteryContainer,
            R.string.battery_whitelist,
            if (info.batteryWhitelist) getString(R.string.battery_on)
            else getString(R.string.battery_off)
        )

        forceStopButton.setOnClickListener { confirmForceStop() }
        clearDataButton.setOnClickListener { confirmClearData() }

        uninstallButton.visibility = if (info.isSystem) View.GONE else View.VISIBLE
        uninstallButton.setOnClickListener { confirmUninstall() }

        openDetailsButton.setOnClickListener { openSystemDetails() }

        toggleButton.text = getString(if (info.enabled) R.string.toggle_disable else R.string.toggle_enable)
        toggleButton.setOnClickListener { confirmToggle() }

        renderSystemPerms()
        renderRuntimePerms()
        renderOps()
        applyAuthGate()
        UiTheme.apply(this)
    }

    private fun authorized(): Boolean = ShizukuBridge.binderAlive && ShizukuBridge.hasPermission

    private fun applyAuthGate() {
        val enabled = authorized()
        forceStopButton.isEnabled = enabled
        clearDataButton.isEnabled = enabled
        uninstallButton.isEnabled = enabled
        toggleButton.isEnabled = enabled
        val alpha = if (enabled) 1f else 0.45f
        listOf(forceStopButton, clearDataButton, uninstallButton, toggleButton).forEach { it.alpha = alpha }
        if (!enabled) {
            listOf(systemPermContainer, runtimePermContainer, opsContainer).forEach { container ->
                for (i in 0 until container.childCount) {
                    val rowView = container.getChildAt(i)
                    val sw = rowView.findViewById<Switch>(R.id.switchPerm)
                        ?: rowView.findViewById<Switch>(R.id.switchOp)
                    sw?.isEnabled = false
                }
            }
        }
    }

    private fun styleDialog(dialog: AlertDialog) {
        dialog.window?.setBackgroundDrawableResource(R.drawable.dialog_bg)
    }

    private fun addInfoRow(container: LinearLayout, titleRes: Int, value: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(10), 0, dp(10))
        }
        val title = TextView(this).apply {
            setText(titleRes)
            textSize = 13f
            setTextColor(resources.getColor(R.color.text_secondary, theme))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val valueView = TextView(this).apply {
            text = value
            textSize = 13f
            setTextColor(resources.getColor(R.color.text_primary, theme))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.6f)
        }
        row.addView(title)
        row.addView(valueView)
        container.addView(row)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun formatTime(ms: Long): String {
        if (ms <= 0) return getString(R.string.unavailable)
        return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(ms))
    }

    private fun renderSystemPerms() {
        systemPermContainer.removeAllViews()
        val rows = permissions.filter { !it.modifiable }
        val inflater = LayoutInflater.from(this)
        rows.forEach { row ->
            val view = inflater.inflate(R.layout.row_permission, systemPermContainer, false)
            fillPermRow(view, row, locked = true, onToggle = null)
            systemPermContainer.addView(view)
        }
        if (rows.isEmpty()) addEmptyNote(systemPermContainer)
    }

    private fun renderRuntimePerms() {
        runtimePermContainer.removeAllViews()
        val rows = permissions.filter { it.modifiable }
        val inflater = LayoutInflater.from(this)
        rows.forEach { row ->
            val view = inflater.inflate(R.layout.row_permission, runtimePermContainer, false)
            fillPermRow(view, row, locked = false) { checked -> onPermissionToggle(row, checked) }
            runtimePermContainer.addView(view)
        }
        if (rows.isEmpty()) addEmptyNote(runtimePermContainer)
    }

    private fun fillPermRow(
        view: View,
        row: PermissionRow,
        locked: Boolean,
        onToggle: ((Boolean) -> Unit)?
    ) {
        val sw = view.findViewById<Switch>(R.id.switchPerm)
        val label = view.findViewById<TextView>(R.id.permLabel)
        val meta = view.findViewById<TextView>(R.id.permMeta)
        val state = view.findViewById<TextView>(R.id.permState)

        val shortName = row.name.substringAfterLast('.')
        label.text = if (row.sensitive) "$shortName · ${getString(R.string.sensitive_tag)}" else shortName
        meta.text = "${row.kind} · ${row.name}"

        if (locked) {
            sw.isEnabled = false
            sw.isChecked = row.granted
            state.text = getString(R.string.state_locked)
        } else {
            sw.isEnabled = true
            sw.isChecked = row.granted
            state.text = buildString {
                append(if (row.granted) getString(R.string.state_granted) else getString(R.string.state_denied))
                row.appOpsState?.let { append("\n${getString(R.string.appops_prefix)}${OpCatalog.stateLabel(it)}") }
            }
            sw.setOnCheckedChangeListener { _, checked ->
                if (checked == row.granted) return@setOnCheckedChangeListener
                onToggle?.invoke(checked)
            }
        }
    }

    private fun addEmptyNote(container: LinearLayout) {
        val note = TextView(this).apply {
            text = getString(R.string.unavailable)
            setPadding(dp(10), dp(16), dp(10), dp(10))
            setTextColor(resources.getColor(R.color.text_tertiary, theme))
            textSize = 12f
        }
        container.addView(note)
    }

    private fun renderOps() {
        opsContainer.removeAllViews()
        val inflater = LayoutInflater.from(this)
        opRows.forEach { row ->
            val view = inflater.inflate(R.layout.row_op, opsContainer, false)
            val sw = view.findViewById<Switch>(R.id.switchOp)
            val label = view.findViewById<TextView>(R.id.opLabel)
            val explanation = view.findViewById<TextView>(R.id.opExplanation)
            val state = view.findViewById<TextView>(R.id.opState)

            label.text = if (row.sensitive) "${row.label} · ${getString(R.string.sensitive_tag)}" else row.label
            explanation.text = row.explanation

            when {
                !row.modifiable -> {
                    sw.isEnabled = false
                    sw.isChecked = false
                    state.text = getString(R.string.state_locked)
                }
                row.state == null -> {
                    sw.isEnabled = false
                    state.text = getString(R.string.unavailable)
                }
                else -> {
                    sw.isEnabled = true
                    val on = row.state == "allow"
                    sw.isChecked = on
                    state.text = OpCatalog.stateLabel(row.state)
                    sw.setOnCheckedChangeListener { _, checked ->
                        if (checked == on) return@setOnCheckedChangeListener
                        onOpToggle(row, checked)
                    }
                }
            }
            opsContainer.addView(view)
        }
    }

    private fun onPermissionToggle(row: PermissionRow, grant: Boolean) {
        val info = app
        if (!grant && info != null && info.isSystem) {
            AlertDialog.Builder(this)
                .setTitle(R.string.confirm_disable_title)
                .setMessage(R.string.confirm_disable_msg)
                .setPositiveButton(R.string.action_ok) { _, _ -> doPermissionToggle(row, grant) }
                .setNegativeButton(R.string.action_cancel, null)
                .show()
                .also { styleDialog(it) }
            return
        }
        doPermissionToggle(row, grant)
    }

    private fun doPermissionToggle(row: PermissionRow, grant: Boolean) {
        val svc = ShizukuBridge.service
        if (svc == null) {
            Toast.makeText(this, R.string.shizuku_unavailable, Toast.LENGTH_LONG).show()
            return
        }
        val action = if (grant) "grant" else "revoke"
        runShell("pm $action $pkg ${row.name}") { res ->
            if (res.exitCode == 0) {
                val op = PermissionCatalog.appOpsOp(row.name)
                if (op != null) {
                    val mode = if (grant) "allow" else "ignore"
                    runShell("appops set $pkg $op $mode") { }
                }
                Toast.makeText(this, R.string.action_success, Toast.LENGTH_SHORT).show()
                reloadPermissions()
                reloadOps()
            } else {
                val reason = res.output.ifBlank { "退出码 ${res.exitCode}" }
                Toast.makeText(this, "${getString(R.string.action_failed)}：$reason", Toast.LENGTH_LONG).show()
                reloadPermissions()
            }
        }
    }

    private fun onOpToggle(row: OpRow, grant: Boolean) {
        val op = row.op ?: return
        val mode = if (grant) "allow" else "ignore"
        runShell("appops set $pkg $op $mode") { res ->
            if (res.exitCode == 0) {
                Toast.makeText(this, R.string.action_success, Toast.LENGTH_SHORT).show()
            } else {
                val reason = res.output.ifBlank { "退出码 ${res.exitCode}" }
                Toast.makeText(this, "${getString(R.string.action_failed)}：$reason", Toast.LENGTH_LONG).show()
            }
            reloadOps()
        }
    }

    private fun confirmForceStop() {
        runShell("am force-stop $pkg") { res ->
            if (res.exitCode == 0) {
                Toast.makeText(this, R.string.action_success, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(
                    this,
                    "${getString(R.string.action_failed)}：${res.output.ifBlank { "退出码 ${res.exitCode}" }}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun confirmClearData() {
        val isSystem = app?.isSystem == true
        val message = buildString {
            if (isSystem) appendLine(getString(R.string.confirm_clear_system_msg))
            append(getString(R.string.confirm_clear_msg))
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.confirm_clear_title)
            .setMessage(message)
            .setPositiveButton(R.string.action_ok) { _, _ ->
                runShell("pm clear $pkg") { res ->
                    if (res.exitCode == 0) {
                        Toast.makeText(this, R.string.action_success, Toast.LENGTH_SHORT).show()
                        reloadPermissions()
                        reloadAppInfo()
                    } else {
                        Toast.makeText(
                            this,
                            "${getString(R.string.action_failed)}：${res.output.ifBlank { "退出码 ${res.exitCode}" }}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
            .also { styleDialog(it) }
    }

    private fun confirmUninstall() {
        AlertDialog.Builder(this)
            .setTitle(R.string.confirm_uninstall_title)
            .setMessage(R.string.confirm_uninstall_msg)
            .setPositiveButton(R.string.action_ok) { _, _ ->
                runShell("pm uninstall --user 0 $pkg") { res ->
                    if (res.exitCode == 0) {
                        Toast.makeText(this, R.string.action_success, Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        Toast.makeText(
                            this,
                            "${getString(R.string.action_failed)}：${res.output.ifBlank { "退出码 ${res.exitCode}" }}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
            .also { styleDialog(it) }
    }

    private fun confirmToggle() {
        val info = app ?: return
        if (info.enabled) {
            AlertDialog.Builder(this)
                .setTitle(R.string.confirm_disable_title)
                .setMessage(R.string.confirm_disable_msg)
                .setPositiveButton(R.string.action_ok) { _, _ ->
                    runShell("pm disable-user --user 0 $pkg") { res -> afterToggleResult(res) }
                }
                .setNegativeButton(R.string.action_cancel, null)
                .show()
                .also { styleDialog(it) }
        } else {
            runShell("pm enable $pkg") { res -> afterToggleResult(res) }
        }
    }

    private fun afterToggleResult(res: AppRepository.ShellResult) {
        if (res.exitCode == 0) {
            Toast.makeText(this, R.string.action_success, Toast.LENGTH_SHORT).show()
            reloadAppInfo()
        } else {
            Toast.makeText(
                this,
                "${getString(R.string.action_failed)}：${res.output.ifBlank { "退出码 ${res.exitCode}" }}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun openSystemDetails() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", pkg, null)
        )
        startActivity(intent)
    }

    private fun reloadPermissions() {
        Thread {
            permissions = AppRepository.loadPermissions(packageManager, pkg, appOps)
            runOnUiThread {
                renderSystemPerms()
                renderRuntimePerms()
                applyAuthGate()
            }
        }.start()
    }

    private fun reloadOps() {
        Thread {
            val svc = ShizukuBridge.service
            var ops = appOps
            if (svc != null) {
                val res = AppRepository.parseShellResult(svc.exec("appops get $pkg"))
                ops = AppRepository.parseAppOps(res.output)
            }
            appOps = ops
            opRows = OpCatalog.buildRows(ops)
            runOnUiThread {
                renderOps()
                applyAuthGate()
            }
        }.start()
    }

    private fun reloadAppInfo() {
        Thread {
            val list = AppRepository.loadApps(this, packageManager)
            app = list.find { it.packageName == pkg }
            runOnUiThread { render() }
        }.start()
    }

    private fun runShell(command: String, onResult: (AppRepository.ShellResult) -> Unit) {
        val svc = ShizukuBridge.service
        if (svc == null) {
            Toast.makeText(this, R.string.shizuku_unavailable, Toast.LENGTH_LONG).show()
            return
        }
        Thread {
            val res = AppRepository.parseShellResult(svc.exec(command))
            runOnUiThread { onResult(res) }
        }.start()
    }
}
