package com.hyperion3.android.service

import android.content.Context
import android.os.SystemClock
import android.view.WindowManager
import com.hyperion3.android.ble.SplitBleManager
import com.hyperion3.android.data.AppConfigStore
import com.hyperion3.android.i18n.AppLocaleHolder
import com.hyperion3.android.model.AppConfig
import com.hyperion3.android.model.AppLanguage
import com.hyperion3.android.model.BridgeUiState
import com.hyperion3.android.model.LiveTelemetryState
import com.hyperion3.android.model.OutputMode
import com.hyperion3.android.model.SideTelemetry
import com.hyperion3.android.output.DsuUdpServer
import com.hyperion3.android.output.GamepadKeyEngine
import com.hyperion3.android.output.OutputRouter
import com.hyperion3.android.output.TouchMappingEngine
import com.hyperion3.android.output.TouchProfile
import com.hyperion3.android.output.TouchProfileStore
import com.hyperion3.android.overlay.OverlayEditorController
import com.hyperion3.android.protocol.ParsedSideFrame
import com.hyperion3.android.protocol.StickCalibrator
import com.hyperion3.android.shizuku.ShizukuBridge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Central application repository coordinating BLE input, Shizuku privileged injection,
 * virtual gamepad output routing, DSU motion streaming, config persistence, and UI state.
 * High-frequency telemetry (60Hz / 16ms) is exposed via a dedicated [telemetry] flow so
 * chrome and non-test screens avoid unnecessary recompositions.
 */
class BridgeRepository private constructor(private val appContext: Context) {
    private val configStore = AppConfigStore(appContext)
    private val profileStore = TouchProfileStore(appContext)
    private var profiles: MutableMap<String, TouchProfile> = profileStore.loadAll()

    private val stateLock = Any()
    private val calibrator = StickCalibrator()
    private val logBuffer = ArrayDeque<String>(MAX_LOG_ENTRIES)
    private val timeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

    private val _state = MutableStateFlow(BridgeUiState(config = configStore.load()))
    val state: StateFlow<BridgeUiState> = _state.asStateFlow()

    private val _telemetry = MutableStateFlow(LiveTelemetryState())
    val telemetry: StateFlow<LiveTelemetryState> = _telemetry.asStateFlow()

    private var leftState = SideTelemetry()
    private var rightState = SideTelemetry()
    private var cachedLogs: List<String> = emptyList()
    private var lastTelemetryPushMs = 0L
    private var lastSlowSyncMs = 0L
    private var cachedScreenW = 0
    private var cachedScreenH = 0
    private var lastScreenBoundsAtMs = 0L

    val shizuku = ShizukuBridge(appContext, ::appendLog) { bound ->
        if (bound) {
            ensureVirtualGamepadSynced()
        } else {
            publishUiSnapshot(force = true, refreshShizuku = true)
        }
    }

    private val dsu = DsuUdpServer(onLog = ::appendLog)

    private val touchEngine = TouchMappingEngine { action, count, ids, xs, ys ->
        shizuku.currentInjector()?.let { inj ->
            runCatching { inj.injectTouch(action, count, ids, xs, ys) }
        }
    }

    private val gamepadEngine = GamepadKeyEngine(
        injectKey = { action, keyCode, src ->
            shizuku.currentInjector()?.let { inj ->
                runCatching { inj.injectKey(action, keyCode, src) }
            }
        },
        injectJoystick = { lx, ly, rx, ry, lt, rt, hatX, hatY ->
            shizuku.currentInjector()?.let { inj ->
                runCatching { inj.injectJoystick(lx, ly, rx, ry, lt, rt, hatX, hatY) }
            }
        },
    )

    val bleManager = SplitBleManager(
        context = appContext,
        onFrame = ::handleFrame,
        onStatusChanged = ::handleBleStatus,
        onLog = ::appendLog,
    )

