package com.shizuku.appmgr

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

object AppRepository {

    fun loadApps(context: Context, pm: PackageManager): List<AppInfo> {
        val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val listeners = Settings.Secure.getString(
            context.contentResolver, "enabled_notification_listeners"
        ) ?: ""
        val listenerSet = listeners.split(":").toSet()

        val installed = pm.getInstalledApplications(0)
        return installed.mapNotNull { ai ->
            val pkg = ai.packageName
            val pi = try {
                pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS)
            } catch (t: Throwable) {
                null
            }
            val setting = try {
                pm.getApplicationEnabledSetting(pkg)
            } catch (t: Throwable) {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            }
            val enabled = setting != PackageManager.COMPONENT_ENABLED_STATE_DISABLED &&
                    setting != PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER &&
                    setting != PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED
            val vc = pi?.let {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) it.longVersionCode else it.versionCode.toLong()
            } ?: -1L
            val perms = pi?.requestedPermissions?.toList() ?: emptyList()
            val granted = perms.filter {
                pm.checkPermission(it, pkg) == PackageManager.PERMISSION_GRANTED
            }.toSet()
            AppInfo(
                packageName = pkg,
                label = pm.getApplicationLabel(ai).toString(),
                appInfo = ai,
                versionName = pi?.versionName,
                versionCode = vc,
                firstInstallTime = pi?.firstInstallTime ?: 0L,
                lastUpdateTime = pi?.lastUpdateTime ?: 0L,
                isSystem = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                enabled = enabled,
                stopped = (ai.flags and ApplicationInfo.FLAG_STOPPED) != 0,
                // FLAG_PRIVILEGED 未在公开 SDK 中暴露，无法安全读取，保持 false 不伪造
                privileged = false,
                batteryWhitelist = try {
                    power.isIgnoringBatteryOptimizations(pkg)
                } catch (t: Throwable) {
                    false
                },
                notifyListener = pkg in listenerSet,
                declaredPermissions = perms,
                grantedPermissions = granted
            )
        }.sortedWith(compareBy({ it.label.lowercase() }, { it.packageName }))
    }

    fun loadPermissionIndex(apps: List<AppInfo>): List<PermissionIndexRow> {
        val total = HashMap<String, Int>()
        val granted = HashMap<String, Int>()
        apps.forEach { app ->
            app.declaredPermissions.forEach { p ->
                total.merge(p, 1, Int::plus)
                if (app.grantedPermissions.contains(p)) granted.merge(p, 1, Int::plus)
            }
        }
        return total.map { (p, t) -> PermissionIndexRow(p, granted[p] ?: 0, t) }
            .sortedBy { it.name }
    }

    fun loadPermissions(
        pm: PackageManager,
        pkg: String,
        appOps: Map<String, String>?
    ): List<PermissionRow> {
        val pi = try {
            pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS)
        } catch (t: Throwable) {
            return emptyList()
        }
        val perms = pi.requestedPermissions ?: return emptyList()
        val rows = ArrayList<PermissionRow>()
        perms.forEach { perm ->
            val granted = pm.checkPermission(perm, pkg) == PackageManager.PERMISSION_GRANTED
            val info = try {
                pm.getPermissionInfo(perm, 0)
            } catch (t: Throwable) {
                null
            }
            val (kind, modifiable) = PermissionCatalog.classify(info)
            val op = PermissionCatalog.appOpsOp(perm)
            val appOpsState = op?.let { appOps?.get(it) }
            rows.add(
                PermissionRow(
                    name = perm,
                    kind = kind,
                    granted = granted,
                    modifiable = modifiable,
                    sensitive = PermissionCatalog.isSensitive(perm),
                    appOpsState = appOpsState
                )
            )
        }
        return rows.sortedWith(compareBy({ !it.modifiable }, { it.name }))
    }

    /** 解析 `appops get <pkg>` 输出，映射 AppOps 操作名 → 状态（allow/ignore/deny 等） */
    fun parseAppOps(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        val map = HashMap<String, String>()
        raw.lineSequence().forEach { line ->
            val idx = line.indexOf(':')
            if (idx <= 0) return@forEach
            val op = line.substring(0, idx).trim().uppercase().replace(' ', '_')
            val state = line.substring(idx + 1).trim().substringBefore(';').trim().lowercase()
            if (op.isNotEmpty() && state.isNotEmpty()) map[op] = state
        }
        return map
    }

    data class ShellResult(val exitCode: Int, val output: String)

    fun parseShellResult(text: String?): ShellResult {
        if (text == null) return ShellResult(-1, "服务无响应")
        val lines = text.lineSequence().toMutableList()
        val first = lines.removeFirstOrNull() ?: ""
        val code = Regex("exitCode=(-?\\d+)").find(first)?.groupValues?.get(1)?.toIntOrNull() ?: -1
        return ShellResult(code, lines.joinToString("\n").trim())
    }
}
