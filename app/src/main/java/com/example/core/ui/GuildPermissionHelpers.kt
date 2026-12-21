package com.example.core.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.multiplayer.nearby.NearbyRadioHelper
import com.example.core.theme.BurnishedGold
import com.example.core.theme.LacquerRed
import com.example.core.theme.OnBurnishedGold
import com.example.core.theme.OnLacquerRed

private const val PERMISSION_PREFS_NAME = "guildhall_permission_prefs"
private const val KEY_NEARBY_DENIED_ONCE = "nearby_denied_once"
private const val KEY_MIC_DENIED_ONCE = "mic_denied_once"

/**
 * Returns true if the app currently holds [Manifest.permission.RECORD_AUDIO].
 */
fun hasMicrophonePermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

/**
 * Pure helper determining whether any ungranted permission in [ungrantedPermissions] has been
 * permanently denied ("Don't ask again" or denied twice on Android 11+).
 */
fun isPermissionSetPermanentlyDenied(
    ungrantedPermissions: List<String>,
    wasDeniedPreviously: Boolean,
    shouldShowRationale: (String) -> Boolean,
): Boolean {
    if (!wasDeniedPreviously || ungrantedPermissions.isEmpty()) return false
    return ungrantedPermissions.any { permission -> !shouldShowRationale(permission) }
}

/**
 * Opens Android's App Details / Permissions settings screen for GuildHall.
 */
fun openAppPermissionSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    runCatching { context.startActivity(intent) }
}