    private val outputRouter = OutputRouter(
        touchEngine = touchEngine,
        gamepadEngine = gamepadEngine,
        screenBoundsProvider = {
            val now = SystemClock.elapsedRealtime()
            if (cachedScreenW <= 0 || cachedScreenH <= 0 || now - lastScreenBoundsAtMs >= SCREEN_BOUNDS_TTL_MS) {
                val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                val b = wm.currentWindowMetrics.bounds
                cachedScreenW = b.width()
                cachedScreenH = b.height()
                lastScreenBoundsAtMs = now
            }
            cachedScreenW to cachedScreenH
        },
        profileProvider = { id -> profiles[id] ?: profiles.values.first() },
        uhidActiveProvider = {
            runCatching { shizuku.currentInjector()?.isVirtualGamepadActive == true }.getOrDefault(false)
        },
        uhidUpdate = { packed ->
            shizuku.currentInjector()?.let { inj ->
                runCatching {
                    inj.updateVirtualGamepad(
                        packed.hidButtons,
                        packed.selectPressed,
                        packed.lx,
                        packed.ly,
                        packed.rx,
                        packed.ry,
                        packed.lt,
                        packed.rt,
                        packed.hatCode,
                    )
                }
            }
        },
        uhidStop = {
            shizuku.currentInjector()?.let { inj ->
                runCatching { inj.stopVirtualGamepad() }
            }
        },
        rumblePoll = {
            runCatching { shizuku.currentInjector()?.pollRumble() ?: -1 }.getOrDefault(-1)
        },
        rumbleSend = { side, frame17 ->
            bleManager.sendRumbleFrame(side, frame17)
        },
        dsuPublish = { connected, buttons, lx, ly, rx, ry, imu, batteryPct, charging, timestampUs ->
            if (dsu.isRunning()) {
                dsu.publishState(
                    connected = connected,
                    buttons = buttons,
                    lx = lx,
                    ly = ly,
                    rx = rx,
                    ry = ry,
                    imu = imu,
                    batteryPct = batteryPct,
                    charging = charging,
                    timestampUs = timestampUs,
                )
            }
        },
        uhidDispatch = { packed, pollRumble ->
            val inj = shizuku.currentInjector() ?: return@OutputRouter -2
            runCatching {
                inj.updateVirtualGamepadAndPollRumble(
                    packed.hidButtons,
                    packed.selectPressed,
                    packed.lx,
                    packed.ly,
                    packed.rx,
                    packed.ry,
                    packed.lt,
                    packed.rt,
                    packed.hatCode,
                    pollRumble,
                )
            }.getOrDefault(-2)
        },
    )

    private val overlayEditor = OverlayEditorController(
        context = appContext,
        onSaveProfile = { updated ->
            profiles[updated.id] = updated
            profileStore.saveAll(profiles)
            appendLog("${AppLocaleHolder.currentStrings().logOverlaySavedPrefix}${AppLocaleHolder.currentStrings().profileName(updated.id, updated.name)}")
            updateConfig { copy(activeProfileId = updated.id) }
        },
        onCyclePreset = {
            val keys = profiles.keys.toList()
            val curIdx = keys.indexOf(_state.value.config.activeProfileId)
            val nextId = keys[(curIdx + 1) % keys.size]
            updateConfig { copy(activeProfileId = nextId) }
            profiles[nextId]!!
        },
        onEditorClosed = {
            publishUiSnapshot(force = true, overlayEditing = false)
        },
    )

    init {
        val cfg = _state.value.config
        val osLang = AppLocaleHolder.readSystemPerAppLocale(appContext)
        val effectiveCfg = when {
            osLang != null && osLang != AppLanguage.SYSTEM && osLang != cfg.appLanguage -> {
                val updated = cfg.copy(appLanguage = osLang)
                configStore.save(updated)
                updated
            }
            osLang == AppLanguage.SYSTEM && cfg.appLanguage != AppLanguage.SYSTEM -> {
                AppLocaleHolder.syncSystemPerAppLocale(appContext, cfg.appLanguage)
                cfg
            }
            else -> cfg
        }
        AppLocaleHolder.currentLanguage = effectiveCfg.appLanguage
        if (effectiveCfg !== cfg) {
            _state.update { it.copy(config = effectiveCfg) }
        }
        applyCalibrationConfig(effectiveCfg)
        shizuku.register()
        appendLog(AppLocaleHolder.currentStrings().logRepoReady)
    }

    private fun applyCalibrationConfig(cfg: AppConfig) {
        synchronized(stateLock) {
            calibrator.physTravel = cfg.physTravel
            calibrator.deadzone = cfg.deadzone
            calibrator.gamma = cfg.responseCurve
        }
    }

    fun updateConfig(transform: AppConfig.() -> AppConfig) {
        val prev = _state.value.config
        val next = AppConfigStore.sanitize(prev.transform())
        val modeChanged = next.outputMode != prev.outputMode
        val langChanged = next.appLanguage != prev.appLanguage
        if (langChanged) {
            AppLocaleHolder.currentLanguage = next.appLanguage
            AppLocaleHolder.syncSystemPerAppLocale(appContext, next.appLanguage)
            shizuku.refreshStatus()
        }
        configStore.save(next)
        applyCalibrationConfig(next)
        if (modeChanged) {
            outputRouter.onModeChanged(next.outputMode)
        }

        if (_state.value.serviceRunning) {
            if (next.dsuEnabled && !dsu.isRunning()) dsu.start()
            else if (!next.dsuEnabled && dsu.isRunning()) dsu.stop()
            if (modeChanged) {
                ensureVirtualGamepadSynced(next)
            }
        }
        publishUiSnapshot(force = true, nextConfig = next)
    }

