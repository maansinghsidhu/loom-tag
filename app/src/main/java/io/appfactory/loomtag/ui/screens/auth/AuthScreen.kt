package io.appfactory.loomtag.ui.screens.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.loomtag.ui.components.LoomWovenTagHero
import io.appfactory.loomtag.ui.theme.LoomTagTheme

@Composable
fun AuthScreen(viewModel: AuthViewModel, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showForgotDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.authCompleted) {
        if (state.authCompleted) {
            viewModel.consumeCompletion()
            onDone()
        }
    }

    AuthScreenBody(
        state = state,
        onBack = onDone,
        onGoogleContinue = { viewModel.continueWithGoogle(context.findActivity()) },
        onOpenForgot = { showForgotDialog = true },
        viewModel = viewModel,
        modifier = modifier,
    )

    if (showForgotDialog) {
        ForgotPasswordDialog(
            initialEmail = state.email,
            onDismiss = { showForgotDialog = false },
            onSendReset = { email ->
                showForgotDialog = false
                viewModel.sendPasswordReset(email)
            },
        )
    }
}

@Composable
private fun AuthScreenBody(
    state: AuthUiState,
    onBack: () -> Unit,
    onGoogleContinue: () -> Unit,
    onOpenForgot: () -> Unit,
    viewModel: AuthViewModel,
    modifier: Modifier = Modifier,
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxSize().navigationBarsPadding().imePadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = statusTop + 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { AuthTopBar(onBack = onBack) }
            item {
                LoomWovenTagHero(
                    title = if (state.supportsCloudAccounts) "Optional Cloud Backup" else "Offline-First Privacy",
                    subtitle =
                    if (state.supportsCloudAccounts) {
                        "Back up garment care cards & preferences across devices. Core scanning never requires sign-in."
                    } else {
                        "Open-source build: zero internet access, zero trackers, and 100% local Room storage."
                    },
                )
            }
            if (!state.supportsCloudAccounts) {
                item {
                    FossOfflineProfileCard(
                        displayName = state.displayName,
                        onDisplayNameChange = viewModel::updateDisplayName,
                        onSaveLocal = viewModel::submitEmailAuth,
                        onContinueOffline = onBack,
                    )
                }
            } else {
                item {
                    AuthFeedbackBanners(errorMessage = state.errorMessage, infoMessage = state.infoMessage)
                }
                item {
                    GoogleContinueCard(
                        isSubmitting = state.isSubmitting,
                        isFirebaseConfigured = state.isFirebaseConfigured,
                        onClick = onGoogleContinue,
                    )
                }
                item {
                    EmailAuthCard(
                        state = state,
                        onModeChange = viewModel::setMode,
                        onDisplayNameChange = viewModel::updateDisplayName,
                        onEmailChange = viewModel::updateEmail,
                        onPasswordChange = viewModel::updatePassword,
                        onTogglePasswordVisibility = viewModel::togglePasswordVisibility,
                        onSubmit = viewModel::submitEmailAuth,
                        onOpenForgot = onOpenForgot,
                    )
                }
                item {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text("Continue Offline (Not Now)")
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
        }
        Text(
            text = "Account",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Skip")
        }
    }
}

@Composable
private fun AuthFeedbackBanners(errorMessage: String?, infoMessage: String?) {
    val semantic = LoomTagTheme.semantic
    errorMessage?.let { msg ->
        Surface(
            color = semantic.ironRedContainer,
            contentColor = semantic.onIronRedContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
        }
    }
    infoMessage?.let { msg ->
        Surface(
            color = semantic.safeMintContainer,
            contentColor = semantic.onSafeMintContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
        }
    }
}

@Composable
private fun GoogleContinueCard(
    isSubmitting: Boolean,
    isFirebaseConfigured: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("1-Tap Cloud Sync", style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text =
                if (isFirebaseConfigured) {
                    "Sign in with Google for encrypted cloud wardrobe backup."
                } else {
                    "Cloud services are in local preview mode on this build — test sign-in anytime."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onClick,
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Continue with Google")
            }
            if (isSubmitting) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun EmailAuthCard(
    state: AuthUiState,
    onModeChange: (AuthMode) -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSubmit: () -> Unit,
    onOpenForgot: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = state.mode == AuthMode.SIGN_IN,
                    onClick = { onModeChange(AuthMode.SIGN_IN) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Sign In", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = state.mode == AuthMode.CREATE_ACCOUNT,
                    onClick = { onModeChange(AuthMode.CREATE_ACCOUNT) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Create Account", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (state.mode == AuthMode.CREATE_ACCOUNT) {
                OutlinedTextField(
                    value = state.displayName,
                    onValueChange = onDisplayNameChange,
                    label = { Text("Display Name (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            EmailPasswordFields(
                state = state,
                onEmailChange = onEmailChange,
                onPasswordChange = onPasswordChange,
                onTogglePasswordVisibility = onTogglePasswordVisibility,
                onSubmit = onSubmit,
                onOpenForgot = onOpenForgot,
            )
        }
    }
}

@Composable
private fun EmailPasswordFields(
    state: AuthUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSubmit: () -> Unit,
    onOpenForgot: () -> Unit,
) {
    OutlinedTextField(
        value = state.email,
        onValueChange = onEmailChange,
        label = { Text("Email Address") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = state.password,
        onValueChange = onPasswordChange,
        label = {
            Text(if (state.mode == AuthMode.CREATE_ACCOUNT) "Password (6+ chars)" else "Password")
        },
        singleLine = true,
        visualTransformation =
        if (state.isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
        trailingIcon = {
            IconButton(onClick = onTogglePasswordVisibility) {
                Icon(
                    imageVector =
                    if (state.isPasswordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (state.isPasswordVisible) "Hide password" else "Show password",
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.mode == AuthMode.SIGN_IN) {
            TextButton(onClick = onOpenForgot, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Forgot Password?")
            }
        } else {
            Spacer(Modifier.width(1.dp))
        }
        Button(
            onClick = onSubmit,
            enabled = !state.isSubmitting,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (state.mode == AuthMode.SIGN_IN) "Sign In" else "Create Account")
        }
    }
}

@Composable
private fun FossOfflineProfileCard(
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    onSaveLocal: () -> Unit,
    onContinueOffline: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Shield, contentDescription = null, tint = LoomTagTheme.semantic.safeMint)
                Text("100% Local FOSS Edition", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text =
                "This open-source edition removes network permissions and cloud SDKs completely. " +
                    "Use JSON Backup in Wardrobe or Settings to move your care cards between devices.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()
            OutlinedTextField(
                value = displayName,
                onValueChange = onDisplayNameChange,
                label = { Text("Local Closet Label (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onSaveLocal,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("Save Label")
                }
                OutlinedButton(
                    onClick = onContinueOffline,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("Continue Offline")
                }
            }
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    onDismiss: () -> Unit,
    onSendReset: (String) -> Unit,
) {
    var email by rememberSaveable(initialEmail) { mutableStateOf(initialEmail) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Enter your account email and we will send a password reset link.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.take(120) },
                    label = { Text("Email Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSendReset(email) },
                enabled = email.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Send Reset Link")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        },
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
