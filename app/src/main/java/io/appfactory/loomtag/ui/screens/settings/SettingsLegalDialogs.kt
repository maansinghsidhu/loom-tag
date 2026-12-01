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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.loomtag.platform.AuthMethod
import io.appfactory.loomtag.platform.DistributionInfo
import io.appfactory.loomtag.ui.theme.LoomTagTheme

enum class LegalDocType(val title: String) {
    PRIVACY("Privacy Policy"),
    TERMS("Terms of Service"),
    LICENSES("Open-Source Licenses"),
}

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
            Text(docType.title, style = MaterialTheme.typography.headlineSmall)
            legalParagraphs(docType).forEach { para ->
                Text(para, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Close")
            }
        }
    }
}

private fun legalParagraphs(docType: LegalDocType): List<String> = when (docType) {
    LegalDocType.PRIVACY ->
        if (DistributionInfo.IS_FOSS) {
            listOf(
                "1. 100% Offline FOSS Guarantee: The open-source LoomTag build removes the Android INTERNET " +
                    "permission completely. No camera frames, care tags, wardrobe cards, or telemetry ever leave " +
                    "your device.",
                "2. Local Storage Only: Your wardrobe care cards, stain timer state, and preferences are stored " +
                    "locally in Android Room and DataStore.",
                "3. Zero Ads & Trackers: LoomTag contains zero analytics SDKs, zero ad networks, and zero " +
                    "third-party tracking.",
                "4. User Data Control: Export or import your wardrobe as JSON anytime, or clear temporary cache " +
                    "from Settings.",
            )
        } else {
            listOf(
                "1. Offline-First Design: Care-symbol scanning, OCR, stain chemistry triage, and wardrobe " +
                    "storage run locally on your device without requiring an account.",
                "2. Optional Cloud Sync: If you opt in to Google Sign-In or Email & Password, your wardrobe " +
                    "snapshot and display preferences are stored privately under your user ID in LoomTag's " +
                    "isolated database (loom-tag).",
                "3. Personal Gemini Key: If you enter a personal Gemini API key, it remains encrypted/excluded " +
                    "from backups on your device and is never uploaded to LoomTag cloud storage.",
                "4. Account & Data Deletion: You can permanently delete your cloud backups and authentication " +
                    "account anytime via Settings -> Delete Account.",
            )
        }
    LegalDocType.TERMS ->
        listOf(
            "1. Garment Care Guidance: LoomTag decodes ISO 3758 / ASTM D5489 care symbols and provides " +
                "chemistry-based stain triage for informational guidance. Always verify worn tags and spot-test " +
                "delicate, dyed, or vintage fabrics in an inconspicuous seam before full treatment.",
            "2. No Warranty: LoomTag is licensed under Apache License 2.0 and provided as-is without liability " +
                "for garment wear, dye transfer, or shrinkage.",
            "3. Subscriptions & Open Source: Core scanning, stain triage, and up to 15 wardrobe cards are free. " +
                "Optional Pro upgrades on Google Play unlock unlimited cards and advanced planners.",
        )
    LegalDocType.LICENSES ->
        listOf(
            "• LoomTag Application — Apache License 2.0",
            "• Jetpack Compose, Room, DataStore, CameraX, Glance — Apache License 2.0",
            if (DistributionInfo.IS_FOSS) {
                "• Tesseract4Android & tessdata_fast (eng.traineddata) — Apache License 2.0"
            } else {
                "• Google ML Kit Text Recognition & Firebase SDKs — Google Play Terms"
            },
            "• Bricolage Grotesque & Figtree Fonts — SIL Open Font License 1.1",
        )
}

@Composable
fun LogoutConfirmDialog(onDismiss: () -> Unit, onConfirmLogout: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Out?") },
        text = {
            Text(
                "Your local wardrobe cards and preferences stay safe on this device. Cloud sync will pause until " +
                    "you sign back in.",
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            Button(onClick = onConfirmLogout, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Log Out")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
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
            Text(if (step == 1) "Delete Cloud Account?" else "Confirm Permanent Deletion")
        },
        text = {
            Text(
                text =
                if (step == 1) {
                    "This will permanently delete your cloud account ($accountEmail) and erase all synced cloud " +
                        "wardrobe backups and synced preferences. On-device local cards remain unless uninstalled."
                } else {
                    "Final confirmation: your cloud account and synced backups cannot be recovered once deleted."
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
                    Text("Continue")
                }
            } else {
                Button(
                    onClick = onConfirmPermanentDelete,
                    enabled = !isDeleting,
                    colors = ButtonDefaults.buttonColors(containerColor = LoomTagTheme.semantic.ironRed),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(if (isDeleting) "Deleting..." else "Delete Forever")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Cancel")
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
        title = { Text("Verify Your Sign-In") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text =
                    "For your security, please verify your ${authMethod.label} sign-in before we delete your " +
                        "cloud backups and account.",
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
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it.take(128) },
                        label = { Text("Current Password") },
                        singleLine = true,
                        visualTransformation =
                        if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions =
                        KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showPassword) "Hide password" else "Show password",
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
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
                Text(if (authMethod == AuthMethod.GOOGLE) "Verify with Google" else "Verify & Delete")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun ClearCacheConfirmDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear Export Cache?") },
        text = {
            Text(
                "Removes temporary exported files from cache. Your saved Digital Wardrobe and preferences are not " +
                    "affected.",
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Clear Cache")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun SettingsImportBackupDialog(onDismiss: () -> Unit, onImport: (String) -> Unit) {
    var raw by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import Wardrobe Backup") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = raw,
                    onValueChange = { raw = it.take(40_000) },
                    label = { Text("Paste exported JSON backup") },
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
                Text("Import")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        },
    )
}
