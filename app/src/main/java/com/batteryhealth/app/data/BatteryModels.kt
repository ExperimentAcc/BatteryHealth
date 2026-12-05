package com.batteryhealth.app.data

/** One cached reading of the battery, saved locally so Shizuku can be closed afterwards. */
data class BatterySnapshot(
    val timestamp: Long,
    val designMah: Int?,
    val learnedMah: Int?,
    /** Maximum capacity % = learned / design * 100 (or ASOC when mAh values are not exposed). */
    val healthPercent: Float?,
    val cycleCount: Int?,
    val technology: String?,
    /** Human readable list of where the numbers came from (batterystats, sysfs, ASOC...). */
    val source: String
)

enum class HealthState { Normal, Degraded, ServiceRecommended, Unknown }

fun healthStateFor(percent: Float?): HealthState = when {
    percent == null -> HealthState.Unknown
    percent >= 80f -> HealthState.Normal
    percent >= 70f -> HealthState.Degraded
    else -> HealthState.ServiceRecommended
}

val BatterySnapshot.state: HealthState get() = healthStateFor(healthPercent)

enum class ShizukuStatus { NotInstalled, NotRunning, Unsupported, NeedsPermission, Ready }
