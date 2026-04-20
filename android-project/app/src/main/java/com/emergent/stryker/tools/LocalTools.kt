package com.emergent.stryker.tools

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import java.io.File

/**
 * Sandboxed local shell. Runs a small whitelist of commands inside the
 * application's private data directory via ProcessBuilder. This does NOT
 * require root.
 *
 * Full Alpine/PRoot chroot is out of scope of the APK itself because it
 * would require shipping a ~30MB rootfs. The UI layer links to the
 * documented install procedure (see `chrootInstructions`).
 */
object LocalTools {

    val WHITELIST = listOf(
        "pwd", "ls", "ls -la", "id", "whoami", "uname -a",
        "env", "getprop ro.build.version.release",
        "cat /proc/cpuinfo", "cat /proc/meminfo",
        "df -h", "mount",
        "ip addr", "ifconfig", "netstat -an",
        "ping -c 2 1.1.1.1", "ping -c 2 8.8.8.8",
    )

    @Serializable
    data class ExecResult(
        val command: String,
        val exitCode: Int,
        val stdout: String,
        val stderr: String,
        val durationMs: Long,
        val timestamp: Long = System.currentTimeMillis(),
    )

    fun isWhitelisted(cmd: String): Boolean {
        val norm = cmd.trim().replace(Regex("\\s+"), " ")
        return WHITELIST.any { it.equals(norm, ignoreCase = false) }
    }

    suspend fun run(
        context: Context,
        command: String,
        timeoutMs: Long = 8_000,
    ): ExecResult = withContext(Dispatchers.IO) {
        val started = System.nanoTime()
        if (!isWhitelisted(command)) {
            return@withContext ExecResult(
                command = command,
                exitCode = -1,
                stdout = "",
                stderr = "Command not in whitelist. See Settings → Local Tools whitelist.",
                durationMs = 0,
            )
        }
        val parts = command.trim().split(Regex("\\s+"))
        val pb = ProcessBuilder(parts)
            .directory(context.filesDir)
            .redirectErrorStream(false)
        val process = pb.start()
        try {
            val exit = withTimeout(timeoutMs) {
                process.inputStream.use { sIn ->
                    process.errorStream.use { sErr ->
                        val out = sIn.bufferedReader().readText()
                        val err = sErr.bufferedReader().readText()
                        val code = process.waitFor()
                        return@withTimeout Triple(code, out, err)
                    }
                }
            }
            ExecResult(
                command = command,
                exitCode = exit.first,
                stdout = exit.second.take(8_000),
                stderr = exit.third.take(4_000),
                durationMs = elapsedMs(started),
            )
        } catch (_: TimeoutCancellationException) {
            runCatching { process.destroy() }
            ExecResult(
                command = command,
                exitCode = -1,
                stdout = "",
                stderr = "Timed out after ${timeoutMs}ms",
                durationMs = elapsedMs(started),
            )
        } catch (t: Throwable) {
            ExecResult(
                command = command,
                exitCode = -1,
                stdout = "",
                stderr = "${t::class.java.simpleName}: ${t.message}",
                durationMs = elapsedMs(started),
            )
        }
    }

    fun chrootInstructions(sandboxDir: File): String = """
        Alpine chroot via PRoot — install procedure (one-time, no root required):

        1. Install a PRoot-capable host: Termux (F-Droid) or any BusyBox/toybox
           environment that bundles the `proot` binary.
        2. Download the latest Alpine minirootfs for aarch64 from
           https://alpinelinux.org/downloads/ and extract it to:
             ${sandboxDir.absolutePath}/alpine
        3. From that folder, launch the sandbox with:
             proot -S alpine /bin/sh
           or, to keep the host DNS working:
             proot -b /etc/resolv.conf -S alpine /bin/sh
        4. Inside Alpine, bootstrap packages with:
             apk update && apk add nmap python3 curl

        The app does NOT ship the rootfs to keep the APK small (<5 MB).
    """.trimIndent()

    private fun elapsedMs(startedNs: Long): Long =
        ((System.nanoTime() - startedNs) / 1_000_000.0).toLong()
}
