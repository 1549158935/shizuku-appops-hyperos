package com.shizuku.appmgr

import android.content.pm.ApplicationInfo

data class PermissionRow(
    val name: String,
    val kind: String,
    val granted: Boolean,
    val modifiable: Boolean,
    val sensitive: Boolean,
    val appOpsState: String?
)

data class AppInfo(
    val packageName: String,
    val label: String,
    val appInfo: ApplicationInfo,
    val versionName: String?,
    val versionCode: Long,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
    val isSystem: Boolean,
    val enabled: Boolean,
    val stopped: Boolean = false,
    val privileged: Boolean = false,
    val batteryWhitelist: Boolean = false,
    val notifyListener: Boolean = false,
    val declaredPermissions: List<String> = emptyList(),
    val grantedPermissions: Set<String> = emptySet()
)

data class PermissionIndexRow(
    val name: String,
    val granted: Int,
    val total: Int
)

data class OpRow(
    val op: String?,
    val label: String,
    val explanation: String,
    val sensitive: Boolean,
    val modifiable: Boolean,
    val state: String?
)
