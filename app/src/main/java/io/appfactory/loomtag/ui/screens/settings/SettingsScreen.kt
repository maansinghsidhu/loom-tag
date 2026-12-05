package io.appfactory.loomtag.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.loomtag.BuildConfig
import io.appfactory.loomtag.R
import io.appfactory.loomtag.platform.AccountState
import io.appfactory.loomtag.platform.AppLocaleManager
import io.appfactory.loomtag.platform.AuthMethod
import io.appfactory.loomtag.platform.DistributionInfo
import io.appfactory.loomtag.ui.components.WovenTwillHeader
import io.appfactory.loomtag.ui.components.initialsFor
import io.appfactory.loomtag.ui.theme.LoomTagTheme
import io.appfactory.loomtag.ui.theme.TabularBodyStyle
import io.appfactory.loomtag.ui.theme.ThemePreference
import java.text.DateFormat
import java.util.Date

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var showImportDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var activeLegalDoc by rememberSaveable { mutableStateOf<LegalDocType?>(null) }

    SettingsListBody(
        state = state,
        onOpenAuth = onOpenAuth,
        onOpenSubscription = onOpenSubscription,
        onOpenLanguagePicker = { showLanguageDialog = true },
        onRequestLogout = { showLogoutDialog = true },
        onRequestDelete = { showDeleteDialog = true },
        onOpenImport = { showImportDialog = true },
        onRequestClearCache = { showClearCacheDialog = true },
        onOpenLegal = { activeLegalDoc = it },
        viewModel = viewModel,
        modifier = modifier,
    )

    SettingsDialogsHost(
        state = state,
        context = context,
        showLogoutDialog = showLogoutDialog,
        showDeleteDialog = showDeleteDialog,
        showClearCacheDialog = showClearCacheDialog,
        showImportDialog = showImportDialog,
        showLanguageDialog = showLanguageDialog,
        activeLegalDoc = activeLegalDoc,
        onDismissLogout = { showLogoutDialog = false },
        onDismissDelete = { showDeleteDialog = false },
        onDismissClearCache = { showClearCacheDialog = false },
        onDismissImport = { showImportDialog = false },
        onDismissLanguage = { showLanguageDialog = false },
        onDismissLegal = { activeLegalDoc = null },
        viewModel = viewModel,
    )
}

@Suppress("LongParameterList")
@Composable
private fun SettingsListBody(
    state: SettingsUiState,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDelete: () -> Unit,
    onOpenImport: () -> Unit,
    onRequestClearCache: () -> Unit,
    onOpenLegal: (LegalDocType) -> Unit,
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val resolvedStatus = state.statusText?.resolve() ?: state.statusMessage
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().imePadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = statusTop + 12.dp, bottom = 72.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                WovenTwillHeader(
                    title = stringResource(R.string.settings_title),
                    subtitle = stringResource(R.string.settings_subtitle_format, DistributionInfo.CHANNEL),
                )
            }
            item {
                AccountAndSyncCard(
                    state = state,
                    onOpenAuth = onOpenAuth,
                    onSyncNow = viewModel::syncNow,
                    onRequestLogout = onRequestLogout,
                    onRequestDelete = onRequestDelete,
                )
            }
            item {
                SubscriptionSummaryCard(
                    tier = state.tier,
                    garmentCount = state.garmentCount,
                    onOpenSubscription = onOpenSubscription,
                )
            }
            item {
                PreferencesCard(
                    state = state,
                    onSelectTheme = { viewModel.dispatch(SettingsAction.SetTheme(it)) },
                    onToggleDynamic = { viewModel.dispatch(SettingsAction.SetDynamicColor(it)) },
                    onToggleHaptics = { viewModel.dispatch(SettingsAction.SetHaptics(it)) },
                    onToggleClahe = { viewModel.dispatch(SettingsAction.SetClahe(it)) },
                    onToggleFahrenheit = { viewModel.dispatch(SettingsAction.SetFahrenheit(it)) },
                )
            }
            item {
                LanguageSectionCard(onOpenLanguagePicker = onOpenLanguagePicker)
            }
            settingsTailItems(
                state = state,
                onOpenImport = onOpenImport,
                onRequestClearCache = onRequestClearCache,
                onOpenLegal = onOpenLegal,
                viewModel = viewModel,
            )
        }
        resolvedStatus?.let { msg ->
            SettingsStatusBanner(
                message = msg,
                onDismiss = { viewModel.dispatch(SettingsAction.ClearStatus) },
                modifier = Modifier.align(Alignment.BottomCenter).imePadding().padding(16.dp),
            )
        }
    }
}