    private fun ensureVirtualGamepadSynced(cfg: AppConfig = _state.value.config) {
        val inj = shizuku.currentInjector() ?: return
        val wantGamepad = _state.value.serviceRunning && cfg.outputMode == OutputMode.SHIZUKU_GAMEPAD
        try {
            if (wantGamepad) {
                if (!inj.isVirtualGamepadActive) {
                    val ok = inj.startVirtualGamepad()
                    if (ok) {
                        appendLog(AppLocaleHolder.currentStrings().logUhidCreated)
                    } else {
                        appendLog("${AppLocaleHolder.currentStrings().logUhidFailedPrefix}${inj.lastError}")
                    }
                }
            } else if (inj.isVirtualGamepadActive) {
                inj.stopVirtualGamepad()
                appendLog(AppLocaleHolder.currentStrings().logUhidStopped)
            }
        } catch (t: Throwable) {
            appendLog("${AppLocaleHolder.currentStrings().logUhidSyncFailedPrefix}${t.message}")
        }
        publishUiSnapshot(force = true, nextConfig = cfg)
    }

    fun allProfiles(): List<TouchProfile> = profiles.values.toList()

    fun startBridge() {
        val cfg = _state.value.config
        if (cfg.dsuEnabled) dsu.start()
        val sz = shizuku.refreshStatus()
        if (sz.permissionGranted) shizuku.bindService()
        bleManager.start()
        publishUiSnapshot(force = true, serviceRunning = true, refreshShizuku = true)
        ensureVirtualGamepadSynced(cfg)
    }

    fun stopBridge() {
        outputRouter.resetAll(stopVirtualGamepad = true)
        bleManager.stop()
        dsu.stop()
        publishUiSnapshot(force = true, serviceRunning = false, refreshShizuku = true)
    }

    fun refreshSystemStatus() {
        publishUiSnapshot(force = true, refreshShizuku = true)
    }

    /**
     * Pulls Android 13+ per-app locale changes made in System Settings into app state
     * without writing back to [android.app.LocaleManager].
     */
    fun syncLanguageFromSystemSettings() {
        val osLang = AppLocaleHolder.readSystemPerAppLocale(appContext) ?: return
        val prev = _state.value.config
        if (osLang == prev.appLanguage) return
        val next = AppConfigStore.sanitize(prev.copy(appLanguage = osLang))
        AppLocaleHolder.currentLanguage = next.appLanguage
        configStore.save(next)
        shizuku.refreshStatus()
        publishUiSnapshot(force = true, nextConfig = next)
    }

    fun clearLogs() {
        synchronized(logBuffer) {
            logBuffer.clear()
            cachedLogs = emptyList()
        }
        publishUiSnapshot(force = true)
    }

    fun recalibrateSticks() {
        synchronized(stateLock) {
            calibrator.resetAll()
        }
        appendLog(AppLocaleHolder.currentStrings().logRecalibrated)
    }

    fun sendRumbleTest(kind: String) {
        if (!_state.value.config.enableRumble) {
            appendLog(AppLocaleHolder.currentStrings().logRumbleEnableFirst)
            return
        }
        bleManager.sendRumbleTest(kind)
    }

    fun toggleOverlayEditor(): Boolean {
        if (overlayEditor.isShowing()) {
            overlayEditor.dismiss()
            return true
        }
        val active = profiles[_state.value.config.activeProfileId] ?: profiles.values.first()
        val ok = overlayEditor.show(active)
        if (ok) {
            publishUiSnapshot(force = true, overlayEditing = true)
        } else {
            appendLog(AppLocaleHolder.currentStrings().logOverlayGrantFirst)
        }
        return ok
    }

    fun appendLog(msg: String) {
        val line = "[${LocalTime.now().format(timeFmt)}] ${msg.trim()}"
        synchronized(logBuffer) {
            if (logBuffer.size >= MAX_LOG_ENTRIES) logBuffer.removeFirst()
            logBuffer.addLast(line)
            cachedLogs = logBuffer.toList()
        }
        publishUiSnapshot(force = true)
    }

