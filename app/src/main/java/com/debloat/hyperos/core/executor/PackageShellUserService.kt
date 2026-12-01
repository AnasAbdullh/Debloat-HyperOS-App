package com.debloat.hyperos.core.executor

import androidx.annotation.Keep
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.atomic.AtomicLong
import kotlin.system.exitProcess

/**
 * Shizuku UserService running in the UID 2000 privileged process.
 * Maintains a single persistent `/system/bin/sh` session with merged
 * stdout/stderr to eliminate per-package process spawning overhead and
 * prevent pipe-buffer deadlocks.
 */
@Keep
class PackageShellUserService() : IPackageShellService.Stub() {

    private val shellLock = Any()
    private val commandCounter = AtomicLong(0L)

    private var shellProcess: Process? = null
    private var shellWriter: BufferedWriter? = null
    private var shellReader: BufferedReader? = null

    private fun ensureShellLocked() {
        val current = shellProcess
        if (current != null && current.isAlive && shellWriter != null && shellReader != null) {
            return
        }
        resetShellLocked()
        val process = ProcessBuilder("/system/bin/sh")
            .redirectErrorStream(true)
            .start()
        shellProcess = process
        shellWriter = BufferedWriter(OutputStreamWriter(process.outputStream))
        shellReader = BufferedReader(InputStreamReader(process.inputStream))
    }

    private fun resetShellLocked() {
        runCatching { shellWriter?.close() }
        runCatching { shellReader?.close() }
        runCatching { shellProcess?.destroyForcibly() }
        shellWriter = null
        shellReader = null
        shellProcess = null
    }

    override fun executeCommand(command: String?): String {
        val cmd = command?.trim().orEmpty()
        if (cmd.isEmpty()) {
            return "-1\nEmpty command"
        }

        synchronized(shellLock) {
            return try {
                ensureShellLocked()
                val writer = shellWriter ?: return "-1\nShell writer unavailable"
                val reader = shellReader ?: return "-1\nShell reader unavailable"

                val marker = "__DEBLOAT_DONE_${System.nanoTime()}_${commandCounter.incrementAndGet()}__"
                writer.write(cmd)
                writer.newLine()
                writer.write("__rc=$?; echo \"\"; echo \"$marker:\$__rc\"")
                writer.newLine()
                writer.flush()

                val outputLines = mutableListOf<String>()
                var exitCode: Int
                while (true) {
                    val line = reader.readLine()
                    if (line == null) {
                        resetShellLocked()
                        return "-1\nPersistent shell stream closed"
                    }
                    if (line.startsWith("$marker:")) {
                        exitCode = line.substringAfter("$marker:").trim().toIntOrNull() ?: -1
                        break
                    }
                    outputLines.add(line)
                }

                val output = outputLines.joinToString("\n").trim()
                "$exitCode\n$output"
            } catch (t: Throwable) {
                resetShellLocked()
                "-1\n${t.message ?: "Shell execution error"}"
            }
        }
    }

    override fun executeBatchCommands(commands: Array<out String>?): Array<String> {
        if (commands.isNullOrEmpty()) return emptyArray()
        return Array(commands.size) { index ->
            executeCommand(commands[index])
        }
    }

    override fun destroy() {
        synchronized(shellLock) {
            resetShellLocked()
        }
        exitProcess(0)
    }
}
