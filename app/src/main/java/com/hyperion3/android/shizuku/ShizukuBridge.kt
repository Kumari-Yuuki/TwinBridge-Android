package com.hyperion3.android.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.hyperion3.android.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku

data class ShizukuStatus(
    val installed: Boolean = false,
    val running: Boolean = false,
    val permissionGranted: Boolean = false,
    val serviceBound: Boolean = false,
    val uid: Int = -1,
    val summary: String = "未检测到 Shizuku",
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
            onLog("[Shizuku] 注入服务已连接 (UID=$uid, ready=$ok)")
            refreshStatus()
            onServiceBoundChanged(true)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            injector = null
            onLog("[Shizuku] 注入服务已断开")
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
            onLog("[Shizuku] 授权结果: ${if (granted) "已允许" else "已拒绝"}")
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
        val summary = when {
            !installed -> "未安装 Shizuku（建议安装后免 Root 激活触屏/手柄映射）"
            !running -> "Shizuku 未运行（请在 Shizuku App 内通过无线调试启动）"
            !granted -> "Shizuku 运行中，等待授权给本应用"
            !bound -> "已授权 Shizuku，正在绑定低延迟输入服务..."
            else -> "Shizuku 已激活并绑定输入注入服务 (UID=$uid)"
        }
        val s = ShizukuStatus(installed, running, granted, bound, uid, summary)
        _status.value = s
        return s
    }

    fun requestPermissionOrBind() {
        val s = refreshStatus()
        if (!s.running) {
            onLog("[Shizuku] 请先打开 Shizuku 并通过无线调试启动服务")
            return
        }
        if (!s.permissionGranted) {
            try {
                Shizuku.requestPermission(REQ_CODE)
            } catch (t: Throwable) {
                onLog("[Shizuku] 请求权限失败: ${t.message}")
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
            onLog("[Shizuku] 绑定 UserService 失败: ${t.message}")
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
