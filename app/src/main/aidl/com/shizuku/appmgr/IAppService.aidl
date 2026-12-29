package com.shizuku.appmgr;

// 在 Shizuku UserService（shell uid 2000）进程中运行的远程服务。
// 返回文本格式：第一行 exitCode=<进程退出码>，其后为命令输出（stdout 与 stderr 合并）。
interface IAppService {
    String exec(String command);
}
