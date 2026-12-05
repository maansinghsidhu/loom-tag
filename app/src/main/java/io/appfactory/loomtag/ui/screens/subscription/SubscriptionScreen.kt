package io.appfactory.loomtag.ui.screens.subscription

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.loomtag.BuildConfig
import io.appfactory.loomtag.R
import io.appfactory.loomtag.platform.AppTier
import io.appfactory.loomtag.platform.BillingPlan
import io.appfactory.loomtag.platform.DistributionInfo
import io.appfactory.loomtag.ui.components.LoomWovenTagHero
import io.appfactory.loomtag.ui.screens.settings.LegalDocType
import io.appfactory.loomtag.ui.screens.settings.LegalInfoSheet
import io.appfactory.loomtag.ui.screens.settings.SettingsAction
import io.appfactory.loomtag.ui.screens.settings.SettingsViewModel
import io.appfactory.loomtag.ui.theme.LoomTagTheme
import io.appfactory.loomtag.ui.theme.TabularBodyStyle

@Composable
fun SubscriptionScreen(viewModel: SettingsViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selectedPlan by rememberSaveable(state.selectedPlan) { mutableStateOf(state.selectedPlan) }
    var activeLegalDoc by rememberSaveable { mutableStateOf<LegalDocType?>(null) }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val resolvedStatus = state.statusText?.resolve() ?: state.statusMessage
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = statusTop + 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SubscriptionTopBar(onBack = onBack) }
            item {
                val isPro = state.tier == AppTier.PRO
                LoomWovenTagHero(
                    title =
                    stringResource(
                        if (isPro) R.string.plans_hero_pro_title else R.string.plans_hero_free_title,
                    ),
                    subtitle =
                    stringResource(
                        if (isPro) R.string.plans_hero_pro_subtitle else R.string.plans_hero_free_subtitle,
                    ),
                )
            }
            resolvedStatus?.let { msg ->
                item {
                    Surface(
                        color = LoomTagTheme.semantic.safeMintContainer,
                        contentColor = LoomTagTheme.semantic.onSafeMintContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            TextButton(
                                onClick = { viewModel.dispatch(SettingsAction.ClearStatus) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(stringResource(R.string.action_ok))
                            }
                        }
                    }
                }
            }
            item { FeatureComparisonCard() }
            item {
                PlanSelectorSection(
                    selectedPlan = selectedPlan,
                    isProActive = state.tier == AppTier.PRO,
                    onSelectPlan = { selectedPlan = it },
                    onActivatePlan = { viewModel.dispatch(SettingsAction.ActivatePlan(selectedPlan)) },
                )
            }
            item {
                PlanUtilityActions(
                    onRestorePurchases = { viewModel.dispatch(SettingsAction.RestorePurchases) },
                    onManagePlaySubscription = { openPlaySubscriptions(context) },
                    onOpenPrivacy = { activeLegalDoc = LegalDocType.PRIVACY },
                    onOpenTerms = { activeLegalDoc = LegalDocType.TERMS },
                )
            }
        }
    }

    activeLegalDoc?.let { doc ->
        LegalInfoSheet(docType = doc, onDismiss = { activeLegalDoc = null })
    }
}

@Composable
private fun SubscriptionTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
        Text(
            text = stringResource(R.string.plans_top_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun FeatureComparisonCard() {
    val freeAndPro = stringResource(R.string.plans_avail_free_pro)
    val cardsAvail = stringResource(R.string.plans_avail_cards)
    val proOnly = stringResource(R.string.plans_avail_pro)
    val rows =
        listOf(
            Triple(stringResource(R.string.plans_feature_1), freeAndPro, false),
            Triple(stringResource(R.string.plans_feature_2), freeAndPro, false),
            Triple(stringResource(R.string.plans_feature_3), freeAndPro, false),
            Triple(stringResource(R.string.plans_feature_4), freeAndPro, false),
            Triple(stringResource(R.string.plans_feature_5), cardsAvail, false),
            Triple(stringResource(R.string.plans_feature_6), proOnly, true),
            Triple(stringResource(R.string.plans_feature_7), proOnly, true),
            Triple(stringResource(R.string.plans_feature_8), proOnly, true),
            Triple(stringResource(R.string.plans_feature_9), proOnly, true),
        )
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.plans_comparison_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            HorizontalDivider()
            rows.forEachIndexed { idx, (feature, availability, isProBadge) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = null,
                            tint = LoomTagTheme.semantic.safeMint,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(feature, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        text = availability,
                        style = TabularBodyStyle,
                        textAlign = TextAlign.End,
                        color =
                        if (isProBadge) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.widthIn(max = 148.dp),
                    )
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun PlanSelectorSection(
    selectedPlan: BillingPlan,
    isProActive: Boolean,
    onSelectPlan: (BillingPlan) -> Unit,
    onActivatePlan: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.plans_choose_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        BillingPlan.entries.forEach { plan ->
            BillingPlanRow(
                plan = plan,
                selected = plan == selectedPlan,
                onSelect = { onSelectPlan(plan) },
            )
        }
        Button(
            onClick = onActivatePlan,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (isProActive) {
                    stringResource(R.string.plans_switch_preview, stringResource(selectedPlan.titleRes))
                } else {
                    stringResource(R.string.plans_unlock_pro, selectedPlan.priceLabel)
                },
            )
        }
    }
}

@Composable
private fun BillingPlanRow(plan: BillingPlan, selected: Boolean, onSelect: () -> Unit) {
    Surface(
        color =
        if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        shape = MaterialTheme.shapes.medium,
        border =
        BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(plan.titleRes), style = MaterialTheme.typography.titleMedium)
                    plan.badgeRes?.let { badgeRes ->
                        Surface(
                            color = LoomTagTheme.semantic.safeMintContainer,
                            shape = MaterialTheme.shapes.extraSmall,
                        ) {
                            Text(
                                text = stringResource(badgeRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = LoomTagTheme.semantic.onSafeMintContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(plan.periodLabelRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(plan.priceLabel, style = TabularBodyStyle, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanUtilityActions(
    onRestorePurchases: () -> Unit,
    onManagePlaySubscription: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = onRestorePurchases, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.plans_btn_restore))
            }
            if (!DistributionInfo.IS_FOSS) {
                OutlinedButton(onClick = onManagePlaySubscription, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.plans_btn_manage))
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            TextButton(onClick = onOpenPrivacy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_btn_privacy_policy))
            }
            TextButton(onClick = onOpenTerms, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_btn_terms))
            }
        }
    }
}

private fun openPlaySubscriptions(context: Context) {
    val uri = Uri.parse("https://play.google.com/store/account/subscriptions?package=${BuildConfig.APPLICATION_ID}")
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
        .onFailure { err ->
            if (err !is ActivityNotFoundException) return
        }
}
