package io.appfactory.loomtag.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.loomtag.R
import io.appfactory.loomtag.platform.AuthMethod
import io.appfactory.loomtag.platform.DistributionInfo
import io.appfactory.loomtag.ui.theme.LoomTagTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalInfoSheet(docType: LegalDocType, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(docType.titleRes), style = MaterialTheme.typography.headlineSmall)
            legalParagraphs(docType).forEach { para ->
                Text(para, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_close))
            }
        }
    }
}

@Composable
private fun legalParagraphs(docType: LegalDocType): List<String> = when (docType) {
    LegalDocType.PRIVACY ->
        if (DistributionInfo.IS_FOSS) {
            listOf(
                stringResource(R.string.legal_privacy_foss_p1),
                stringResource(R.string.legal_privacy_foss_p2),
                stringResource(R.string.legal_privacy_foss_p3),
                stringResource(R.string.legal_privacy_foss_p4),
            )
        } else {
            listOf(
                stringResource(R.string.legal_privacy_play_p1),
                stringResource(R.string.legal_privacy_play_p2),
                stringResource(R.string.legal_privacy_play_p3),
                stringResource(R.string.legal_privacy_play_p4),
            )
        }
    LegalDocType.TERMS ->
        listOf(
            stringResource(R.string.legal_terms_p1),
            stringResource(R.string.legal_terms_p2),
            stringResource(R.string.legal_terms_p3),
        )
    LegalDocType.LICENSES ->
        listOf(
            stringResource(R.string.legal_licenses_p1),
            stringResource(R.string.legal_licenses_p2),
            stringResource(
                if (DistributionInfo.IS_FOSS) R.string.legal_licenses_p3_foss else R.string.legal_licenses_p3_play,
            ),
            stringResource(R.string.legal_licenses_p4),
        )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LogoutConfirmDialog(onDismiss: () -> Unit, onConfirmLogout: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_logout_title)) },
        text = {
            Text(
                stringResource(R.string.settings_logout_body),
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmLogout,
                modifier =
                Modifier
                    .heightIn(min = 48.dp)
                    .semantics { testTagsAsResourceId = true }
                    .testTag("dialog_confirm_logout"),
            ) {
                Text(stringResource(R.string.settings_btn_log_out))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
fun DeleteAccountTwoStepDialog(
    accountEmail: String,
    isDeleting: Boolean,
    onDismiss: () -> Unit,
    onConfirmPermanentDelete: () -> Unit,
) {
    var step by rememberSaveable { mutableStateOf(1) }
    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        title = {
            Text(
                stringResource(
                    if (step == 1) R.string.settings_delete_title_step1 else R.string.settings_delete_title_step2,
                ),
            )
        },
        text = {
            Text(
                text =
                if (step == 1) {
                    stringResource(R.string.settings_delete_body_step1, accountEmail)
                } else {
                    stringResource(R.string.settings_delete_body_step2)
                },
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            if (step == 1) {
                Button(
                    onClick = { step = 2 },
                    colors = ButtonDefaults.buttonColors(containerColor = LoomTagTheme.semantic.ironRed),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.action_continue))
                }
            } else {
                Button(
                    onClick = onConfirmPermanentDelete,
                    enabled = !isDeleting,
                    colors = ButtonDefaults.buttonColors(containerColor = LoomTagTheme.semantic.ironRed),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        stringResource(
                            if (isDeleting) R.string.settings_deleting else R.string.settings_delete_forever,
                        ),
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
fun ReauthBeforeDeleteDialog(
    authMethod: AuthMethod,
    errorMessage: String?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onVerifyGoogle: () -> Unit,
    onVerifyPassword: (String) -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(stringResource(R.string.settings_reauth_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_reauth_body, stringResource(authMethod.labelRes)),
                    style = MaterialTheme.typography.bodySmall,
                )
                errorMessage?.let { err ->
                    Surface(
                        color = LoomTagTheme.semantic.ironRedContainer,
                        contentColor = LoomTagTheme.semantic.onIronRedContainer,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(err, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }
                if (authMethod == AuthMethod.EMAIL_PASSWORD) {
                    ReauthPasswordField(
                        password = password,
                        showPassword = showPassword,
                        onPasswordChange = { password = it.take(128) },
                        onToggleVisibility = { showPassword = !showPassword },
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (authMethod == AuthMethod.GOOGLE) onVerifyGoogle() else onVerifyPassword(password)
                },
                enabled = !isBusy && (authMethod == AuthMethod.GOOGLE || password.isNotBlank()),
                colors = ButtonDefaults.buttonColors(containerColor = LoomTagTheme.semantic.ironRed),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    stringResource(
                        if (authMethod == AuthMethod.GOOGLE) {
                            R.string.settings_reauth_verify_google
                        } else {
                            R.string.settings_reauth_verify_delete
                        },
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun ReauthPasswordField(
    password: String,
    showPassword: Boolean,
    onPasswordChange: (String) -> Unit,
    onToggleVisibility: () -> Unit,
) {
    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text(stringResource(R.string.settings_reauth_current_password)) },
        singleLine = true,
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
        trailingIcon = {
            IconButton(onClick = onToggleVisibility) {
                Icon(
                    if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription =
                    stringResource(
                        if (showPassword) R.string.settings_cd_hide_password else R.string.settings_cd_show_password,
                    ),
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ClearCacheConfirmDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_clear_cache_title)) },
        text = {
            Text(
                stringResource(R.string.settings_clear_cache_body),
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier =
                Modifier
                    .heightIn(min = 48.dp)
                    .semantics { testTagsAsResourceId = true }
                    .testTag("dialog_confirm_clear_cache"),
            ) {
                Text(stringResource(R.string.settings_btn_clear_cache))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
fun SettingsImportBackupDialog(onDismiss: () -> Unit, onImport: (String) -> Unit) {
    var raw by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_import_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = raw,
                    onValueChange = { raw = it.take(1_000_000) },
                    label = { Text(stringResource(R.string.settings_import_field_label)) },
                    minLines = 4,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(raw) },
                enabled = raw.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_import))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
