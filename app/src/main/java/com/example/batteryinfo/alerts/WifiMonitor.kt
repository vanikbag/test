package com.example.batteryinfo.alerts

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.batteryinfo.data.AppSettings
import java.net.HttpURLConnection
import java.net.URL

/**
 * Фоновый монитор сети: ConnectivityManager.NetworkCallback + периодический
 * ping до 1.1.1.1 / 8.8.8.8. Уведомляет только при смене состояния
 * (был интернет → пропал и наоборот).
 */
object WifiMonitor {
    private val lock = Any()

    @Volatile
    private var running = false
    private var appContext: Context? = null
    private var callback: ConnectivityManager.NetworkCallback? = null
    private var thread: Thread? = null
    private var lastOnline: Boolean? = null

    fun start(context: Context) {
        val app = context.applicationContext
        synchronized(lock) {
            if (running) return
            val manager = app.getSystemService(ConnectivityManager::class.java) ?: return
            NotificationHelper.createChannel(app)
            running = true
            appContext = app
            lastOnline = null

            val networkCallback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    checkAsync(app)
                }

                override fun onLost(network: Network) {
                    checkAsync(app)
                }
            }
            callback = networkCallback
            try {
                val request = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                manager.registerNetworkCallback(request, networkCallback)
            } catch (_: Exception) {
            }

            thread = Thread { loop(app) }.also {
                it.isDaemon = true
                it.start()
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            if (!running) return
            running = false
            thread?.interrupt()
            thread = null
            val manager = appContext?.getSystemService(ConnectivityManager::class.java)
            callback?.let {
                try {
                    manager?.unregisterNetworkCallback(it)
                } catch (_: Exception) {
                }
            }
            callback = null
            appContext = null
            lastOnline = null
        }
    }

    private fun loop(context: Context) {
        while (running) {
            check(context)
            val interval = AppSettings.wifiPingIntervalMin(context) * 60_000L
            try {
                Thread.sleep(interval)
            } catch (_: InterruptedException) {
                break
            }
        }
    }

    private fun checkAsync(context: Context) {
        Thread { check(context) }.also { it.isDaemon = true }.start()
    }

    private fun check(context: Context) {
        val online = ping()
        synchronized(lock) {
            val previous = lastOnline
            lastOnline = online
            if (previous != null && previous != online) {
                NotificationHelper.notifyWifi(context, online)
            }
        }
    }

    /** true, если хотя бы один из адресов ответил за 3 секунды. */
    private fun ping(): Boolean {
        for (address in ADDRESSES) {
            var connection: HttpURLConnection? = null
            try {
                connection = URL(address).openConnection() as HttpURLConnection
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                connection.instanceFollowRedirects = false
                connection.requestMethod = "HEAD"
                connection.responseCode
                return true
            } catch (_: Exception) {
            } finally {
                connection?.disconnect()
            }
        }
        return false
    }

    private const val TIMEOUT_MS = 3000
    private val ADDRESSES = listOf("https://1.1.1.1/", "https://8.8.8.8/")
}
