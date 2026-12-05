package com.example.core.voice

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.PowerManager

/**
 * Pure, deterministic adaptive bitrate selector that balances voice fidelity,
 * local network stability, and battery longevity during extended tabletop sessions.
 *
 * Includes upgrade hysteresis so rapid jitter spikes do not cause tier oscillation.
 */
object WalkieBitrateSelector {

    private const val BATTERY_CRITICAL_PERCENT = 15
    private const val BATTERY_MODERATE_PERCENT = 30
    private const val BANDWIDTH_LOW_KBPS = 1_500
    private const val BANDWIDTH_MODERATE_KBPS = 6_000
    private const val RTT_HIGH_MS = 180
    private const val RTT_MEDIUM_MS = 75
    private const val RTT_HIGH_ONLINE_MS = 1_600
    private const val RTT_MEDIUM_ONLINE_MS = 700
    private const val RTT_UPGRADE_TO_HIGH_MS = 55
    private const val RTT_UPGRADE_TO_MEDIUM_MS = 135

    fun select(
        telemetry: WalkieDeviceTelemetry,
        health: WalkieConnectionHealth,
        peerCount: Int,
        currentProfile: WalkieBitrateProfile,
        isOnline: Boolean = false,
    ): WalkieAdaptiveBitrateState {
        val rtt = health.latencyMs
        val bw = telemetry.linkBandwidthKbps
        val lowBattery = !telemetry.isCharging && telemetry.batteryPercent <= BATTERY_CRITICAL_PERCENT
        val moderateBattery = !telemetry.isCharging && telemetry.batteryPercent <= BATTERY_MODERATE_PERCENT
        val powerSave = telemetry.isPowerSaveMode && !telemetry.isCharging
        val highRttThreshold = if (isOnline) RTT_HIGH_ONLINE_MS else RTT_HIGH_MS
        val mediumRttThreshold = if (isOnline) RTT_MEDIUM_ONLINE_MS else RTT_MEDIUM_MS

        // 1. Immediate downgrade to LOW_POWER (8kHz / 60ms / VAD) for low battery, power saver, or weak/stale link
        val severeNetwork = health.isStale ||
            (rtt != null && rtt > highRttThreshold) ||
            (bw != null && bw in 1..BANDWIDTH_LOW_KBPS)

        if (powerSave || lowBattery || severeNetwork) {
            val (reasonEn, reasonFa) = when {
                powerSave -> "Power Saver active" to "حالت ذخیره باتری فعال"
                lowBattery -> "Low battery (${telemetry.batteryPercent}%)" to "باتری کم (${telemetry.batteryPercent}%)"
                health.isStale -> "Stabilizing weak link" to "پایدارسازی اتصال ضعیف"
                rtt != null && rtt > highRttThreshold -> "High latency (${rtt}ms)" to "تاخیر بالا (${rtt}ms)"
                else -> "Conserving low bandwidth" to "صرفه‌جویی در پهنای باند"
            }
            return WalkieAdaptiveBitrateState(
                profile = WalkieBitrateProfile.LOW_POWER,
                reasonEn = reasonEn,
                reasonFa = reasonFa,
                batteryPercent = telemetry.batteryPercent,
                isCharging = telemetry.isCharging,
                linkBandwidthKbps = bw,
            )
        }

        // 2. Downgrade / hold at MEDIUM (8kHz / 40ms, 50% bandwidth) for online rooms, moderate battery, moderate RTT/BW, or large tables
        val moderateNetwork = (rtt != null && rtt > mediumRttThreshold) ||
            (bw != null && bw in 1..BANDWIDTH_MODERATE_KBPS)
        val largeTable = peerCount >= 4
        val holdMediumFromLow = currentProfile == WalkieBitrateProfile.LOW_POWER &&
            rtt != null && rtt > RTT_UPGRADE_TO_MEDIUM_MS
        val holdMediumFromHigh = currentProfile == WalkieBitrateProfile.MEDIUM &&
            rtt != null && rtt > RTT_UPGRADE_TO_HIGH_MS

        if (isOnline || moderateBattery || moderateNetwork || largeTable || holdMediumFromLow || holdMediumFromHigh) {
            val (reasonEn, reasonFa) = when {
                isOnline -> "Online room · Low-latency 32k" to "اتاق آنلاین · تاخیر کم ۳۲k"
                moderateBattery -> "Battery saver (${telemetry.batteryPercent}%)" to "بهینه‌سازی باتری (${telemetry.batteryPercent}%)"
                largeTable -> "Multi-speaker table optimization" to "بهینه‌سازی میز شلوغ"
                rtt != null && rtt > mediumRttThreshold -> "Moderate latency (${rtt}ms)" to "تاخیر متوسط (${rtt}ms)"
                bw != null && bw <= BANDWIDTH_MODERATE_KBPS -> "Scaled for local Wi-Fi" to "تنظیم‌شده با وای‌فای محلی"
                else -> "Stabilizing link quality" to "تثبیت کیفیت اتصال"
            }
            return WalkieAdaptiveBitrateState(
                profile = WalkieBitrateProfile.MEDIUM,
                reasonEn = reasonEn,
                reasonFa = reasonFa,
                batteryPercent = telemetry.batteryPercent,
                isCharging = telemetry.isCharging,
                linkBandwidthKbps = bw,
            )
        }

        // 3. Optimal local conditions -> HIGH (16kHz / 20ms low-latency HD speech)
        val (reasonEn, reasonFa) = if (telemetry.isCharging) {
            "HD voice · Charging" to "صدای HD · در حال شارژ"
        } else {
            "HD voice · Optimal link" to "صدای HD · اتصال بهینه"
        }
        return WalkieAdaptiveBitrateState(
            profile = WalkieBitrateProfile.HIGH,
            reasonEn = reasonEn,
            reasonFa = reasonFa,
            batteryPercent = telemetry.batteryPercent,
            isCharging = telemetry.isCharging,
            linkBandwidthKbps = bw,
        )
    }
}

/**
 * Reads real Android battery level, charging/power-save state, and active network bandwidth
 * without requiring any extra dangerous permissions. Caches snapshots for 5 seconds to avoid
 * repeated Binder IPC on the ping loop.
 */
class AndroidWalkieTelemetryProvider(context: Context) {
    private val appContext = context.applicationContext

    @Volatile
    private var cachedSnapshot: WalkieDeviceTelemetry? = null

    @Volatile
    private var cachedAtMs: Long = 0L

    fun snapshot(): WalkieDeviceTelemetry {
        val now = System.currentTimeMillis()
        val cached = cachedSnapshot
        if (cached != null && now - cachedAtMs < CACHE_TTL_MS) {
            return cached
        }

        val batteryIntent = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) {
            ((level * 100) / scale).coerceIn(0, 100)
        } else {
            100
        }
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val powerManager = runCatching {
            appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        }.getOrNull()
        val isPowerSave = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)

        val bandwidthKbps = runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
            if (caps != null && (
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI_AWARE) ||
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                    )
            ) {
                val up = caps.linkUpstreamBandwidthKbps
                val down = caps.linkDownstreamBandwidthKbps
                minOf(up, down).takeIf { it > 0 } ?: maxOf(up, down).takeIf { it > 0 }
            } else {
                null
            }
        }.getOrNull()

        val fresh = WalkieDeviceTelemetry(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            isPowerSaveMode = isPowerSave,
            linkBandwidthKbps = bandwidthKbps,
        )
        cachedSnapshot = fresh
        cachedAtMs = now
        return fresh
    }

    companion object {
        private const val CACHE_TTL_MS = 5_000L
    }
}
