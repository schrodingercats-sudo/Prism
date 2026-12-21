package com.example.monitor

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.SystemClock
import com.example.model.MetricResult
import com.example.model.NetworkSamplePoint
import com.example.model.NetworkSnapshot

class NetworkMonitor(
    private val context: Context,
    private val rxBytesProvider: () -> Long = { TrafficStats.getTotalRxBytes() },
    private val txBytesProvider: () -> Long = { TrafficStats.getTotalTxBytes() },
    private val elapsedRealtimeProvider: () -> Long = { SystemClock.elapsedRealtime() },
    private val wallClockProvider: () -> Long = { System.currentTimeMillis() }
) {
    private val lock = Any()
    private var lastRxBytes: Long? = null
    private var lastTxBytes: Long? = null
    private var lastElapsedMs: Long? = null
    private val rollingHistory = ArrayDeque<NetworkSamplePoint>()

    companion object {
        private const val MAX_HISTORY_POINTS = 48
        private const val MIN_ELAPSED_MS = 250L
        private const val STALE_THRESHOLD_MS = 30_000L
    }

    fun seedHistory(points: List<NetworkSamplePoint>) {
        synchronized(lock) {
            if (rollingHistory.isEmpty() && points.isNotEmpty()) {
                points.takeLast(MAX_HISTORY_POINTS).forEach { rollingHistory.addLast(it) }
            }
        }
    }

    fun sample(): NetworkSnapshot {
        val now = wallClockProvider()
        val elapsedNow = elapsedRealtimeProvider()

        val (connTypeResult, isConnected, isMeteredResult) = inspectConnectivity(now)

        val rxTotal = rxBytesProvider()
        val txTotal = txBytesProvider()
        val trafficSource = "TrafficStats"

        val rxUnsupported = rxTotal == TrafficStats.UNSUPPORTED.toLong() || rxTotal < 0L
        val txUnsupported = txTotal == TrafficStats.UNSUPPORTED.toLong() || txTotal < 0L

        val totalRxResult = if (!rxUnsupported) {
            MetricResult.available(rxTotal, "B", trafficSource, now)
        } else {
            MetricResult.unsupported(trafficSource, "Device does not expose total RX traffic counters.", now)
        }

        val totalTxResult = if (!txUnsupported) {
            MetricResult.available(txTotal, "B", trafficSource, now)
        } else {
            MetricResult.unsupported(trafficSource, "Device does not expose total TX traffic counters.", now)
        }

        var downloadResult: MetricResult<Float>
        var uploadResult: MetricResult<Float>
        var historySnapshot: List<NetworkSamplePoint>

        synchronized(lock) {
            if (rxUnsupported || txUnsupported) {
                downloadResult = MetricResult.unsupported(trafficSource, "TrafficStats counters unsupported.", now)
                uploadResult = MetricResult.unsupported(trafficSource, "TrafficStats counters unsupported.", now)
                lastRxBytes = null
                lastTxBytes = null
                lastElapsedMs = null
            } else {
                val prevRx = lastRxBytes
                val prevTx = lastTxBytes
                val prevElapsed = lastElapsedMs

                lastRxBytes = rxTotal
                lastTxBytes = txTotal
                lastElapsedMs = elapsedNow

                if (prevRx == null || prevTx == null || prevElapsed == null) {
                    downloadResult = MetricResult.loading("$trafficSource (awaiting baseline delta)")
                    uploadResult = MetricResult.loading("$trafficSource (awaiting baseline delta)")
                } else {
                    val dtMs = elapsedNow - prevElapsed
                    val dRx = rxTotal - prevRx
                    val dTx = txTotal - prevTx

                    when {
                        dtMs < MIN_ELAPSED_MS -> {
                            val latest = rollingHistory.lastOrNull()
                            if (latest != null) {
                                downloadResult = MetricResult.available(latest.downloadBytesPerSec, "B/s", trafficSource, latest.timestampMillis)
                                uploadResult = MetricResult.available(latest.uploadBytesPerSec, "B/s", trafficSource, latest.timestampMillis)
                            } else {
                                downloadResult = MetricResult.loading(trafficSource)
                                uploadResult = MetricResult.loading(trafficSource)
                            }
                        }
                        dRx < 0L || dTx < 0L -> {
                            // Counter reset or interface rollover — discard invalid negative delta
                            downloadResult = MetricResult.unavailable(
                                trafficSource,
                                "Byte counter reset detected; re-establishing baseline.",
                                now
                            )
                            uploadResult = MetricResult.unavailable(
                                trafficSource,
                                "Byte counter reset detected; re-establishing baseline.",
                                now
                            )
                        }
                        else -> {
                            val seconds = dtMs / 1000.0
                            val downBps = (dRx / seconds).toFloat().coerceAtLeast(0f)
                            val upBps = (dTx / seconds).toFloat().coerceAtLeast(0f)

                            val point = NetworkSamplePoint(now, downBps, upBps)
                            rollingHistory.addLast(point)
                            while (rollingHistory.size > MAX_HISTORY_POINTS) {
                                rollingHistory.removeFirst()
                            }

                            val isStaleWindow = dtMs > STALE_THRESHOLD_MS
                            if (isStaleWindow) {
                                downloadResult = MetricResult.stale(
                                    downBps,
                                    "B/s",
                                    trafficSource,
                                    now,
                                    "Averaged over ${dtMs / 1000}s gap."
                                )
                                uploadResult = MetricResult.stale(
                                    upBps,
                                    "B/s",
                                    trafficSource,
                                    now,
                                    "Averaged over ${dtMs / 1000}s gap."
                                )
                            } else {
                                downloadResult = MetricResult.available(downBps, "B/s", trafficSource, now)
                                uploadResult = MetricResult.available(upBps, "B/s", trafficSource, now)
                            }
                        }
                    }
                }
            }
            historySnapshot = rollingHistory.toList()
        }

        return NetworkSnapshot(
            connectionType = connTypeResult,
            isConnected = isConnected,
            isMetered = isMeteredResult,
            downloadBytesPerSec = downloadResult,
            uploadBytesPerSec = uploadResult,
            totalRxSinceBootBytes = totalRxResult,
            totalTxSinceBootBytes = totalTxResult,
            sampleTimestampMillis = now,
            history = historySnapshot
        )
    }

    private fun inspectConnectivity(now: Long): Triple<MetricResult<String>, Boolean, MetricResult<Boolean>> {
        val source = "ConnectivityManager"
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return Triple(
                    MetricResult.unavailable(source, "ConnectivityManager unavailable.", now),
                    false,
                    MetricResult.unavailable(source, null, now)
                )

            val active = cm.activeNetwork
            val caps = if (active != null) cm.getNetworkCapabilities(active) else null
            if (caps == null) {
                return Triple(
                    MetricResult.available("Disconnected", "", source, now),
                    false,
                    MetricResult.unavailable(source, "No active network.", now)
                )
            }

            val transports = buildList {
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) add("Wi-Fi")
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) add("Cellular")
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) add("Ethernet")
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH)) add("Bluetooth")
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) add("VPN")
            }

            val label = if (transports.isEmpty()) "Connected" else transports.joinToString(" + ")
            val metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)

            Triple(
                MetricResult.available(label, "", source, now),
                true,
                MetricResult.available(metered, "", source, now)
            )
        } catch (_: SecurityException) {
            Triple(
                MetricResult.permissionDenied(source, "ACCESS_NETWORK_STATE permission denied.", now),
                false,
                MetricResult.permissionDenied(source, null, now)
            )
        } catch (t: Throwable) {
            Triple(
                MetricResult.error(source, t.message, now),
                false,
                MetricResult.error(source, t.message, now)
            )
        }
    }
}