private fun readDeniedFlag(context: Context, key: String): Boolean =
    runCatching {
        context.applicationContext
            .getSharedPreferences(PERMISSION_PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(key, false)
    }.getOrDefault(false)

private fun writeDeniedFlag(context: Context, key: String, value: Boolean) {
    runCatching {
        context.applicationContext
            .getSharedPreferences(PERMISSION_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(key, value)
            .apply()
    }
}

private fun ungrantedNearbyPermissions(context: Context): List<String> =
    NearbyRadioHelper.requiredPermissions().filter { perm ->
        ContextCompat.checkSelfPermission(context, perm) != PackageManager.PERMISSION_GRANTED
    }

private fun computePermanentlyDenied(
    context: Context,
    ungranted: List<String>,
    wasDeniedPreviously: Boolean,
): Boolean {
    val activity = context.findActivity() ?: return false
    return isPermissionSetPermanentlyDenied(
        ungrantedPermissions = ungranted,
        wasDeniedPreviously = wasDeniedPreviously,
        shouldShowRationale = { perm ->
            ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)
        },
    )
}

@Stable
class NearbyPermissionGateState internal constructor(
    hasPermissions: Boolean,
    deniedNotice: Boolean,
    isPermanentlyDenied: Boolean,
    private val onRunWithPermissions: (() -> Unit) -> Unit,
    private val onRequestOrOpenSettings: () -> Unit,
    private val onOpenSettings: () -> Unit,
) {
    var hasPermissions by mutableStateOf(hasPermissions)
        internal set
    var deniedNotice by mutableStateOf(deniedNotice)
        internal set
    var isPermanentlyDenied by mutableStateOf(isPermanentlyDenied)
        internal set

    fun runWithPermissions(action: () -> Unit) = onRunWithPermissions(action)
    fun requestOrOpenSettings() = onRequestOrOpenSettings()
    fun openSettings() = onOpenSettings()
}

/**
 * Shared runtime permission coordinator for all 10 games' Nearby Connections lobbies.
 *
 * - Automatically requests missing Nearby/Bluetooth permissions once on entering the lobby (unless
 *   already permanently denied).
 * - Wraps Host / Scan / Connect actions via [NearbyPermissionGateState.runWithPermissions] and
 *   executes the pending action immediately once the user grants access.
 * - Live-refreshes on [Lifecycle.Event.ON_RESUME] when returning from Android App Settings.
 * - Detects permanent denial ("Don't ask again") and routes to Android App Settings cleanly.
 */
@Composable
fun rememberNearbyPermissionGate(
    autoPromptOnEnter: Boolean = true,
): NearbyPermissionGateState {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var didAutoPrompt by rememberSaveable { mutableStateOf(false) }

    val initialGranted = remember(context) { NearbyRadioHelper.hasAllRequiredPermissions(context) }
    val initialDeniedBefore = remember(context, initialGranted) {
        if (initialGranted) {
            writeDeniedFlag(context, KEY_NEARBY_DENIED_ONCE, false)
            false
        } else {
            readDeniedFlag(context, KEY_NEARBY_DENIED_ONCE)
        }
    }
    val initialPermanent = remember(context, initialGranted, initialDeniedBefore) {
        if (initialGranted) {
            false
        } else {
            computePermanentlyDenied(context, ungrantedNearbyPermissions(context), initialDeniedBefore)
        }
    }

    lateinit var gate: NearbyPermissionGateState

    fun refreshState(invokePendingIfGranted: Boolean) {
        val granted = NearbyRadioHelper.hasAllRequiredPermissions(context)
        gate.hasPermissions = granted
        if (granted) {
            writeDeniedFlag(context, KEY_NEARBY_DENIED_ONCE, false)
            gate.deniedNotice = false
            gate.isPermanentlyDenied = false
            if (invokePendingIfGranted) {
                val action = pendingAction
                pendingAction = null
                action?.invoke()
            }
        } else {
            val wasDenied = readDeniedFlag(context, KEY_NEARBY_DENIED_ONCE)
            gate.isPermanentlyDenied = computePermanentlyDenied(
                context = context,
                ungranted = ungrantedNearbyPermissions(context),
                wasDeniedPreviously = wasDenied,
            )
            if (gate.isPermanentlyDenied) {
                gate.deniedNotice = true
            }
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        val granted = NearbyRadioHelper.hasAllRequiredPermissions(context)
        gate.hasPermissions = granted
        if (granted) {
            writeDeniedFlag(context, KEY_NEARBY_DENIED_ONCE, false)
            gate.deniedNotice = false
            gate.isPermanentlyDenied = false
            val action = pendingAction
            pendingAction = null
            action?.invoke()
        } else {
            writeDeniedFlag(context, KEY_NEARBY_DENIED_ONCE, true)
            gate.deniedNotice = true
            gate.isPermanentlyDenied = computePermanentlyDenied(
                context = context,
                ungranted = ungrantedNearbyPermissions(context),
                wasDeniedPreviously = true,
            )
            pendingAction = null
        }
    }

    val currentLauncher by rememberUpdatedState(launcher)

    gate = remember(context) {
        NearbyPermissionGateState(
            hasPermissions = initialGranted,
            deniedNotice = initialPermanent,
            isPermanentlyDenied = initialPermanent,
            onRunWithPermissions = { action ->
                if (NearbyRadioHelper.hasAllRequiredPermissions(context)) {
                    refreshState(invokePendingIfGranted = false)
                    action()
                } else {
                    refreshState(invokePendingIfGranted = false)
                    if (gate.isPermanentlyDenied) {
                        pendingAction = action
                        gate.deniedNotice = true
                        openAppPermissionSettings(context)
                    } else {
                        pendingAction = action
                        currentLauncher.launch(NearbyRadioHelper.requiredPermissions())
                    }
                }
            },
            onRequestOrOpenSettings = {
                if (!NearbyRadioHelper.hasAllRequiredPermissions(context)) {
                    refreshState(invokePendingIfGranted = false)
                    if (gate.isPermanentlyDenied) {
                        gate.deniedNotice = true
                        openAppPermissionSettings(context)
                    } else {
                        currentLauncher.launch(NearbyRadioHelper.requiredPermissions())
                    }
                } else {
                    refreshState(invokePendingIfGranted = true)
                }
            },
            onOpenSettings = {
                openAppPermissionSettings(context)
            },
        )
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshState(invokePendingIfGranted = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(autoPromptOnEnter) {
        if (autoPromptOnEnter && !didAutoPrompt && !gate.hasPermissions && !gate.isPermanentlyDenied) {
            didAutoPrompt = true
            currentLauncher.launch(NearbyRadioHelper.requiredPermissions())
        }
    }

    return gate
}

/**
 * Shared bilingual (EN / FA RTL) permission prompt banner displayed inside Nearby lobbies whenever
 * Bluetooth / Nearby Wi-Fi permissions are missing or permanently denied.
 */
@Composable
fun NearbyPermissionStatusBanner(
    gate: NearbyPermissionGateState,
    isPersian: Boolean,
    testTagPrefix: String = "nearby_permission",
    modifier: Modifier = Modifier,
) {
    if (gate.hasPermissions) return

    val isPermanent = gate.isPermanentlyDenied
    val accentColor = if (isPermanent || gate.deniedNotice) LacquerRed else BurnishedGold
    val title = when {
        isPermanent && isPersian -> "دسترسی دستگاه‌های نزدیک مسدود شده است"
        isPermanent -> "Nearby Access Blocked in Settings"
        gate.deniedNotice && isPersian -> "دسترسی بلوتوث و دستگاه‌های نزدیک رد شد"
        gate.deniedNotice -> "Nearby Permissions Required"
        isPersian -> "نیاز به دسترسی بلوتوث و دستگاه‌های نزدیک"
        else -> "Allow Bluetooth & Nearby Devices"
    }
    val body = when {
        isPermanent && isPersian ->
            "برای میزبانی یا یافتن میزهای محلی، لطفاً دسترسی «دستگاه‌های نزدیک» را در تنظیمات برنامه فعال کنید."
        isPermanent ->
            "Android blocked repeat prompts. Open App Settings and enable Nearby devices / Bluetooth to host or join local tables."
        isPersian ->
            "برای ساخت یا پیدا کردن میزهای محلی بدون اینترنت، مجوز بلوتوث و دستگاه‌های نزدیک لازم است."
        else ->
            "Bluetooth and Nearby Wi-Fi access is required to host or discover offline local tables."
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isPermanent || gate.deniedNotice) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        },
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.72f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_banner"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (isPermanent || gate.deniedNotice) {
                        Icons.Default.Warning
                    } else {
                        Icons.AutoMirrored.Filled.BluetoothSearching
                    },
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { gate.requestOrOpenSettings() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = if (isPermanent || gate.deniedNotice) OnLacquerRed else OnBurnishedGold,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag(
                            if (isPermanent) {
                                "${testTagPrefix}_open_settings_btn"
                            } else {
                                "${testTagPrefix}_grant_btn"
                            },
                        ),
                ) {
                    if (isPermanent) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = when {
                            isPermanent && isPersian -> "تنظیمات برنامه"
                            isPermanent -> "Open App Settings"
                            isPersian -> "اعطای دسترسی"
                            else -> "Grant Access"
                        },
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (!isPermanent && gate.deniedNotice) {
                    OutlinedButton(
                        onClick = { gate.openSettings() },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_open_settings_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isPersian) "تنظیمات" else "Settings",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Stable
class MicrophonePermissionGateState internal constructor(
    hasPermission: Boolean,
    deniedNotice: Boolean,
    isPermanentlyDenied: Boolean,
    private val onRequestPermission: (((() -> Unit)?)) -> Unit,
    private val onRequestAutoIfNeeded: (((() -> Unit)?)) -> Unit,
    private val onOpenSettings: () -> Unit,
) {
    var hasPermission by mutableStateOf(hasPermission)
        internal set
    var deniedNotice by mutableStateOf(deniedNotice)
        internal set
    var isPermanentlyDenied by mutableStateOf(isPermanentlyDenied)
        internal set

    /**
     * Explicit user-initiated request: invokes [onGranted] immediately if granted, launches the
     * native Android mic dialog if askable, or opens App Settings if permanently denied.
     */
    fun requestPermission(onGranted: (() -> Unit)? = null) = onRequestPermission(onGranted)

    /**
     * Automatic prompt when entering a voice-enabled session or receiving a call: launches the
     * native Android mic dialog when askable without unexpectedly navigating away to Settings if
     * permanently denied.
     */
    fun requestAutoIfNeeded(onGranted: (() -> Unit)? = null) = onRequestAutoIfNeeded(onGranted)

    fun openSettings() = onOpenSettings()
}

/**
 * Shared runtime permission coordinator for [Manifest.permission.RECORD_AUDIO] across
 * Walkie-Talkie voice chat, Direct Friend Calls, Lobby voice switch, and Settings.
 */
@Composable
fun rememberMicrophonePermissionGate(): MicrophonePermissionGateState {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val initialGranted = remember(context) { hasMicrophonePermission(context) }
    val initialDeniedBefore = remember(context, initialGranted) {
        if (initialGranted) {
            writeDeniedFlag(context, KEY_MIC_DENIED_ONCE, false)
            false
        } else {
            readDeniedFlag(context, KEY_MIC_DENIED_ONCE)
        }
    }
    val initialPermanent = remember(context, initialGranted, initialDeniedBefore) {
        if (initialGranted) {
            false
        } else {
            computePermanentlyDenied(
                context = context,
                ungranted = listOf(Manifest.permission.RECORD_AUDIO),
                wasDeniedPreviously = initialDeniedBefore,
            )
        }
    }

    lateinit var gate: MicrophonePermissionGateState

    fun refreshState(invokePendingIfGranted: Boolean) {
        val granted = hasMicrophonePermission(context)
        gate.hasPermission = granted
        if (granted) {
            writeDeniedFlag(context, KEY_MIC_DENIED_ONCE, false)
            gate.deniedNotice = false
            gate.isPermanentlyDenied = false
            if (invokePendingIfGranted) {
                val action = pendingAction
                pendingAction = null
                action?.invoke()
            }
        } else {
            val wasDenied = readDeniedFlag(context, KEY_MIC_DENIED_ONCE)
            gate.isPermanentlyDenied = computePermanentlyDenied(
                context = context,
                ungranted = listOf(Manifest.permission.RECORD_AUDIO),
                wasDeniedPreviously = wasDenied,
            )
            if (gate.isPermanentlyDenied) {
                gate.deniedNotice = true
            }
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { grantedResult ->
        val granted = grantedResult || hasMicrophonePermission(context)
        gate.hasPermission = granted
        if (granted) {
            writeDeniedFlag(context, KEY_MIC_DENIED_ONCE, false)
            gate.deniedNotice = false
            gate.isPermanentlyDenied = false
            val action = pendingAction
            pendingAction = null
            action?.invoke()
        } else {
            writeDeniedFlag(context, KEY_MIC_DENIED_ONCE, true)
            gate.deniedNotice = true
            gate.isPermanentlyDenied = computePermanentlyDenied(
                context = context,
                ungranted = listOf(Manifest.permission.RECORD_AUDIO),
                wasDeniedPreviously = true,
            )
            pendingAction = null
        }
    }

    val currentLauncher by rememberUpdatedState(launcher)

    gate = remember(context) {
        MicrophonePermissionGateState(
            hasPermission = initialGranted,
            deniedNotice = initialPermanent,
            isPermanentlyDenied = initialPermanent,
            onRequestPermission = { onGranted ->
                if (hasMicrophonePermission(context)) {
                    refreshState(invokePendingIfGranted = false)
                    onGranted?.invoke()
                } else {
                    refreshState(invokePendingIfGranted = false)
                    if (gate.isPermanentlyDenied) {
                        pendingAction = onGranted
                        gate.deniedNotice = true
                        openAppPermissionSettings(context)
                    } else {
                        pendingAction = onGranted
                        currentLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            },
            onRequestAutoIfNeeded = { onGranted ->
                if (hasMicrophonePermission(context)) {
                    refreshState(invokePendingIfGranted = false)
                    onGranted?.invoke()
                } else {
                    refreshState(invokePendingIfGranted = false)
                    if (gate.isPermanentlyDenied) {
                        gate.deniedNotice = true
                    } else {
                        pendingAction = onGranted
                        currentLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            },
            onOpenSettings = {
                openAppPermissionSettings(context)
            },
        )
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshState(invokePendingIfGranted = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return gate
}
