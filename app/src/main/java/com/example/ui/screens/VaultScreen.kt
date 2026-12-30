package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MediaItemEntity
import com.example.data.VaultSecurityState
import com.example.data.formatDuration
import com.example.data.formatFileSize
import com.example.ui.components.CodecBadge
import com.example.ui.components.MediaThumbnail
import com.example.ui.theme.TechMonoStyle
import com.example.ui.theme.TimecodeMonoStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun VaultScreen(
    vaultItems: List<MediaItemEntity>,
    vaultBytes: Long,
    securityState: VaultSecurityState,
    isUnlocked: Boolean,
    isImporting: Boolean,
    biometricEnabled: Boolean = false,
    onSetupPin: (pin: String, hint: String) -> Unit,
    onAttemptUnlock: (pin: String, onResult: (Boolean) -> Unit) -> Unit,
    onBiometricUnlock: () -> Unit = {},
    onLockNow: () -> Unit,
    onImportToVault: (List<android.net.Uri>) -> Unit,
    onOpenVaultMedia: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    onRestoreToPublic: (MediaItemEntity) -> Unit,
    onExportItem: (MediaItemEntity, android.net.Uri) -> Unit,
    onDeletePermanently: (MediaItemEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!securityState.isPinConfigured) {
        VaultPinSetupScreen(
            isChangeMode = false,
            onSavePin = onSetupPin,
            modifier = modifier,
        )
    } else if (!isUnlocked) {
        VaultPinUnlockScreen(
            securityState = securityState,
            biometricEnabled = biometricEnabled,
            onAttemptUnlock = onAttemptUnlock,
            onBiometricUnlock = onBiometricUnlock,
            modifier = modifier,
        )
    } else {
        VaultUnlockedContent(
            vaultItems = vaultItems,
            vaultBytes = vaultBytes,
            isImporting = isImporting,
            onLockNow = onLockNow,
            onImportToVault = onImportToVault,
            onOpenVaultMedia = onOpenVaultMedia,
            onRestoreToPublic = onRestoreToPublic,
            onExportItem = onExportItem,
            onDeletePermanently = onDeletePermanently,
            onChangePin = onSetupPin,
            modifier = modifier,
        )
    }
}

@Composable
private fun VaultPinSetupScreen(
    isChangeMode: Boolean,
    onSavePin: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var step by remember { mutableStateOf(0) } // 0 = enter new, 1 = confirm
    var firstPin by remember { mutableStateOf("") }
    var entered by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_vault_banner) else null

    fun triggerError(msg: String) {
        errorMsg = msg
        entered = ""
        scope.launch {
            shake.snapTo(0f)
            repeat(3) {
                shake.animateTo(16f, tween(45))
                shake.animateTo(-16f, tween(45))
            }
            shake.animateTo(0f, tween(45))
        }
    }

    fun onDigit(d: String) {
        if (entered.length >= 4) return
        errorMsg = null
        entered += d
        if (entered.length == 4) {
            if (step == 0) {
                firstPin = entered
                entered = ""
                step = 1
            } else {
                if (entered == firstPin) {
                    onSavePin(firstPin, hint)
                } else {
                    step = 0
                    firstPin = ""
                    triggerError("PINs didn't match. Please try again.")
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f), RoundedCornerShape(24.dp)),
            ) {
                val setupContext = androidx.compose.ui.platform.LocalContext.current
                val setupImageLoader = remember(setupContext) { com.example.VortexApp.getImageLoader(setupContext) }
                AsyncImage(
                    model = R.drawable.img_vault_banner,
                    contentDescription = "Private Space Vault",
                    imageLoader = setupImageLoader,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)))),
                )
                Row(
                    modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                    Text(
                        if (isChangeMode) "UPDATE 4-DIGIT PIN" else "PRIVATE SPACE SETUP",
                        style = TechMonoStyle,
                        color = Color.White,
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            Text(
                text = if (step == 0) "Create 4-Digit PIN" else "Confirm Your PIN",
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Stored securely with salted PBKDF2-SHA256. Hidden videos stay isolated inside Private Space.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(20.dp))
            PinDotsRow(
                filledCount = entered.length,
                isError = errorMsg != null,
                modifier = Modifier.offset { IntOffset(shake.value.roundToInt(), 0) },
            )
            errorMsg?.let { message ->
                Spacer(Modifier.height(8.dp))
                Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            if (step == 0) {
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = hint,
                    onValueChange = { hint = it },
                    label = { Text("Optional PIN hint") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("vault_hint_input"),
                )
            }
        }

        NumericPinPad(
            onDigit = ::onDigit,
            onBackspace = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
            enabled = true,
            modifier = Modifier.padding(bottom = 84.dp),
        )
    }
}

