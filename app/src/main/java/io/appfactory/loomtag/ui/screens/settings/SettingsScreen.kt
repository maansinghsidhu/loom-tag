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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.loomtag.platform.AccountState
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
    var activeLegalDoc by rememberSaveable { mutableStateOf<LegalDocType?>(null) }

    SettingsListBody(
        state = state,
        onOpenAuth = onOpenAuth,
        onOpenSubscription = onOpenSubscription,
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
        activeLegalDoc = activeLegalDoc,
        onDismissLogout = { showLogoutDialog = false },
        onDismissDelete = { showDeleteDialog = false },
        onDismissClearCache = { showClearCacheDialog = false },
        onDismissImport = { showImportDialog = false },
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
    onRequestLogout: () -> Unit,
    onRequestDelete: () -> Unit,
    onOpenImport: () -> Unit,
    onRequestClearCache: () -> Unit,
    onOpenLegal: (LegalDocType) -> Unit,
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().imePadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = statusTop + 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                WovenTwillHeader(
                    title = "Settings",
                    subtitle = "Distribution: ${DistributionInfo.CHANNEL}",
                )
            }
            state.statusMessage?.let { msg ->
                item {
                    SettingsStatusBanner(
                        message = msg,
                        onDismiss = { viewModel.dispatch(SettingsAction.ClearStatus) },
                    )
                }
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
            settingsTailItems(
                state = state,
                onOpenImport = onOpenImport,
                onRequestClearCache = onRequestClearCache,
                onOpenLegal = onOpenLegal,
                viewModel = viewModel,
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
    item {
        DeveloperPreviewSection(
            tier = state.tier,
            onTogglePro = viewModel::toggleProPreview,
        )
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
    activeLegalDoc: LegalDocType?,
    onDismissLogout: () -> Unit,
    onDismissDelete: () -> Unit,
    onDismissClearCache: () -> Unit,
    onDismissImport: () -> Unit,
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
    activeLegalDoc?.let { doc ->
        LegalInfoSheet(docType = doc, onDismiss = onDismissLegal)
    }
}

@Composable
private fun SettingsStatusBanner(message: String, onDismiss: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(message, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("OK")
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
                text = if (state.supportsCloudAccounts) "Account & Cloud Sync" else "Local Offline Profile",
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
        if (supportsCloudAccounts) {
            "Sign in optionally with Google or email to back up your wardrobe care cards & laundry preferences."
        } else {
            "Open-source build: offline-only with zero trackers or network access. Optional local closet label."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Button(
        onClick = onOpenAuth,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (supportsCloudAccounts) "Sign In / Create Account" else "Set Local Closet Label")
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
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = CircleShape,
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(initialsFor(account.displayName, account.email), style = MaterialTheme.typography.titleMedium)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(account.displayName, style = MaterialTheme.typography.titleSmall)
            Text(account.email, style = TabularBodyStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = "Signed in via ${account.provider}",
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
                Text(if (isSyncing) "Syncing..." else "Sync Now")
            }
        }
        OutlinedButton(onClick = onRequestLogout, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Log Out")
        }
        if (supportsCloudAccounts) {
            TextButton(
                onClick = onRequestDelete,
                colors = ButtonDefaults.textButtonColors(contentColor = LoomTagTheme.semantic.ironRed),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Delete Account")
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
                text = "App Preferences",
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
                        label = { Text(pref.label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            SettingsToggleRow(
                title = "Material You Dynamic Color",
                subtitle = "Optional wallpaper tint (Android 12+); off keeps Linen & Indigo Denim signature.",
                checked = state.preferences.useDynamicColor,
                onCheckedChange = onToggleDynamic,
            )
            SettingsToggleRow(
                title = "Tumbler-Click Haptics",
                subtitle = "Crisp mechanical clicks when snapping care symbols in the correction dial.",
                checked = state.preferences.hapticsEnabled,
                onCheckedChange = onToggleHaptics,
            )
            SettingsToggleRow(
                title = "High-Contrast Label Boost",
                subtitle = "Enhance faded or low-contrast woven labels automatically during scanning.",
                checked = state.preferences.claheEnabled,
                onCheckedChange = onToggleClahe,
            )
            SettingsToggleRow(
                title = "Show Temperatures in Fahrenheit (°F)",
                subtitle = "Display US Fahrenheit conversions alongside ISO Celsius limits.",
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
