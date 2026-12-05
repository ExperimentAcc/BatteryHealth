package com.batteryhealth.app.data

import rikka.shizuku.Shizuku
import kotlin.concurrent.thread

/**
 * Runs shell commands through Shizuku. Only ever called from the "Sync now" button.
 *
 * `Shizuku.newProcess` became private in API 13, so it is invoked via reflection (the officially
 * tolerated approach for simple one-shot commands; no AIDL UserService needed).
 */
object ShizukuShell {

    private val newProcess by lazy {
        Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        ).apply { isAccessible = true }
    }

    /** Runs `sh -c <command>` as the Shizuku user (shell/root) and returns stdout. */
    fun exec(command: String): String {
        val process = newProcess.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
        // Drain stderr on the side so the process can never block on a full pipe.
        val errDrain = thread(isDaemon = true) { runCatching { process.errorStream.readBytes() } }
        return try {
            val out = process.inputStream.bufferedReader().use { it.readText() }
            process.waitFor()
            out
        } finally {
            runCatching { errDrain.join(500) }
            runCatching { process.destroy() }
        }
    }

    const val CMD_BATTERYSTATS = "dumpsys batterystats 2>/dev/null | grep -iE 'capacity|cycle'"
    const val CMD_BATTERY = "dumpsys battery 2>/dev/null"
    const val CMD_SYSFS =
        "for d in battery bms; do for n in charge_full charge_full_design cycle_count; do " +
            "p=/sys/class/power_supply/\$d/\$n; [ -r \$p ] && echo \"\$d/\$n=\$(cat \$p 2>/dev/null)\"; done; done; true"
}
