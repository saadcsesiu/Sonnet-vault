package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.AutoLockTimeout
import com.example.security.BiometricAvailability
import com.example.security.BiometricHelper
import com.example.ui.VaultUiState
import com.example.ui.components.ChangePinDialog
import com.example.ui.components.SetupPinDialog
import com.example.ui.components.VaultSurfaceCard
import com.example.ui.components.VerifyPinDialog
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.ThemeMode
import com.example.util.DocumentFormatters

@Composable
fun SettingsScreen(
    uiState: VaultUiState,
    onRefreshStorage: () -> Unit,
    onEnableAppLock: (String) -> Unit,
    onChangePin: (currentPin: String, newPin: String, onResult: (Boolean) -> Unit) -> Unit,
    onDisableAppLock: (currentPin: String, onResult: (Boolean) -> Unit) -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onRequestBiometricVerification: (onSuccess: () -> Unit, onFailure: (String) -> Unit) -> Unit,
    onSetAutoLockTimeout: (AutoLockTimeout) -> Unit,
    onLockNow: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDisplayName: (String) -> Unit,
    onWipeAllData: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val context = LocalContext.current
    val settings = uiState.settings
    val vaultColors = LocalVaultColors.current
    val biometricAvailability = remember { BiometricHelper.checkAvailability(context) }

    var showSetupPinDialog by remember { mutableStateOf(false) }
    var showDisablePinDialog by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showTimeoutDialog by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }
    var showWipeConfirmDialog by remember { mutableStateOf(false) }
    var showWipePinVerifyDialog by remember { mutableStateOf(false) }
    var dialogPinError by remember { mutableStateOf<String?>(null) }
    var biometricNote by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        onRefreshStorage()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .testTag("settings_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Column {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Security, storage, and preferences",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Security Section
            item {
                SettingsSectionHeader("Security")
                Spacer(modifier = Modifier.height(8.dp))
                VaultSurfaceCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Enable/Disable App Lock
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SettingsIconBadge(Icons.Rounded.Lock)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "App Lock (PIN)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = if (settings.isAppLockEnabled) {
                                        "Protected with ${settings.pinLength}-digit PIN"
                                    } else {
                                        "Require PIN when opening Sonnet Vault"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = settings.isAppLockEnabled,
                                onCheckedChange = { wantEnabled ->
                                    dialogPinError = null
                                    if (wantEnabled) {
                                        showSetupPinDialog = true
                                    } else {
                                        showDisablePinDialog = true
                                    }
                                },
                                modifier = Modifier.testTag("settings_app_lock_switch"),
                            )
                        }

                        if (settings.isAppLockEnabled) {
                            HorizontalDivider(
                                color = vaultColors.hairlineDivider.copy(alpha = 0.65f),
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )

                            SettingsClickableRow(
                                icon = Icons.Rounded.Key,
                                title = "Change App PIN",
                                subtitle = "Update your ${settings.pinLength}-digit vault PIN",
                                onClick = {
                                    dialogPinError = null
                                    showChangePinDialog = true
                                },
                                modifier = Modifier.testTag("settings_change_pin_row"),
                            )

                            HorizontalDivider(
                                color = vaultColors.hairlineDivider.copy(alpha = 0.65f),
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )

                            // Biometric toggle
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SettingsIconBadge(Icons.Rounded.Fingerprint)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Biometric Authentication",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    val bioSubtitle = when (biometricAvailability) {
                                        BiometricAvailability.AVAILABLE ->
                                            if (settings.isBiometricEnabled) "Fingerprint / Face unlock enabled"
                                            else "Unlock faster with device biometrics"
                                        BiometricAvailability.NOT_ENROLLED ->
                                            "No biometrics enrolled in device settings"
                                        BiometricAvailability.NO_HARDWARE,
                                        BiometricAvailability.UNAVAILABLE ->
                                            "Biometric hardware not available on this device"
                                    }
                                    Text(
                                        text = biometricNote ?: bioSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = settings.isBiometricEnabled,
                                    enabled = biometricAvailability == BiometricAvailability.AVAILABLE,
                                    onCheckedChange = { wantEnabled ->
                                        biometricNote = null
                                        if (wantEnabled) {
                                            onRequestBiometricVerification(
                                                { onSetBiometricEnabled(true) },
                                                { err -> biometricNote = err },
                                            )
                                        } else {
                                            onSetBiometricEnabled(false)
                                        }
                                    },
                                    modifier = Modifier.testTag("settings_biometric_switch"),
                                )
                            }

                            HorizontalDivider(
                                color = vaultColors.hairlineDivider.copy(alpha = 0.65f),
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )

                            SettingsClickableRow(
                                icon = Icons.Rounded.LockClock,
                                title = "Auto-Lock Timeout",
                                subtitle = settings.autoLockTimeout.label,
                                onClick = { showTimeoutDialog = true },
                                modifier = Modifier.testTag("settings_autolock_row"),
                            )

                            HorizontalDivider(
                                color = vaultColors.hairlineDivider.copy(alpha = 0.65f),
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onLockNow,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_lock_now_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Lock Vault Now")
                                }
                            }
                        }
                    }
                }
            }

            // Appearance & Personalization
            item {
                SettingsSectionHeader("Appearance & Personalization")
                Spacer(modifier = Modifier.height(8.dp))
                VaultSurfaceCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SettingsIconBadge(Icons.Rounded.Palette)
                                Column {
                                    Text(
                                        text = "Theme",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "Choose light, dark, or system appearance",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = settings.themeMode == mode,
                                        onClick = { onSetThemeMode(mode) },
                                        label = { Text(mode.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        ),
                                        modifier = Modifier.testTag("theme_chip_${mode.name}"),
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            color = vaultColors.hairlineDivider.copy(alpha = 0.65f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )

                        SettingsClickableRow(
                            icon = Icons.Rounded.Person,
                            title = "Personal Greeting Name",
                            subtitle = settings.displayName.ifBlank { "Optional · stays on this device" },
                            onClick = { showNameDialog = true },
                            modifier = Modifier.testTag("settings_name_row"),
                        )
                    }
                }
            }

            // Data & Storage
            item {
                SettingsSectionHeader("Data & Storage")
                Spacer(modifier = Modifier.height(8.dp))
                VaultSurfaceCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SettingsIconBadge(Icons.Rounded.Storage)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Local Encrypted Storage",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${uiState.totalCount} saved ${if (uiState.totalCount == 1) "document" else "documents"} · ${DocumentFormatters.formatStorageBytes(uiState.storageSizeBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        HorizontalDivider(
                            color = vaultColors.hairlineDivider.copy(alpha = 0.65f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp),
                            )
                            Text(
                                text = stringResource(id = R.string.security_disclaimer),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        HorizontalDivider(
                            color = vaultColors.hairlineDivider.copy(alpha = 0.65f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )

                        SettingsClickableRow(
                            icon = Icons.Rounded.DeleteForever,
                            title = "Delete All Application Data",
                            subtitle = "Permanently erase all saved documents and security settings",
                            iconTint = MaterialTheme.colorScheme.error,
                            titleColor = MaterialTheme.colorScheme.error,
                            onClick = { showWipeConfirmDialog = true },
                            modifier = Modifier.testTag("settings_delete_all_row"),
                        )
                    }
                }
            }

            // About
            item {
                SettingsSectionHeader("About")
                Spacer(modifier = Modifier.height(8.dp))
                VaultSurfaceCard(cornerRadius = 20.dp) {
                    SettingsClickableRow(
                        icon = Icons.Rounded.Info,
                        title = "About Sonnet Vault",
                        subtitle = "Sonnet Technologies · Version 1.0.0",
                        onClick = onOpenAbout,
                        modifier = Modifier.testTag("settings_about_row"),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showSetupPinDialog) {
        SetupPinDialog(
            onDismiss = { showSetupPinDialog = false },
            onConfirmPin = { pin ->
                showSetupPinDialog = false
                onEnableAppLock(pin)
            },
        )
    }

    if (showDisablePinDialog) {
        VerifyPinDialog(
            title = "Disable App Lock",
            description = "Enter your current PIN to turn off App Lock.",
            confirmLabel = "Disable",
            pinLength = settings.pinLength,
            externalError = dialogPinError,
            onDismiss = {
                showDisablePinDialog = false
                dialogPinError = null
            },
            onSubmit = { pin ->
                onDisableAppLock(pin) { ok ->
                    if (ok) {
                        showDisablePinDialog = false
                        dialogPinError = null
                    } else {
                        dialogPinError = "Incorrect PIN."
                    }
                }
            },
        )
    }

    if (showChangePinDialog) {
        ChangePinDialog(
            currentPinLength = settings.pinLength,
            externalError = dialogPinError,
            onDismiss = {
                showChangePinDialog = false
                dialogPinError = null
            },
            onSubmit = { currentPin, newPin ->
                onChangePin(currentPin, newPin) { ok ->
                    if (ok) {
                        showChangePinDialog = false
                        dialogPinError = null
                    } else {
                        dialogPinError = "Current PIN is incorrect."
                    }
                }
            },
        )
    }

    if (showTimeoutDialog) {
        AlertDialog(
            onDismissRequest = { showTimeoutDialog = false },
            title = { Text("Auto-Lock Timeout") },
            text = {
                Column {
                    AutoLockTimeout.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetAutoLockTimeout(option)
                                    showTimeoutDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = settings.autoLockTimeout == option,
                                onClick = {
                                    onSetAutoLockTimeout(option)
                                    showTimeoutDialog = false
                                },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTimeoutDialog = false }) {
                    Text("Close")
                }
            },
        )
    }

    if (showNameDialog) {
        var nameInput by remember(settings.displayName) { mutableStateOf(settings.displayName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Greeting Name") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Optional first name shown on your Home greeting. Stored strictly on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(36) },
                        label = { Text("Your name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetDisplayName(nameInput)
                        showNameDialog = false
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showWipeConfirmDialog) {
        Dialog(
            onDismissRequest = { showWipeConfirmDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .widthIn(max = 400.dp),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = "Delete All Application Data?",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = "This permanently erases all ${uiState.totalCount} saved documents, your encryption key, PIN settings, and preferences. There is no cloud backup and this action cannot be undone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = { showWipeConfirmDialog = false }) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                showWipeConfirmDialog = false
                                if (settings.isAppLockEnabled) {
                                    dialogPinError = null
                                    showWipePinVerifyDialog = true
                                } else {
                                    onWipeAllData()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ),
                            modifier = Modifier.testTag("confirm_wipe_all_button"),
                        ) {
                            Text("Erase Everything")
                        }
                    }
                }
            }
        }
    }

    if (showWipePinVerifyDialog) {
        VerifyPinDialog(
            title = "Confirm With PIN",
            description = "Enter your current PIN to confirm erasing all Sonnet Vault data.",
            confirmLabel = "Erase All",
            pinLength = settings.pinLength,
            externalError = dialogPinError,
            onDismiss = {
                showWipePinVerifyDialog = false
                dialogPinError = null
            },
            onSubmit = { pin ->
                onDisableAppLock(pin) { ok ->
                    if (ok) {
                        showWipePinVerifyDialog = false
                        dialogPinError = null
                        onWipeAllData()
                    } else {
                        dialogPinError = "Incorrect PIN."
                    }
                }
            },
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(tint.copy(alpha = 0.11f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun SettingsClickableRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SettingsIconBadge(icon = icon, tint = iconTint)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
