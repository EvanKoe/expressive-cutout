package com.ekoehler.expressivecutout.system

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku

/**
 * Manager apps that serve the Shizuku binder, in lookup order: upstream Shizuku, then the Shevery
 * fork. Both speak the same Shizuku-API protocol, so only the "is it installed" check differs.
 */
private val MANAGER_PACKAGES = listOf("moe.shizuku.privileged.api", "com.hamondev.shevery")

/** Log tag for shell commands that fail, which are reported rather than thrown. */
private const val TAG = "ShizukuState"

/** Arbitrary code echoed back to [Shizuku.OnRequestPermissionResultListener]. */
private const val PERMISSION_REQUEST_CODE = 4919

/**
 * Every state the Shizuku bridge can be in, ordered from least to most usable. Only [READY] means
 * privileged calls will actually go through.
 */
enum class ShizukuStatus {
    NOT_INSTALLED,
    NOT_RUNNING,
    PERMISSION_REQUIRED,
    READY,
}

/**
 * Tracks whether Shizuku is reachable and permitted, as a [StateFlow] the UI can collect.
 *
 * Shizuku is a process running as shell that lends its privileges to apps that ask. It has to be
 * started by hand after every reboot (wireless debugging or ADB), so this state changes underneath
 * us at any time — hence the binder listeners rather than a one-off check at startup.
 */
object ShizukuState {

    private val _status = MutableStateFlow(ShizukuStatus.NOT_INSTALLED)
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    private var appContext: Context? = null

    private val binderReceived = Shizuku.OnBinderReceivedListener { refresh() }
    private val binderDead = Shizuku.OnBinderDeadListener { refresh() }
    private val permissionResult =
        Shizuku.OnRequestPermissionResultListener { _, _ -> refresh() }

    /**
     * Registers the binder listeners and seeds the initial state. Safe to call once, from the app.
     *
     * There is deliberately no `stop()`: the [Application] owns this lifetime, and Android never
     * calls a reliable teardown on it, so the listeners live until the process dies and are
     * released with it.
     */
    fun start(context: Context) {
        appContext = context.applicationContext
        Shizuku.addBinderReceivedListenerSticky(binderReceived)
        Shizuku.addBinderDeadListener(binderDead)
        Shizuku.addRequestPermissionResultListener(permissionResult)
        refresh()
    }

    /** Re-reads the live state. Call after returning from Shizuku, since it may have been started. */
    fun refresh() {
        _status.value = currentStatus()
    }

    /**
     * Works out the live Shizuku status, distinguishing not-installed from installed-but-stopped
     * and from an old version whose handshake this app no longer speaks.
     */
    private fun currentStatus(): ShizukuStatus {
        val context = appContext ?: return ShizukuStatus.NOT_INSTALLED
        if (installedManagerPackage(context) == null) {
            return ShizukuStatus.NOT_INSTALLED
        }
        // pingBinder is the only honest "is it running" check — the grant can read fine while the
        // process is gone, exactly like the accessibility service after an app update.
        if (!runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
            return ShizukuStatus.NOT_RUNNING
        }
        // Pre-v11 Shizuku used a different, now-removed permission handshake; treat it as needing
        // attention rather than silently failing every privileged call.
        if (Shizuku.isPreV11()) {
            return ShizukuStatus.PERMISSION_REQUIRED
        }
        val granted = runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        return if (granted) ShizukuStatus.READY else ShizukuStatus.PERMISSION_REQUIRED
    }

    /** Asks Shizuku for access; the result arrives via the listener and updates [status]. */
    fun requestPermission() {
        runCatching { Shizuku.requestPermission(PERMISSION_REQUEST_CODE) }
    }

    /**
     * Runs [command] through `sh` as the shell user Shizuku lends us, blocking until it exits, and
     * reports whether it exited cleanly. Call off the main thread. Any failure to reach Shizuku
     * counts as a failed command.
     */
    fun runAsShell(command: String): Boolean = runCatching {
        startShell(command).waitFor() == 0
    }.getOrElse { error ->
        Log.w(TAG, "Shell command failed: $command", error)
        false
    }

    /**
     * Runs [command] like [runAsShell] but returns what it printed to stdout, or null when Shizuku
     * could not be reached. Call off the main thread. Only the command is logged, never the output.
     */
    fun runAsShellForOutput(command: String): String? = runCatching {
        val process = startShell(command)
        val output = process.inputStream.bufferedReader().use { it.readText() }
        process.waitFor()
        output
    }.getOrElse { error ->
        Log.w(TAG, "Shell command failed: $command", error)
        null
    }

    /**
     * Starts [command] under `sh` in the Shizuku shell process.
     *
     * ponytail: `Shizuku.newProcess` is private in API 13 and reached by reflection; move to a
     * Shizuku UserService if a release removes it.
     */
    private fun startShell(command: String): Process {
        val newProcess = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java,
        ).apply { isAccessible = true }
        return newProcess.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
    }

    /**
     * The package of the first installed Shizuku-compatible manager (Shizuku or Shevery), or null
     * when none is. Any lookup failure counts as absent.
     */
    fun installedManagerPackage(context: Context): String? = MANAGER_PACKAGES.firstOrNull { pkg ->
        runCatching { context.packageManager.getPackageInfo(pkg, 0) }.isSuccess
    }
}
