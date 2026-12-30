package com.hyperion3.android.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.hyperion3.android.BuildConfig
import com.hyperion3.android.i18n.AppLocaleHolder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku

enum class ShizukuState {
    NOT_INSTALLED,
    NOT_RUNNING,
    PERMISSION_REQUIRED,
    BINDING,
    BOUND,
}

data class ShizukuStatus(
    val installed: Boolean = false,
    val running: Boolean = false,
    val permissionGranted: Boolean = false,
    val serviceBound: Boolean = false,
    val uid: Int = -1,
    val summary: String = "未检测到 Shizuku",
    val state: ShizukuState = ShizukuState.NOT_INSTALLED,
)

class ShizukuBridge(
    private val context: Context,
    private val onLog: (String) -> Unit,
    private val onServiceBoundChanged: (Boolean) -> Unit = {},
) {
    companion object {
        private const val REQ_CODE = 5103
        private const val SHIZUKU_PKG = "moe.shizuku.privileged.api"
    }

    private val _status = MutableStateFlow(ShizukuStatus())
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    @Volatile
    private var injector: IInputInjector? = null
    private var listenersRegistered = false

    private val userServiceArgs = Shizuku.UserServiceArgs(
        ComponentName(context.packageName, InputInjectorService::class.java.name)
    )
        .daemon(false)
        .processNameSuffix("input_injector")
        .debuggable(BuildConfig.DEBUG)
        .version(BuildConfig.VERSION_CODE)

    private val userServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val stub = IInputInjector.Stub.asInterface(service)
            injector = stub
            val uid = try {
                stub?.uid ?: -1
            } catch (_: Throwable) {
                -1
            }
            val ok = try {
                stub?.ping() == true
            } catch (_: Throwable) {
                false
            }
            onLog(AppLocaleHolder.currentStrings().logShizukuConnected(uid, ok))
            refreshStatus()
            onServiceBoundChanged(true)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            injector = null
            onLog(AppLocaleHolder.currentStrings().logShizukuDisconnected)
            refreshStatus()
            onServiceBoundChanged(false)
        }
    }

    private val binderListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            bindService()
        }
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        injector = null
        refreshStatus()
        onServiceBoundChanged(false)
    }

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == REQ_CODE) {
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            onLog(AppLocaleHolder.currentStrings().logShizukuPermissionResult(granted))
            refreshStatus()
            if (granted) bindService()
        }
    }

    fun register() {
        if (!listenersRegistered) {
            Shizuku.addBinderReceivedListenerSticky(binderListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionListener)
            listenersRegistered = true
        }
        refreshStatus()
    }

    fun unregister() {
        if (listenersRegistered) {
            Shizuku.removeBinderReceivedListener(binderListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionListener)
            listenersRegistered = false
        }
        try {
            Shizuku.unbindUserService(userServiceArgs, userServiceConnection, true)
        } catch (_: Throwable) {
        }
        injector = null
    }

    fun isInstalled(): Boolean {
        return try {
            context.packageManager.getPackageInfo(SHIZUKU_PKG, 0)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun refreshStatus(): ShizukuStatus {
        val installed = isInstalled()
        val running = try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }
        val granted = running && try {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
        val bound = injector != null
        val uid = if (bound) {
            try {
                injector?.uid ?: -1
            } catch (_: Throwable) {
                -1
            }
        } else {
            -1
        }
        val state = when {
            !installed -> ShizukuState.NOT_INSTALLED
            !running -> ShizukuState.NOT_RUNNING
            !granted -> ShizukuState.PERMISSION_REQUIRED
            !bound -> ShizukuState.BINDING
            else -> ShizukuState.BOUND
        }
        val base = ShizukuStatus(installed, running, granted, bound, uid, "", state)
        val s = base.copy(summary = AppLocaleHolder.currentStrings().shizukuSummary(base))
        _status.value = s
        return s
    }

    fun requestPermissionOrBind() {
        val s = refreshStatus()
        if (!s.running) {
            onLog(AppLocaleHolder.currentStrings().logShizukuStartFirst)
            return
        }
        if (!s.permissionGranted) {
            try {
                Shizuku.requestPermission(REQ_CODE)
            } catch (t: Throwable) {
                onLog(AppLocaleHolder.currentStrings().logShizukuRequestFailed(t.message))
            }
        } else if (!s.serviceBound) {
            bindService()
        }
    }

    fun bindService() {
        try {
            if (!Shizuku.pingBinder()) return
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return
            Shizuku.bindUserService(userServiceArgs, userServiceConnection)
        } catch (t: Throwable) {
            onLog(AppLocaleHolder.currentStrings().logShizukuBindFailed(t.message))
        }
    }

    fun currentInjector(): IInputInjector? = injector

    fun launchShizukuApp(): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PKG) ?: return false
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return true
    }
}
