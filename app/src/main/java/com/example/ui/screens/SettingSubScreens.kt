package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.domain.model.LockType
import com.example.domain.model.RetentionPolicy
import com.example.security.SecurityManager
import com.example.ui.MainUiState
import com.example.ui.components.AppInitialAvatar
import com.example.ui.components.BrandLogo
import com.example.ui.i18n.LocalAppLocale
import com.example.ui.i18n.appString
import com.example.ui.theme.elevatedCardColor
import com.example.ui.theme.statusSuccessColor
import com.example.ui.theme.statusWarningColor
import com.example.ui.theme.subtleCardBorder
import com.example.util.SystemHelpers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubScreenScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    BackHandler(onBack = onBack)
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("subscreen_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = appString(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        content = content,
    )
}

@Composable
fun AppPermissionsScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onToggleApp: (String, String, Boolean) -> Unit,
    onSetAllApps: (Boolean) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(state.installedApps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) state.installedApps
        else state.installedApps.filter {
            it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }
    val enabledCount = state.installedApps.count { it.isEnabled }

    val successColor = statusSuccessColor()
    val warningColor = statusWarningColor()

    SubScreenScaffold(title = appString(R.string.perms_title), onBack = onBack) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
            ) {
                if (!state.hasNotificationAccess) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = warningColor)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(appString(R.string.perms_access_off_title), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        appString(R.string.perms_access_off_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = onOpenNotificationAccessSettings,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text(appString(R.string.action_enable))
                            }
                        }
                    }
                } else {
                    Surface(
                        color = successColor.copy(alpha = 0.12f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = successColor, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = appString(R.string.perms_authorized_summary_format, enabledCount, state.installedApps.size),
                                style = MaterialTheme.typography.labelLarge,
                                color = successColor,
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(appString(R.string.perms_search_placeholder)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("app_permissions_search"),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = { onSetAllApps(true) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("select_all_apps_button"),
                    ) {
                        Text(appString(R.string.perms_select_all), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onSetAllApps(false) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("deselect_all_apps_button"),
                    ) {
                        Text(appString(R.string.perms_deselect_all), maxLines = 1)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("installed_apps_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = elevatedCardColor(),
                            border = subtleCardBorder(),
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onToggleApp(app.packageName, app.appName, !app.isEnabled) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AppInitialAvatar(appName = app.appName, packageName = app.packageName)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (app.notificationCount > 0) {
                                        Text(
                                            text = appString(R.string.perms_saved_count_format, app.notificationCount),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = app.isEnabled,
                                    onCheckedChange = { onToggleApp(app.packageName, app.appName, it) },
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
fun DataRetentionScreen(
    selectedPolicy: RetentionPolicy,
    onSelectPolicy: (RetentionPolicy) -> Unit,
    onBack: () -> Unit,
) {
    val locale = LocalAppLocale.current
    val options = listOf(
        RetentionPolicy.DAYS_3 to appString(R.string.retention_3d),
        RetentionPolicy.DAYS_7 to appString(R.string.retention_7d),
        RetentionPolicy.DAYS_15 to appString(R.string.retention_15d),
        RetentionPolicy.MONTH_1 to appString(R.string.retention_1m),
        RetentionPolicy.MONTH_3 to appString(R.string.retention_3m),
        RetentionPolicy.MONTH_6 to appString(R.string.retention_6m),
        RetentionPolicy.MONTH_12 to appString(R.string.retention_12m),
    )
    val exampleExpiry = remember(selectedPolicy, locale) {
        SystemHelpers.formatFullDateTime(
            selectedPolicy.calculateDeleteAt(System.currentTimeMillis()),
            locale,
        )
    }

    SubScreenScaffold(title = appString(R.string.retention_title), onBack = onBack) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.AutoDelete, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(appString(R.string.retention_info_title), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    appString(R.string.retention_info_desc_format, exampleExpiry),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                items(options, key = { it.first.key }) { (policy, label) ->
                    val selected = selectedPolicy == policy
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else elevatedCardColor(),
                        border = subtleCardBorder(),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onSelectPolicy(policy) }
                            .testTag("retention_option_${policy.key}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = { onSelectPolicy(policy) })
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppSecurityScreen(
    state: MainUiState,
    onSetupLock: (LockType, String) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onSelectTimeout: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val bioAvailable = remember(context) { SecurityManager.isBiometricAvailable(context) }
    val prefs = state.preferences
    var secretInput by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }

    val errPin = appString(R.string.security_err_pin)
    val errPass = appString(R.string.security_err_password)
    val msgPinEnabled = appString(R.string.security_pin_enabled)
    val msgPassEnabled = appString(R.string.security_password_enabled)
    val msgDisabled = appString(R.string.security_disabled)
    val successColor = statusSuccessColor()

    SubScreenScaffold(title = appString(R.string.security_title), onBack = onBack) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = elevatedCardColor(),
                        border = subtleCardBorder(),
                        tonalElevation = 1.dp,
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (prefs.lockType == LockType.NONE) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (prefs.lockType == LockType.NONE) MaterialTheme.colorScheme.onSurfaceVariant else successColor,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = appString(R.string.security_current_lock_format, prefs.lockType.name),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Text(
                                text = appString(R.string.security_hash_info),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = secretInput,
                                onValueChange = { secretInput = it },
                                label = { Text(appString(R.string.security_input_label)) },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("security_secret_input"),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        if (secretInput.length < 4 || !secretInput.all { it.isDigit() }) {
                                            feedback = errPin
                                        } else {
                                            onSetupLock(LockType.PIN, secretInput)
                                            secretInput = ""
                                            feedback = msgPinEnabled
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Pin, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(appString(R.string.security_set_pin), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        if (secretInput.length < 6) {
                                            feedback = errPass
                                        } else {
                                            onSetupLock(LockType.PASSWORD, secretInput)
                                            secretInput = ""
                                            feedback = msgPassEnabled
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Password, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(appString(R.string.security_set_password), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (prefs.lockType != LockType.NONE) {
                                OutlinedButton(
                                    onClick = {
                                        onSetupLock(LockType.NONE, "")
                                        feedback = msgDisabled
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Text(appString(R.string.security_disable_lock))
                                }
                            }
                            if (feedback != null) {
                                Text(feedback.orEmpty(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = elevatedCardColor(),
                        border = subtleCardBorder(),
                        tonalElevation = 1.dp,
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(appString(R.string.security_biometric_title), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (bioAvailable) {
                                            appString(R.string.security_biometric_available)
                                        } else {
                                            appString(R.string.security_biometric_unavailable)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = prefs.biometricEnabled,
                                    onCheckedChange = onToggleBiometric,
                                    enabled = bioAvailable && prefs.lockType != LockType.NONE,
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            Text(appString(R.string.security_timeout_title), style = MaterialTheme.typography.titleSmall)
                            val timeouts = listOf(
                                0 to appString(R.string.security_timeout_immediate),
                                1 to appString(R.string.security_timeout_1m),
                                5 to appString(R.string.security_timeout_5m),
                                15 to appString(R.string.security_timeout_15m),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                timeouts.forEach { (mins, label) ->
                                    val selected = prefs.lockTimeoutMinutes == mins
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { onSelectTimeout(mins) },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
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
    }
}

@Composable
fun AppLockOverlay(
    lockType: LockType,
    biometricEnabled: Boolean,
    onVerifySecret: suspend (String) -> Boolean,
    onBiometricUnlocked: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val wrongCredMsg = appString(R.string.lock_wrong_credentials)
    val bioTitle = appString(R.string.lock_bio_title)
    val bioSubtitle = appString(R.string.lock_bio_subtitle)
    val bioNegative = appString(R.string.lock_bio_negative_format, lockType.name)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 360.dp),
        ) {
            BrandLogo(size = 82.dp, cornerRadius = 22.dp, shadowElevation = 8.dp)
            Spacer(modifier = Modifier.height(20.dp))
            Text(appString(R.string.lock_title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (lockType == LockType.PIN) {
                    appString(R.string.lock_subtitle_pin)
                } else {
                    appString(R.string.lock_subtitle_password)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(20.dp))
            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    errorMsg = null
                },
                label = {
                    Text(if (lockType == LockType.PIN) appString(R.string.lock_label_pin) else appString(R.string.lock_label_password))
                },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                isError = errorMsg != null,
                modifier = Modifier.fillMaxWidth().testTag("lock_input"),
            )
            if (errorMsg != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    scope.launch {
                        val ok = onVerifySecret(input)
                        if (!ok) {
                            errorMsg = wrongCredMsg
                            input = ""
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("unlock_button"),
            ) {
                Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(appString(R.string.lock_unlock))
            }
            if (biometricEnabled && activity != null && SecurityManager.isBiometricAvailable(context)) {
                Spacer(modifier = Modifier.height(12.dp))
                IconButton(
                    onClick = {
                        SecurityManager.showBiometricPrompt(
                            activity = activity,
                            title = bioTitle,
                            subtitle = bioSubtitle,
                            negativeButtonText = bioNegative,
                            onSuccess = onBiometricUnlocked,
                            onError = { errorMsg = it },
                        )
                    },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = appString(R.string.security_biometric_title), tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