    private fun handleBleStatus(
        side: String,
        connected: Boolean,
        connecting: Boolean,
        address: String,
        protocolLabel: String,
        hz: Float,
        battery: Int,
        charging: Boolean,
    ) {
        val snapLeft: SideTelemetry
        val snapRight: SideTelemetry
        val needReleaseDispatch: Boolean
        synchronized(stateLock) {
            if (side == "L") {
                leftState = leftState.copy(
                    connected = connected,
                    connecting = connecting,
                    address = address,
                    protocolLabel = protocolLabel,
                    hz = hz,
                    batteryPct = battery,
                    charging = charging,
                    rawX = if (connected) leftState.rawX else 2048,
                    rawY = if (connected) leftState.rawY else 2048,
                    outX = if (connected) leftState.outX else 0f,
                    outY = if (connected) leftState.outY else 0f,
                    buttons = if (connected) leftState.buttons else 0,
                    hasImu = if (connected) leftState.hasImu else false,
                )
            } else {
                rightState = rightState.copy(
                    connected = connected,
                    connecting = connecting,
                    address = address,
                    protocolLabel = protocolLabel,
                    hz = hz,
                    batteryPct = battery,
                    charging = charging,
                    rawX = if (connected) rightState.rawX else 2048,
                    rawY = if (connected) rightState.rawY else 2048,
                    outX = if (connected) rightState.outX else 0f,
                    outY = if (connected) rightState.outY else 0f,
                    buttons = if (connected) rightState.buttons else 0,
                    hasImu = if (connected) rightState.hasImu else false,
                )
            }
            if (!connected) {
                calibrator.resetSide(side)
            }
            snapLeft = leftState
            snapRight = rightState
            needReleaseDispatch = !connected
        }
        if (needReleaseDispatch) {
            if (!snapLeft.connected && !snapRight.connected) {
                outputRouter.resetAll(stopVirtualGamepad = false)
            } else {
                // Immediately flush merged state so buttons held on the disconnected side are released
                val imuSrc = if (snapRight.connected && (snapRight.hasImu || !snapLeft.hasImu)) snapRight.imu else snapLeft.imu
                val bat = if (snapRight.batteryPct >= 0) snapRight.batteryPct else snapLeft.batteryPct
                outputRouter.dispatch(
                    config = _state.value.config,
                    anyConnected = true,
                    buttons = snapLeft.buttons or snapRight.buttons,
                    lx = if (snapLeft.connected) snapLeft.outX else 0f,
                    ly = if (snapLeft.connected) snapLeft.outY else 0f,
                    rx = if (snapRight.connected) snapRight.outX else 0f,
                    ry = if (snapRight.connected) snapRight.outY else 0f,
                    imu = imuSrc,
                    batteryPct = bat,
                    charging = snapRight.charging || snapLeft.charging,
                    timestampUs = SystemClock.elapsedRealtimeNanos() / 1000L,
                )
            }
        }
        if (_telemetry.subscriptionCount.value > 0) {
            _telemetry.value = LiveTelemetryState(left = snapLeft, right = snapRight)
        }
        publishUiSnapshot(force = true)
    }

    private fun handleFrame(frame: ParsedSideFrame) {
        val snapLeft: SideTelemetry
        val snapRight: SideTelemetry
        var statusChanged = false
        val pushTelemetry: Boolean
        val checkSlowSync: Boolean
        val now = SystemClock.elapsedRealtime()
        synchronized(stateLock) {
            val (ox, oy) = calibrator.normalize(frame.side, frame.rawX, frame.rawY)
            if (frame.side == "L") {
                val nextBat = if (frame.batteryPct >= 0) frame.batteryPct else leftState.batteryPct
                if (nextBat != leftState.batteryPct || frame.charging != leftState.charging || !leftState.connected) {
                    statusChanged = true
                }
                leftState = leftState.copy(
                    connected = true,
                    rawX = frame.rawX,
                    rawY = frame.rawY,
                    outX = ox,
                    outY = oy,
                    buttons = frame.buttons,
                    imu = if (frame.hasImu) frame.imuRaw else leftState.imu,
                    hasImu = leftState.hasImu || frame.hasImu,
                    batteryPct = nextBat,
                    charging = frame.charging,
                )
            } else {
                val nextBat = if (frame.batteryPct >= 0) frame.batteryPct else rightState.batteryPct
                if (nextBat != rightState.batteryPct || frame.charging != rightState.charging || !rightState.connected) {
                    statusChanged = true
                }
                rightState = rightState.copy(
                    connected = true,
                    rawX = frame.rawX,
                    rawY = frame.rawY,
                    outX = ox,
                    outY = oy,
                    buttons = frame.buttons,
                    imu = if (frame.hasImu) frame.imuRaw else rightState.imu,
                    hasImu = rightState.hasImu || frame.hasImu,
                    batteryPct = nextBat,
                    charging = frame.charging,
                )
            }
            snapLeft = leftState
            snapRight = rightState
            pushTelemetry = now - lastTelemetryPushMs >= TELEMETRY_INTERVAL_MS
            if (pushTelemetry) lastTelemetryPushMs = now
            checkSlowSync = !statusChanged && now - lastSlowSyncMs >= SLOW_SYNC_INTERVAL_MS
            if (checkSlowSync) lastSlowSyncMs = now
        }

        val imuSrc = if (snapRight.connected && (snapRight.hasImu || !snapLeft.hasImu)) {
            snapRight.imu
        } else {
            snapLeft.imu
        }
        val bat = if (snapRight.batteryPct >= 0) snapRight.batteryPct else snapLeft.batteryPct
        outputRouter.dispatch(
            config = _state.value.config,
            anyConnected = snapLeft.connected || snapRight.connected,
            buttons = snapLeft.buttons or snapRight.buttons,
            lx = if (snapLeft.connected) snapLeft.outX else 0f,
            ly = if (snapLeft.connected) snapLeft.outY else 0f,
            rx = if (snapRight.connected) snapRight.outX else 0f,
            ry = if (snapRight.connected) snapRight.outY else 0f,
            imu = imuSrc,
            batteryPct = bat,
            charging = snapRight.charging || snapLeft.charging,
            timestampUs = SystemClock.elapsedRealtimeNanos() / 1000L,
        )

        if (pushTelemetry && _telemetry.subscriptionCount.value > 0) {
            _telemetry.value = LiveTelemetryState(left = snapLeft, right = snapRight)
        }
        if (statusChanged || (checkSlowSync && dsu.isRunning() && dsu.subscriberCount() != _state.value.dsuSubscribers)) {
            publishUiSnapshot(force = false)
        }
    }

