package com.shizuku.appmgr

import android.content.ComponentName
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import rikka.shizuku.Shizuku

/**
 * Shizuku 连接与权限管理的单例封装。
 * 所有特权命令都经由 [IAppService]（UserService，shell uid）执行，不使用 root。
 */
object ShizukuBridge {

    private const val REQUEST_CODE = 1001

    @Volatile
    var service: IAppService? = null
        private set

    @Volatile
    var binderAlive: Boolean = false
        private set

    @Volatile
    var bound: Boolean = false
        private set

    var onStateChange: (() -> Unit)? = null
    var onPermissionResult: ((granted: Boolean) -> Unit)? = null

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = if (binder != null && binder.pingBinder()) {
                IAppService.Stub.asInterface(binder)
            } else {
                null
            }
            onStateChange?.invoke()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            onStateChange?.invoke()
        }
    }

    private val args = Shizuku.UserServiceArgs(
        ComponentName(AppManagerApp.context, AppService::class.java)
    ).tag("appmgr-user-service").version(1).processNameSuffix("service")

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        binderAlive = true
        onStateChange?.invoke()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        binderAlive = false
        service = null
        bound = false
        onStateChange?.invoke()
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { _, grantResult ->
            // 返回后复核 checkSelfPermission，避免仅凭回调结果判定授权
            val granted = grantResult == PackageManager.PERMISSION_GRANTED && hasPermission
            onPermissionResult?.invoke(granted)
            if (granted) bindService()
        }

    fun register() {
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionResultListener)
    }

    fun unregister() {
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permissionResultListener)
    }

    val hasPermission: Boolean
        get() = try {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (t: Throwable) {
            false
        }

    fun requestPermission() {
        try {
            Shizuku.requestPermission(REQUEST_CODE)
        } catch (t: Throwable) {
            // Shizuku 未运行等情况，忽略交由界面状态提示
        }
    }

    fun bindService() {
        if (!binderAlive || !hasPermission) return
        if (bound && service != null) return
        try {
            Shizuku.bindUserService(args, connection)
            bound = true
        } catch (t: Throwable) {
            bound = false
        }
    }

    /** 界面状态文案：0=未安装/未运行，1=已连接未授权，2=已授权 */
    fun statusLevel(): Int {
        if (!binderAlive) return 0
        return if (hasPermission) 2 else 1
    }
}
