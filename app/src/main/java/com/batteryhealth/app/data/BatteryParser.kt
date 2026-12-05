package com.batteryhealth.app.data

import kotlin.math.roundToInt

/**
 * Multi-brand fallback parser (Pixel, Samsung, Xiaomi, OnePlus, Motorola, Nothing, Vivo Funtouch OS...).
 *
 *  a) `dumpsys batterystats`  -> "Capacity:" (design) and "Last learned battery capacity:" (current full)
 *  b) /sys/class/power_supply/{battery,bms}/charge_full[_design] and `dumpsys battery` mSavedBatteryAsoc
 *  c) cycle count: `dumpsys battery`, `dumpsys batterystats`, sysfs cycle_count, mSavedBatteryUsage
 *  d) Maximum capacity % = learned / design * 100
 */
object BatteryParser {

    data class Result(
        val designMah: Int?,
        val learnedMah: Int?,
        val healthPercent: Float?,
        val cycleCount: Int?,
        val technology: String?,
        val source: String
    ) {
        /** True when we found at least something worth caching. */
        val hasUsefulData: Boolean get() = healthPercent != null || learnedMah != null || designMah != null
    }

    private val DESIGN_RE = Regex("""(?:^|[\s,])Capacity:\s*([0-9]+(?:\.[0-9]+)?)""", RegexOption.MULTILINE)
    private val LEARNED_RE = Regex("""Last learned battery capacity:\s*([0-9]+(?:\.[0-9]+)?)""", RegexOption.IGNORE_CASE)
    private val ASOC_RE = Regex("""mSavedBatteryAsoc\s*[:=]\s*([0-9]+)""", RegexOption.IGNORE_CASE)
    private val CYCLE_RE = Regex("""cycle[_ ]?count\s*[:=]\s*([0-9]+)""", RegexOption.IGNORE_CASE)
    private val USAGE_RE = Regex("""mSavedBatteryUsage\s*[:=]\s*([0-9]+)""", RegexOption.IGNORE_CASE)
    private val TECH_RE = Regex("""^\s*technology:\s*(.+)$""", setOf(RegexOption.MULTILINE, RegexOption.IGNORE_CASE))

    fun parse(batterystats: String, battery: String, sysfsDump: String): Result {
        val sysfs = parseSysfs(sysfsDump)
        val sources = linkedSetOf<String>()

        // a) dumpsys batterystats
        var design = DESIGN_RE.find(batterystats)?.groupValues?.get(1)?.toDoubleOrNull()?.let(::normalizeMah)
        var learned = LEARNED_RE.find(batterystats)?.groupValues?.get(1)?.toDoubleOrNull()?.let(::normalizeMah)
        if (design != null || learned != null) sources += "dumpsys batterystats"

        // b) sysfs fallbacks
        if (design == null) {
            design = sysfsValue(sysfs, "charge_full_design")?.let(::normalizeMah)
            if (design != null) sources += "sysfs charge_full_design"
        }
        if (learned == null) {
            learned = sysfsValue(sysfs, "charge_full")?.let(::normalizeMah)
            if (learned != null) sources += "sysfs charge_full"
        }

        // d) maximum capacity %
        var percent: Float? = if (learned != null && design != null && design > 0) {
            (learned.toFloat() / design.toFloat() * 100f).coerceIn(0f, 100f)
        } else null

        // b) ASOC fallback (percentage reported directly by the fuel gauge)
        if (percent == null) {
            val asoc = ASOC_RE.find(battery)?.groupValues?.get(1)?.toIntOrNull()
            if (asoc != null && asoc in 1..100) {
                percent = asoc.toFloat()
                sources += "mSavedBatteryAsoc"
            }
        }

        // c) cycle count
        val cycles = firstValidCycle(
            CYCLE_RE.find(battery)?.groupValues?.get(1),
            CYCLE_RE.find(batterystats)?.groupValues?.get(1),
            sysfsValue(sysfs, "cycle_count")?.toLong()?.toString(),
            USAGE_RE.find(battery)?.groupValues?.get(1)
        )

        val tech = TECH_RE.find(battery)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }

        return Result(
            designMah = design,
            learnedMah = learned,
            healthPercent = percent,
            cycleCount = cycles,
            technology = tech,
            source = sources.joinToString(" + ")
        )
    }

    /** Values > 100,000 are µAh and get divided by 1,000. Implausible numbers are rejected. */
    fun normalizeMah(raw: Double): Int? {
        if (raw <= 0) return null
        val mah = if (raw > 100_000) raw / 1000.0 else raw
        return mah.roundToInt().takeIf { it in 300..30_000 }
    }

    private fun firstValidCycle(vararg candidates: String?): Int? =
        candidates.firstNotNullOfOrNull { c -> c?.trim()?.toIntOrNull()?.takeIf { it in 1..20_000 } }

    /** Parses lines like `battery/charge_full=4300000` into a map. */
    private fun parseSysfs(dump: String): Map<String, Double> =
        dump.lineSequence().mapNotNull { line ->
            val idx = line.indexOf('=')
            if (idx <= 0) return@mapNotNull null
            val value = line.substring(idx + 1).trim().toDoubleOrNull() ?: return@mapNotNull null
            line.substring(0, idx).trim() to value
        }.toMap()

    /** Looks at /battery first, then /bms. */
    private fun sysfsValue(map: Map<String, Double>, name: String): Double? =
        map["battery/$name"] ?: map["bms/$name"]
}
