package com.aritxonly.bdfun.infra.storage

import java.io.File

/**
 * 临时文件原子替换。
 *
 * `File.renameTo` 在 Windows 上当目标已存在时直接返回 false（POSIX 是覆盖语义），
 * 导致「先写临时文件再替换」的写法在 Windows 单元测试里第二次写入必失败；
 * `Files.move` 的 REPLACE_EXISTING 跨平台语义一致，ATOMIC_MOVE 不支持的平台
 * 回退到普通替换（仍然是整文件替换，不会读到半写入）。
 */
internal fun atomicReplace(temporary: File, target: File) {
    val tmpPath = temporary.toPath()
    val targetPath = target.toPath()
    try {
        try {
            java.nio.file.Files.move(
                tmpPath, targetPath,
                java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                java.nio.file.StandardCopyOption.REPLACE_EXISTING,
            )
        } catch (unsupported: java.nio.file.AtomicMoveNotSupportedException) {
            java.nio.file.Files.move(
                tmpPath, targetPath,
                java.nio.file.StandardCopyOption.REPLACE_EXISTING,
            )
        }
    } catch (error: java.io.IOException) {
        throw IllegalStateException("无法替换 " + target.name, error)
    }
}
