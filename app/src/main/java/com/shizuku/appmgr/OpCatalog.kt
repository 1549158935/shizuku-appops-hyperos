package com.shizuku.appmgr

object OpCatalog {

    private data class OpEntry(
        val op: String?,
        val label: String,
        val explanation: String,
        val sensitive: Boolean,
        val modifiable: Boolean
    )

    private val ENTRIES = listOf(
        OpEntry(
            "CAMERA", "相机",
            "允许：可打开相机；忽略：保留权限但画面不送达；拒绝：禁止调用相机。",
            true, true
        ),
        OpEntry(
            "RECORD_AUDIO", "麦克风",
            "允许：可录制音频；忽略：保留权限但录音返回空白；拒绝：禁止录音。",
            true, true
        ),
        OpEntry(
            "FINE_LOCATION", "精确定位",
            "允许：可获取精确定位；忽略：后台时不提供位置；拒绝：禁止定位。",
            true, true
        ),
        OpEntry(
            "COARSE_LOCATION", "粗略定位",
            "允许：可获取粗略位置；忽略：不提供位置；拒绝：禁止定位。",
            true, true
        ),
        OpEntry(
            "SYSTEM_ALERT_WINDOW", "悬浮窗",
            "允许：可在其他应用上层显示界面；忽略 / 拒绝：禁止覆盖其他应用。",
            true, true
        ),
        OpEntry(
            "POST_NOTIFICATION", "通知",
            "允许：可发送通知；忽略：通知不在状态栏展示。",
            false, true
        ),
        OpEntry(
            "REQUEST_INSTALL_PACKAGES", "安装未知应用",
            "允许：可安装外部来源应用；拒绝：禁止安装未知来源应用。",
            false, true
        ),
        OpEntry(
            "PICTURE_IN_PICTURE", "画中画",
            "允许：可使用小窗画中画播放；拒绝：禁止小窗模式。",
            false, true
        ),
        OpEntry(
            "RUN_IN_BACKGROUND", "后台运行",
            "允许：可在后台继续运行；忽略：后台运行受到限制。",
            false, true
        ),
        OpEntry(
            "RUN_ANY_IN_BACKGROUND", "后台活动",
            "允许：可在后台启动界面；忽略：禁止后台拉起应用界面。",
            false, true
        ),
        OpEntry(
            "READ_CLIPBOARD", "读取剪贴板",
            "允许：可读取剪贴板内容；拒绝：禁止读取剪贴板。",
            true, true
        ),
        OpEntry(
            null, "保持唤醒（Wake Lock）",
            "由电源锁权限控制，系统未提供独立的 AppOps 开关。",
            false, false
        ),
        OpEntry(
            null, "前台服务",
            "前台服务由系统通知与权限机制管理，无独立 AppOps 开关。",
            false, false
        ),
        OpEntry(
            null, "虚拟定位",
            "由开发者选项与系统模拟位置设置控制，本应用不提供修改入口。",
            false, false
        ),
        OpEntry(
            null, "截屏 / 录屏 / 屏幕投影",
            "由系统在每次发起时弹窗授权，应用侧无法预先修改该状态。",
            true, false
        )
    )

    fun buildRows(appOps: Map<String, String>?): List<OpRow> = ENTRIES.map { e ->
        OpRow(
            op = e.op,
            label = e.label,
            explanation = e.explanation,
            sensitive = e.sensitive,
            modifiable = e.modifiable,
            state = e.op?.let { appOps?.get(it) }
        )
    }

    fun stateLabel(state: String?): String = when (state?.lowercase()) {
        "allow", "allowed" -> "允许"
        "ignore", "ignored" -> "忽略"
        "deny", "denied" -> "拒绝"
        null -> "不可用"
        else -> state
    }
}