@Composable
private fun VaultPinUnlockScreen(
    securityState: VaultSecurityState,
    biometricEnabled: Boolean,
    onAttemptUnlock: (String, (Boolean) -> Unit) -> Unit,
    onBiometricUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var entered by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val context = LocalContext.current
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_vault_banner) else null

    val canUseBiometric = remember(biometricEnabled, context) {
        biometricEnabled &&
            context is FragmentActivity &&
            BiometricManager.from(context)
                .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    fun launchBiometricPrompt() {
        val activity = context as? FragmentActivity ?: return
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onBiometricUnlock()
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Private Space")
            .setSubtitle("Verify your fingerprint or biometric to continue")
            .setNegativeButtonText("Use PIN")
            .build()
        runCatching { prompt.authenticate(info) }
    }

    val lockoutRemainingSec = ((securityState.lockoutUntilEpochMs - nowMs) / 1000L).coerceAtLeast(0L)
    LaunchedEffect(securityState.lockoutUntilEpochMs) {
        while (System.currentTimeMillis() < securityState.lockoutUntilEpochMs) {
            nowMs = System.currentTimeMillis()
            delay(500L)
        }
        nowMs = System.currentTimeMillis()
    }

    fun onDigit(d: String) {
        if (lockoutRemainingSec > 0L || entered.length >= 4) return
        isError = false
        entered += d
        if (entered.length == 4) {
            val attempt = entered
            onAttemptUnlock(attempt) { ok ->
                if (!ok) {
                    isError = true
                    entered = ""
                    scope.launch {
                        shake.snapTo(0f)
                        repeat(3) {
                            shake.animateTo(16f, tween(45))
                            shake.animateTo(-16f, tween(45))
                        }
                        shake.animateTo(0f, tween(45))
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
            ) {
                val lockContext = androidx.compose.ui.platform.LocalContext.current
                val lockImageLoader = remember(lockContext) { com.example.VortexApp.getImageLoader(lockContext) }
                AsyncImage(
                    model = R.drawable.img_vault_banner,
                    contentDescription = "Locked Private Space",
                    imageLoader = lockImageLoader,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)))),
                )
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(4.dp))
                    Text("Private Space Locked", style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
            }

            Spacer(Modifier.height(26.dp))
            Text(
                text = if (lockoutRemainingSec > 0L) "Too many attempts. Wait ${lockoutRemainingSec}s" else "Enter 4-Digit PIN",
                style = MaterialTheme.typography.headlineSmall,
                color = if (lockoutRemainingSec > 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(18.dp))
            PinDotsRow(
                filledCount = entered.length,
                isError = isError,
                modifier = Modifier.offset { IntOffset(shake.value.roundToInt(), 0) },
            )
            if (isError) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Incorrect PIN (${5 - securityState.failedAttempts} attempts left)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (securityState.recoveryHint.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { showHint = !showHint }) {
                    Text(if (showHint) "Hint: ${securityState.recoveryHint}" else "Show PIN Hint")
                }
            }
            if (canUseBiometric && lockoutRemainingSec == 0L) {
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = ::launchBiometricPrompt,
                    modifier = Modifier.testTag("vault_biometric_button"),
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = "Unlock with biometrics", modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Use Fingerprint")
                }
            }
        }

        NumericPinPad(
            onDigit = ::onDigit,
            onBackspace = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
            enabled = lockoutRemainingSec == 0L,
            modifier = Modifier.padding(bottom = 84.dp),
        )
    }
}

@Composable
private fun PinDotsRow(
    filledCount: Int,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(4) { idx ->
            val filled = idx < filledCount
            val color = when {
                isError -> MaterialTheme.colorScheme.error
                filled -> MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.outline
            }
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (filled) color else Color.Transparent)
                    .border(2.dp, color, CircleShape),
            )
        }
    }
}

