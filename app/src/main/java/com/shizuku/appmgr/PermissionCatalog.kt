package com.shizuku.appmgr

import android.content.pm.PermissionInfo

object PermissionCatalog {

    private val SENSITIVE = setOf(
        "android.permission.CAMERA",
        "android.permission.RECORD_AUDIO",
        "android.permission.ACCESS_FINE_LOCATION",
        "android.permission.ACCESS_COARSE_LOCATION",
        "android.permission.ACCESS_BACKGROUND_LOCATION",
        "android.permission.READ_CONTACTS",
        "android.permission.WRITE_CONTACTS",
        "android.permission.GET_ACCOUNTS",
        "android.permission.READ_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.SEND_SMS",
        "android.permission.RECEIVE_WAP_PUSH",
        "android.permission.READ_EXTERNAL_STORAGE",
        "android.permission.WRITE_EXTERNAL_STORAGE",
        "android.permission.MANAGE_EXTERNAL_STORAGE",
        "android.permission.READ_MEDIA_IMAGES",
        "android.permission.READ_MEDIA_VIDEO",
        "android.permission.READ_MEDIA_AUDIO"
    )

    fun isSensitive(perm: String): Boolean = perm in SENSITIVE

    /**
     * @return Pair(权限分类文案, 是否可由 shell 通过 pm grant / revoke 修改)
     */
    fun classify(info: PermissionInfo?): Pair<String, Boolean> {
        val level = info?.protectionLevel ?: 0
        val base = level and PermissionInfo.PROTECTION_MASK_BASE
        return when (base) {
            PermissionInfo.PROTECTION_DANGEROUS -> "运行时权限" to true
            PermissionInfo.PROTECTION_SIGNATURE,
            PermissionInfo.PROTECTION_SIGNATURE_OR_SYSTEM,
            PermissionInfo.PROTECTION_INTERNAL -> "签名或系统权限" to false
            else -> "普通/安装时权限" to false
        }
    }

    /** 权限对应的 AppOps 操作名（尽力而为，无对应项返回 null） */
    fun appOpsOp(perm: String): String? = when (perm) {
        "android.permission.CAMERA" -> "CAMERA"
        "android.permission.RECORD_AUDIO" -> "RECORD_AUDIO"
        "android.permission.ACCESS_FINE_LOCATION" -> "FINE_LOCATION"
        "android.permission.ACCESS_COARSE_LOCATION" -> "COARSE_LOCATION"
        "android.permission.READ_EXTERNAL_STORAGE",
        "android.permission.WRITE_EXTERNAL_STORAGE",
        "android.permission.MANAGE_EXTERNAL_STORAGE" -> "STORAGE"
        else -> null
    }
}
