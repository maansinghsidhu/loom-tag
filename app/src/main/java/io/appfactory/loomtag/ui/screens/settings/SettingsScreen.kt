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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.loomtag.platform.AccountState
import io.appfactory.loomtag.platform.AppTier
import io.appfactory.loomtag.platform.DistributionInfo
import io.appfactory.loomtag.ui.components.WovenTwillHeader
import io.appfactory.loomtag.ui.theme.TabularBodyStyle
import io.appfactory.loomtag.ui.theme.ThemePreference

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().statusBarsPadding().imePadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                WovenTwillHeader(
                    title = "Settings & Tier Preview",
                    subtitle = "Distribution: ${DistributionInfo.CHANNEL}",
                )
            }
            item {
                TierPreviewCard(
                    tier = state.tier,
                    isBillingLive = state.isBillingLive,
                    onTogglePro = viewModel::toggleProPreview,
                )
            }
            item {
                AccountCard(
                    state = state,
                    onSignIn = { viewModel.signIn(context.findActivity()) },
                    onSignOut = viewModel::signOut,
                    onDismissMessage = viewModel::clearStatus,
                )
            }
            item {
                AppearanceCard(
                    state = state,
                    onSelectTheme = viewModel::setThemePreference,
                    onToggleDynamic = viewModel::setUseDynamicColor,
                    onToggleHaptics = viewModel::setHapticsEnabled,
                )
            }
            if (state.supportsByokRemote) {
                item {
                    ByokKeyCard(
                        savedKey = state.preferences.byokGeminiKey,
                        onSaveKey = viewModel::setByokKey,
                    )
                }
            }
            item { PrivacyCard() }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun TierPreviewCard(tier: AppTier, isBillingLive: Boolean, onTogglePro: (Boolean) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(value = tier == AppTier.PRO, role = Role.Switch, onValueChange = onTogglePro),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                    Column {
                        Text(
                            text = if (tier == AppTier.PRO) "Pro Preview Active" else "Free Tier Active",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Billing Live: $isBillingLive (Free <-> Pro runtime preview)",
                            style = TabularBodyStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = tier == AppTier.PRO,
                    onCheckedChange = null,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
            HorizontalDivider()
            Text(
                text =
                "Free: Macro camera + CLAHE + Torch, full ISO 3758 decoder & glossary, " +
                    "Stain x Fabric triage, 15 wardrobe cards, Glance widget & timer notifications.",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text =
                "Pro: Multi-Tag & Fiber-Blend parser, Smart Laundry Load Compatibility Checker, " +
                    "unlimited wardrobe + seasonal checklists + JSON/Markdown backup, Complex Stain Advisor.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AccountCard(
    state: SettingsUiState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onDismissMessage: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Optional Account & Sync", style = MaterialTheme.typography.titleMedium)
            Text(
                text =
                if (DistributionInfo.IS_FOSS) {
                    "100% FOSS build: zero Google Play Services or Firebase SDKs. Optional local profile only."
                } else {
                    "Optional Google Sign-In + Firebase Auth (configured: ${state.isFirebaseConfigured})."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.statusMessage?.let { msg ->
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = onDismissMessage) { Text("OK") }
                    }
                }
            }
            when (val account = state.accountState) {
                AccountState.SignedOut ->
                    Button(onClick = onSignIn, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (DistributionInfo.IS_FOSS) "Activate Local Profile" else "Sign in with Google")
                    }
                is AccountState.SignedIn -> {
                    Text("${account.displayName} (${account.provider})", style = MaterialTheme.typography.titleSmall)
                    Text(account.email, style = TabularBodyStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Sign Out")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceCard(
    state: SettingsUiState,
    onSelectTheme: (ThemePreference) -> Unit,
    onToggleDynamic: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Loom Palette & Tactile Feel", style = MaterialTheme.typography.titleMedium)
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

@Composable
private fun ByokKeyCard(savedKey: String, onSaveKey: (String) -> Unit) {
    var keyInput by rememberSaveable(savedKey) { mutableStateOf(savedKey) }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Optional BYOK Gemini Advisor (Play)", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                label = { Text("Gemini API Key (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = { onSaveKey(keyInput) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Save Local Key")
            }
        }
    }
}

@Composable
private fun PrivacyCard() {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.Shield, contentDescription = null)
                Text("Offline Privacy Guarantee", style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text =
                "Core care-symbol vision, stain chemistry, wardrobe cards, and load compatibility run 100% " +
                    "on-device with zero ads and zero trackers. Always spot-test delicate vintage garments.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
