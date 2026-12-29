package com.shizuku.appmgr

import android.content.Context
import android.os.RemoteException
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Shizuku UserService：运行在 shell（uid 2000）身份的远程进程。
 * 这里只做命令执行与输出回收，不持有应用 Context 的组件能力。
 */
class AppService : IAppService.Stub {

    @Suppress("unused")
    constructor()

    @Suppress("unused")
    constructor(@Suppress("UNUSED_PARAMETER") context: Context)

    @Throws(RemoteException::class)
    override fun exec(command: String): String {
        return runCommand(command)
    }

    private fun runCommand(command: String): String {
        return try {
            val process = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val code = process.waitFor()
            "exitCode=$code\n$output"
        } catch (t: Throwable) {
            "exitCode=-1\n${t.javaClass.simpleName}: ${t.message ?: "未知错误"}"
        }
    }

    @Suppress("unused")
    fun destroy() {
        System.exit(0)
    }
}