@Composable
private fun NumericPinPad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("", "0", "DEL"),
    )
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                row.forEach { key ->
                    when (key) {
                        "" -> Spacer(Modifier.size(68.dp))
                        "DEL" -> Surface(
                            onClick = onBackspace,
                            enabled = enabled,
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier.size(68.dp).testTag("pin_key_backspace"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Delete digit",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        else -> Surface(
                            onClick = { onDigit(key) },
                            enabled = enabled,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier.size(68.dp).testTag("pin_key_$key"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultUnlockedContent(
    vaultItems: List<MediaItemEntity>,
    vaultBytes: Long,
    isImporting: Boolean,
    onLockNow: () -> Unit,
    onImportToVault: (List<android.net.Uri>) -> Unit,
    onOpenVaultMedia: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    onRestoreToPublic: (MediaItemEntity) -> Unit,
    onExportItem: (MediaItemEntity, android.net.Uri) -> Unit,
    onDeletePermanently: (MediaItemEntity) -> Unit,
    onChangePin: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingExportItem by remember { mutableStateOf<MediaItemEntity?>(null) }
    var deleteConfirmItem by remember { mutableStateOf<MediaItemEntity?>(null) }
    var showChangePin by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris -> if (uris.isNotEmpty()) onImportToVault(uris) }

    val safPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris -> if (uris.isNotEmpty()) onImportToVault(uris) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*"),
    ) { uri ->
        val item = pendingExportItem
        if (uri != null && item != null) {
            onExportItem(item, uri)
        }
        pendingExportItem = null
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.LockOpen, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Private Space", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "${vaultItems.size} hidden • ${formatFileSize(vaultBytes).ifBlank { "0 KB" }} • Screen capture blocked",
                    style = TechMonoStyle,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            IconButton(onClick = { showChangePin = true }) {
                Icon(Icons.Rounded.Security, contentDescription = "Change PIN")
            }
            IconButton(
                onClick = onLockNow,
                modifier = Modifier.testTag("vault_lock_now_button"),
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = "Lock Vault", tint = MaterialTheme.colorScheme.tertiary)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                modifier = Modifier.weight(1f).testTag("vault_add_video_button"),
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Hide Videos")
            }
            Surface(
                onClick = { safPicker.launch(arrayOf("video/*", "audio/*")) },
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.tertiaryContainer,
            ) {
                Text(
                    "Any File",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                )
            }
        }

        if (isImporting) {
            androidx.compose.material3.LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.tertiary,
            )
        }

        if (vaultItems.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(56.dp))
                Spacer(Modifier.height(14.dp))
                Text("Your Private Space is Empty", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Hidden videos are copied into app-private isolated storage with a .nomedia shield, excluded from galleries and public history.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 160.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(vaultItems, key = { it.id }) { item ->
                    var menuOpen by remember { mutableStateOf(false) }
                    Surface(
                        onClick = { onOpenVaultMedia(item, vaultItems) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
                    ) {
                        Column {
                            Box {
                                MediaThumbnail(item = item, aspectRatioValue = 16f / 10f, cornerRadius = 16.dp)
                                if (item.durationMs > 0L) {
                                    Surface(
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                                        shape = RoundedCornerShape(5.dp),
                                        color = Color.Black.copy(alpha = 0.8f),
                                    ) {
                                        Text(
                                            formatDuration(item.durationMs),
                                            style = TimecodeMonoStyle,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 0.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (item.containerExt.isNotBlank()) {
                                        CodecBadge(item.containerExt, accent = MaterialTheme.colorScheme.tertiary)
                                    }
                                }
                                Box {
                                    IconButton(onClick = { menuOpen = true }) {
                                        Icon(Icons.Rounded.MoreVert, contentDescription = "Vault item actions")
                                    }
                                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                        DropdownMenuItem(
                                            text = { Text("Play Privately") },
                                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
                                            onClick = { menuOpen = false; onOpenVaultMedia(item, vaultItems) },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Restore to Library") },
                                            leadingIcon = { Icon(Icons.Rounded.Restore, null) },
                                            onClick = { menuOpen = false; onRestoreToPublic(item) },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Export Copy") },
                                            leadingIcon = { Icon(Icons.Rounded.FileDownload, null) },
                                            onClick = {
                                                menuOpen = false
                                                pendingExportItem = item
                                                val ext = item.containerExt.ifBlank { "mp4" }
                                                exportLauncher.launch("${item.title}.$ext")
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Delete Permanently", color = MaterialTheme.colorScheme.error) },
                                            leadingIcon = { Icon(Icons.Rounded.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
                                            onClick = { menuOpen = false; deleteConfirmItem = item },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteConfirmItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteConfirmItem = null },
            title = { Text("Delete Permanently?") },
            text = { Text("This deletes the isolated copy of \"${item.title}\" inside Private Space. This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = { onDeletePermanently(item); deleteConfirmItem = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirmItem = null }) { Text("Cancel") } },
        )
    }

    if (showChangePin) {
        AlertDialog(
            onDismissRequest = { showChangePin = false },
            title = { Text("Change 4-Digit PIN") },
            text = {
                var newPin by remember { mutableStateOf("") }
                var newHint by remember { mutableStateOf("") }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPin = it },
                        label = { Text("New 4-digit PIN") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = newHint,
                        onValueChange = { newHint = it },
                        label = { Text("Hint (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            onChangePin(newPin, newHint)
                            showChangePin = false
                        },
                        enabled = newPin.length == 4,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Save New PIN") }
                }
            },
            confirmButton = { TextButton(onClick = { showChangePin = false }) { Text("Cancel") } },
        )
    }
}