private fun LazyListScope.settingsTailItems(
    state: SettingsUiState,
    onOpenImport: () -> Unit,
    onRequestClearCache: () -> Unit,
    onOpenLegal: (LegalDocType) -> Unit,
    viewModel: SettingsViewModel,
) {
    if (state.supportsByokRemote) {
        item {
            ByokKeyCard(
                savedKey = state.preferences.byokGeminiKey,
                onSaveKey = { viewModel.dispatch(SettingsAction.SetByokKey(it)) },
            )
        }
    }
    item {
        val ctx = LocalContext.current
        DataAndPrivacyCard(
            onExportBackup = { viewModel.exportWardrobeBackup(ctx) },
            onOpenImport = onOpenImport,
            onClearCache = onRequestClearCache,
            onOpenPrivacy = { onOpenLegal(LegalDocType.PRIVACY) },
            onOpenTerms = { onOpenLegal(LegalDocType.TERMS) },
        )
    }
    item {
        val ctx = LocalContext.current
        AboutAndGrowthCard(
            context = ctx,
            onOpenLicenses = { onOpenLegal(LegalDocType.LICENSES) },
        )
    }
    if (BuildConfig.DEBUG || BuildConfig.FLAVOR == "foss") {
        item {
            DeveloperPreviewSection(
                tier = state.tier,
                onTogglePro = viewModel::toggleProPreview,
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun SettingsDialogsHost(
    state: SettingsUiState,
    context: Context,
    showLogoutDialog: Boolean,
    showDeleteDialog: Boolean,
    showClearCacheDialog: Boolean,
    showImportDialog: Boolean,
    showLanguageDialog: Boolean,
    activeLegalDoc: LegalDocType?,
    onDismissLogout: () -> Unit,
    onDismissDelete: () -> Unit,
    onDismissClearCache: () -> Unit,
    onDismissImport: () -> Unit,
    onDismissLanguage: () -> Unit,
    onDismissLegal: () -> Unit,
    viewModel: SettingsViewModel,
) {
    if (showLogoutDialog) {
        LogoutConfirmDialog(
            onDismiss = onDismissLogout,
            onConfirmLogout = {
                onDismissLogout()
                viewModel.signOut()
            },
        )
    }
    if (showDeleteDialog) {
        val email = (state.accountState as? AccountState.SignedIn)?.email.orEmpty()
        DeleteAccountTwoStepDialog(
            accountEmail = email,
            isDeleting = state.isDeletingAccount,
            onDismiss = onDismissDelete,
            onConfirmPermanentDelete = {
                onDismissDelete()
                viewModel.deleteAccount()
            },
        )
    }
    state.reauthChallenge?.let { method ->
        ReauthBeforeDeleteDialog(
            authMethod = method,
            errorMessage = state.reauthError,
            isBusy = state.isDeletingAccount,
            onDismiss = { viewModel.dispatch(SettingsAction.DismissReauthChallenge) },
            onVerifyGoogle = { viewModel.reauthenticateAndDeleteWithGoogle(context.findActivity()) },
            onVerifyPassword = viewModel::reauthenticateAndDeleteWithEmail,
        )
    }
    if (showClearCacheDialog) {
        ClearCacheConfirmDialog(
            onDismiss = onDismissClearCache,
            onConfirm = {
                onDismissClearCache()
                viewModel.clearLocalCache(context)
            },
        )
    }
    if (showImportDialog) {
        SettingsImportBackupDialog(
            onDismiss = onDismissImport,
            onImport = { raw ->
                onDismissImport()
                viewModel.dispatch(SettingsAction.ImportBackup(raw))
            },
        )
    }
    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = onDismissLanguage)
    }
    activeLegalDoc?.let { doc ->
        LegalInfoSheet(docType = doc, onDismiss = onDismissLegal)
    }
}

@Composable
private fun LanguagePickerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val currentTag = AppLocaleManager.getSelectedLocaleTag(context)
    val options =
        listOf(AppLocaleManager.SYSTEM_DEFAULT_TAG to stringResource(R.string.language_system_default)) +
            AppLocaleManager.supportedLocales.map { it.languageTag to it.nativeName }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_language_dialog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for ((tag, label) in options) {
                    val selected = currentTag.equals(tag, ignoreCase = true)
                    Row(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onDismiss()
                                    context.findActivity()?.let { activity ->
                                        AppLocaleManager.setApplicationLocale(activity, tag)
                                    }
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun SettingsStatusBanner(message: String, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.small,
        modifier = modifier.widthIn(max = 720.dp).fillMaxWidth().semantics {
            liveRegion = LiveRegionMode.Polite
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(message, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_ok))
            }
        }
    }
}

@Composable
private fun AccountAndSyncCard(
    state: SettingsUiState,
    onOpenAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text =
                stringResource(
                    if (state.supportsCloudAccounts) {
                        R.string.settings_account_cloud_title
                    } else {
                        R.string.settings_account_local_title
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            when (val account = state.accountState) {
                AccountState.SignedOut ->
                    SignedOutAccountContent(
                        supportsCloudAccounts = state.supportsCloudAccounts,
                        onOpenAuth = onOpenAuth,
                    )
                is AccountState.SignedIn ->
                    SignedInAccountContent(
                        account = account,
                        state = state,
                        onSyncNow = onSyncNow,
                        onRequestLogout = onRequestLogout,
                        onRequestDelete = onRequestDelete,
                    )
            }
        }
    }
}

@Composable
private fun SignedOutAccountContent(supportsCloudAccounts: Boolean, onOpenAuth: () -> Unit) {
    Text(
        text =
        stringResource(
            if (supportsCloudAccounts) {
                R.string.settings_account_cloud_desc
            } else {
                R.string.settings_account_foss_desc
            },
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Button(
        onClick = onOpenAuth,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(
                if (supportsCloudAccounts) {
                    R.string.settings_btn_sign_in_create
                } else {
                    R.string.settings_btn_set_local_label
                },
            ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SignedInAccountContent(
    account: AccountState.SignedIn,
    state: SettingsUiState,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val displayName =
            if (account.authMethod == AuthMethod.LOCAL && account.displayName == "Local Profile") {
                stringResource(R.string.auth_method_local)
            } else {
                account.displayName
            }
        val emailSubtitle =
            if (account.authMethod == AuthMethod.LOCAL) {
                stringResource(R.string.auth_local_email_note)
            } else {
                account.email
            }
        val providerLabel =
            if (account.authMethod == AuthMethod.LOCAL) {
                stringResource(R.string.auth_method_local)
            } else {
                account.provider
            }
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = CircleShape,
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(initialsFor(displayName, emailSubtitle), style = MaterialTheme.typography.titleMedium)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(displayName, style = MaterialTheme.typography.titleSmall)
            Text(emailSubtitle, style = TabularBodyStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = stringResource(R.string.settings_signed_in_via, providerLabel),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
    if (state.isCloudSyncSupported) {
        val syncText =
            state.syncStatus.lastSyncedAtMs?.let { ts ->
                val formatted = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(ts))
                "${state.syncStatus.lastSummary} · $formatted"
            } ?: state.syncStatus.lastSummary
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                Icons.Outlined.CloudDone,
                contentDescription = null,
                tint = LoomTagTheme.semantic.safeMint,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = syncText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    HorizontalDivider()
    SignedInActionButtons(
        isCloudSyncSupported = state.isCloudSyncSupported,
        isSyncing = state.syncStatus.isSyncing,
        supportsCloudAccounts = state.supportsCloudAccounts,
        onSyncNow = onSyncNow,
        onRequestLogout = onRequestLogout,
        onRequestDelete = onRequestDelete,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SignedInActionButtons(
    isCloudSyncSupported: Boolean,
    isSyncing: Boolean,
    supportsCloudAccounts: Boolean,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (isCloudSyncSupported) {
            Button(
                onClick = onSyncNow,
                enabled = !isSyncing,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(if (isSyncing) R.string.settings_syncing else R.string.settings_btn_sync_now))
            }
        }
        OutlinedButton(onClick = onRequestLogout, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.settings_btn_log_out))
        }
        if (supportsCloudAccounts) {
            TextButton(
                onClick = onRequestDelete,
                colors = ButtonDefaults.textButtonColors(contentColor = LoomTagTheme.semantic.ironRed),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.settings_btn_delete_account))
            }
        }
    }
}

@Suppress("LongParameterList")
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreferencesCard(
    state: SettingsUiState,
    onSelectTheme: (ThemePreference) -> Unit,
    onToggleDynamic: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleClahe: (Boolean) -> Unit,
    onToggleFahrenheit: (Boolean) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.settings_prefs_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ThemePreference.entries.forEach { pref ->
                    FilterChip(
                        selected = state.preferences.themePreference == pref,
                        onClick = { onSelectTheme(pref) },
                        label = { Text(stringResource(pref.labelRes)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            SettingsToggleRow(
                title = stringResource(R.string.settings_dynamic_color_title),
                subtitle = stringResource(R.string.settings_dynamic_color_subtitle),
                checked = state.preferences.useDynamicColor,
                onCheckedChange = onToggleDynamic,
            )
            SettingsToggleRow(
                title = stringResource(R.string.settings_haptics_title),
                subtitle = stringResource(R.string.settings_haptics_subtitle),
                checked = state.preferences.hapticsEnabled,
                onCheckedChange = onToggleHaptics,
            )
            SettingsToggleRow(
                title = stringResource(R.string.settings_clahe_title),
                subtitle = stringResource(R.string.settings_clahe_subtitle),
                checked = state.preferences.claheEnabled,
                onCheckedChange = onToggleClahe,
            )
            SettingsToggleRow(
                title = stringResource(R.string.settings_fahrenheit_title),
                subtitle = stringResource(R.string.settings_fahrenheit_subtitle),
                checked = state.preferences.useFahrenheit,
                onCheckedChange = onToggleFahrenheit,
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
