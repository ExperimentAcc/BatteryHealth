package com.batteryhealth.app

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.batteryhealth.app.data.BatteryParser
import com.batteryhealth.app.data.BatteryRepository
import com.batteryhealth.app.data.BatterySnapshot
import com.batteryhealth.app.data.ShizukuShell
import com.batteryhealth.app.data.ShizukuStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

data class UiState(
    val latest: BatterySnapshot?,
    val history: List<BatterySnapshot>,
    val shizuku: ShizukuStatus,
    val syncing: Boolean = false
)

class BatteryViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = BatteryRepository(app)

    private val _state = MutableStateFlow(
        UiState(latest = repo.latest(), history = repo.history(), shizuku = readShizukuStatus())
    )
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var pendingSyncAfterPermission = false

    private val binderReceived = Shizuku.OnBinderReceivedListener { refreshShizuku() }
    private val binderDead = Shizuku.OnBinderDeadListener { refreshShizuku() }
    private val permissionResult =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode != REQUEST_CODE) return@OnRequestPermissionResultListener
            refreshShizuku()
            val wanted = pendingSyncAfterPermission
            pendingSyncAfterPermission = false
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                if (wanted) runSync()
            } else {
                _events.tryEmit("Shizuku permission was denied.")
            }
        }

    init {
        // These only fire while the app is open. Removed in onCleared().
        Shizuku.addBinderReceivedListener(binderReceived)
        Shizuku.addBinderDeadListener(binderDead)
        Shizuku.addRequestPermissionResultListener(permissionResult)
    }

    override fun onCleared() {
        Shizuku.removeBinderReceivedListener(binderReceived)
        Shizuku.removeBinderDeadListener(binderDead)
        Shizuku.removeRequestPermissionResultListener(permissionResult)
    }

    fun refreshShizuku(): ShizukuStatus {
        val status = readShizukuStatus()
        _state.update { it.copy(shizuku = status) }
        return status
    }

    /** Called by the "Sync now" button. Shizuku is only touched here. */
    fun syncNow() {
        if (_state.value.syncing) return
        when (refreshShizuku()) {
            ShizukuStatus.Ready -> runSync()
            ShizukuStatus.NeedsPermission -> requestPermission()
            ShizukuStatus.NotInstalled ->
                _events.tryEmit("Shizuku isn't installed. Install it and start it, then tap Sync now.")
            ShizukuStatus.NotRunning ->
                _events.tryEmit("Shizuku isn't running. Start Shizuku, then tap Sync now.")
            ShizukuStatus.Unsupported ->
                _events.tryEmit("This Shizuku version is too old. Please update Shizuku.")
        }
    }

    private fun requestPermission() {
        try {
            if (Shizuku.shouldShowRequestPermissionRationale()) {
                _events.tryEmit("Permission was denied permanently. Allow Battery Health in Shizuku → Authorized apps.")
            } else {
                pendingSyncAfterPermission = true
                Shizuku.requestPermission(REQUEST_CODE)
            }
        } catch (t: Throwable) {
            _events.tryEmit("Couldn't ask Shizuku for permission.")
        }
    }

    private fun runSync() {
        _state.update { it.copy(syncing = true) }
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) { runCatching { collect() } }
            outcome.onSuccess { snapshot ->
                if (snapshot == null) {
                    _state.update { it.copy(syncing = false) }
                    _events.tryEmit("Couldn't read battery capacity on this device.")
                } else {
                    val history = repo.save(snapshot)
                    _state.update { it.copy(latest = snapshot, history = history, syncing = false) }
                    _events.tryEmit("Synced. You can close Shizuku now — results are saved.")
                }
            }.onFailure {
                _state.update { s -> s.copy(syncing = false) }
                refreshShizuku()
                _events.tryEmit("Sync failed: ${it.message ?: it.javaClass.simpleName}")
            }
        }
    }

    private fun collect(): BatterySnapshot? {
        val batterystats = ShizukuShell.exec(ShizukuShell.CMD_BATTERYSTATS)
        val battery = ShizukuShell.exec(ShizukuShell.CMD_BATTERY)
        val sysfs = ShizukuShell.exec(ShizukuShell.CMD_SYSFS)

        val parsed = BatteryParser.parse(batterystats, battery, sysfs)
        if (!parsed.hasUsefulData) return null

        return BatterySnapshot(
            timestamp = System.currentTimeMillis(),
            designMah = parsed.designMah,
            learnedMah = parsed.learnedMah,
            healthPercent = parsed.healthPercent,
            cycleCount = parsed.cycleCount,
            technology = parsed.technology ?: batteryTechnologyFallback(),
            source = parsed.source
        )
    }

    /** One-shot read of the sticky battery broadcast (no receiver is left registered). */
    private fun batteryTechnologyFallback(): String? {
        val intent: Intent? = getApplication<Application>()
            .registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.takeIf { it.isNotBlank() }
    }

    fun clearHistory() {
        repo.clearHistory()
        _state.update { it.copy(history = emptyList()) }
    }

    private fun readShizukuStatus(): ShizukuStatus = try {
        when {
            !Shizuku.pingBinder() ->
                if (isShizukuInstalled()) ShizukuStatus.NotRunning else ShizukuStatus.NotInstalled
            Shizuku.isPreV11() -> ShizukuStatus.Unsupported
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> ShizukuStatus.Ready
            else -> ShizukuStatus.NeedsPermission
        }
    } catch (t: Throwable) {
        ShizukuStatus.NotRunning
    }

    private fun isShizukuInstalled(): Boolean = try {
        getApplication<Application>().packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    private companion object {
        const val REQUEST_CODE = 1001
    }
}