    private fun publishUiSnapshot(
        force: Boolean,
        nextConfig: AppConfig? = null,
        serviceRunning: Boolean? = null,
        overlayEditing: Boolean? = null,
        refreshShizuku: Boolean = false,
    ) {
        val shizukuSnap = if (refreshShizuku) shizuku.refreshStatus() else shizuku.status.value
        val uhidActive = runCatching { shizuku.currentInjector()?.isVirtualGamepadActive == true }.getOrDefault(false)
        val dsuSubs = if (dsu.isRunning()) dsu.subscriberCount() else 0
        val running = serviceRunning ?: bleManager.isRunning()
        val overlay = overlayEditing ?: overlayEditor.isShowing()
        val snapLeft: SideTelemetry
        val snapRight: SideTelemetry
        synchronized(stateLock) {
            snapLeft = leftState
            snapRight = rightState
        }
        val logsSnap = synchronized(logBuffer) { cachedLogs }

        _state.update { cur ->
            val cfg = nextConfig ?: cur.config
            val profileName = profiles[cfg.activeProfileId]?.name ?: cur.activeProfileName
            val nextLeftSummary = cur.left.copy(
                connected = snapLeft.connected,
                connecting = snapLeft.connecting,
                address = snapLeft.address,
                protocolLabel = snapLeft.protocolLabel,
                hz = snapLeft.hz,
                batteryPct = snapLeft.batteryPct,
                charging = snapLeft.charging,
                hasImu = snapLeft.hasImu,
            )
            val nextRightSummary = cur.right.copy(
                connected = snapRight.connected,
                connecting = snapRight.connecting,
                address = snapRight.address,
                protocolLabel = snapRight.protocolLabel,
                hz = snapRight.hz,
                batteryPct = snapRight.batteryPct,
                charging = snapRight.charging,
                hasImu = snapRight.hasImu,
            )
            if (!force && cur.left == nextLeftSummary && cur.right == nextRightSummary && cur.dsuSubscribers == dsuSubs) {
                return@update cur
            }
            cur.copy(
                serviceRunning = running,
                virtualGamepadActive = uhidActive,
                overlayEditing = overlay,
                dsuSubscribers = dsuSubs,
                shizuku = shizukuSnap,
                left = nextLeftSummary,
                right = nextRightSummary,
                config = cfg,
                activeProfileName = profileName,
                logs = logsSnap,
            )
        }
    }

    companion object {
        private const val MAX_LOG_ENTRIES = 120
        private const val TELEMETRY_INTERVAL_MS = 16L
        private const val SLOW_SYNC_INTERVAL_MS = 1000L
        private const val SCREEN_BOUNDS_TTL_MS = 500L

        @Volatile
        private var instance: BridgeRepository? = null

        fun get(context: Context): BridgeRepository {
            return instance ?: synchronized(this) {
                instance ?: BridgeRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
