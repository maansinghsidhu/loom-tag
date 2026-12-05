package io.appfactory.loomtag

import android.app.Activity
import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import io.appfactory.loomtag.data.local.GarmentEntity
import io.appfactory.loomtag.domain.care.CareCategory
import io.appfactory.loomtag.domain.care.CareTag
import io.appfactory.loomtag.domain.wardrobe.GarmentCard
import io.appfactory.loomtag.domain.wardrobe.WashCycleTag
import io.appfactory.loomtag.platform.AccountAuthRepository
import io.appfactory.loomtag.platform.AccountState
import io.appfactory.loomtag.platform.AppTier
import io.appfactory.loomtag.platform.AuthMethod
import io.appfactory.loomtag.platform.BillingPlan
import io.appfactory.loomtag.platform.CloudSyncRepository
import io.appfactory.loomtag.platform.CloudSyncResult
import io.appfactory.loomtag.platform.CloudSyncStatus
import io.appfactory.loomtag.platform.DeleteAccountResult
import io.appfactory.loomtag.platform.EntitlementSource
import io.appfactory.loomtag.platform.LocalPreviewEntitlementRepository
import io.appfactory.loomtag.ui.screens.auth.AuthMode
import io.appfactory.loomtag.ui.screens.auth.AuthViewModel
import io.appfactory.loomtag.ui.screens.settings.SettingsViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows

@RunWith(RobolectricTestRunner::class)
class EntitlementBillingPlanTest {
    @Test
    fun activatePlanPreview_lifetime_unlocksProPersistsAcrossReReadAndRestores() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val writer = LocalPreviewEntitlementRepository(context, backgroundScope)

        val activationMsg = writer.activatePlanPreview(BillingPlan.LIFETIME)
        assertTrue(activationMsg.contains("Lifetime"))
        assertEquals(AppTier.PRO, writer.tier.value)
        assertEquals(BillingPlan.LIFETIME, writer.selectedPlan.value)
        assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, writer.source.value)

        val reader = LocalPreviewEntitlementRepository(context, backgroundScope)
        reader.refreshEntitlements()
        assertEquals(AppTier.PRO, reader.tier.value)
        assertEquals(BillingPlan.LIFETIME, reader.selectedPlan.value)

        val restoreMsg = reader.restorePurchases()
        assertTrue(restoreMsg.contains("Lifetime"))
        assertTrue(restoreMsg.contains("Restored active LoomTag Pro"))

        reader.setPreviewTier(AppTier.FREE)
    }
}

@RunWith(RobolectricTestRunner::class)
class AuthViewModelValidationTest {
    @Test
    fun authViewModel_rejectsBlankInvalidEmailAndShortPassword() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val viewModel = AuthViewModel(AppContainer(context))
        val collectorScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        collectorScope.launch { viewModel.uiState.collect {} }

        try {
            viewModel.updateEmail("")
            viewModel.submitEmailAuth()
            val blankEmailState = awaitUiState(viewModel.uiState) { it.errorMessage != null }
            assertEquals("Enter a valid email address.", blankEmailState.errorMessage)

            viewModel.updateEmail("not-an-email")
            viewModel.submitEmailAuth()
            val invalidEmailState = awaitUiState(viewModel.uiState) { it.errorMessage != null }
            assertEquals("Enter a valid email address.", invalidEmailState.errorMessage)

            viewModel.updateEmail("alex@loomtag.io")
            viewModel.updatePassword("")
            viewModel.submitEmailAuth()
            val blankPassState = awaitUiState(viewModel.uiState) { it.errorMessage != null }
            assertEquals("Enter your password.", blankPassState.errorMessage)

            viewModel.setMode(AuthMode.CREATE_ACCOUNT)
            viewModel.updatePassword("12345")
            viewModel.submitEmailAuth()
            val shortPassState = awaitUiState(viewModel.uiState) {
                it.mode == AuthMode.CREATE_ACCOUNT && it.errorMessage != null
            }
            assertEquals("Choose a password with at least 6 characters.", shortPassState.errorMessage)
        } finally {
            collectorScope.cancel()
        }
    }

    @Test
    fun authViewModel_switchesModeTogglesVisibilityAndRejectsBlankReset() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val viewModel = AuthViewModel(AppContainer(context))
        val collectorScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        collectorScope.launch { viewModel.uiState.collect {} }

        try {
            viewModel.setMode(AuthMode.CREATE_ACCOUNT)
            val createState = awaitUiState(viewModel.uiState) { it.mode == AuthMode.CREATE_ACCOUNT }
            assertEquals(AuthMode.CREATE_ACCOUNT, createState.mode)

            viewModel.setMode(AuthMode.SIGN_IN)
            val signInState = awaitUiState(viewModel.uiState) { it.mode == AuthMode.SIGN_IN }
            assertEquals(AuthMode.SIGN_IN, signInState.mode)

            assertFalse(signInState.isPasswordVisible)
            viewModel.togglePasswordVisibility()
            val visibleState = awaitUiState(viewModel.uiState) { it.isPasswordVisible }
            assertTrue(visibleState.isPasswordVisible)

            viewModel.togglePasswordVisibility()
            val hiddenState = awaitUiState(viewModel.uiState) { !it.isPasswordVisible }
            assertFalse(hiddenState.isPasswordVisible)

            viewModel.sendPasswordReset("   ")
            val resetErrorState = awaitUiState(viewModel.uiState) { it.errorMessage != null }
            assertEquals("Enter your email address to reset your password.", resetErrorState.errorMessage)
        } finally {
            collectorScope.cancel()
        }
    }

    @Test
    fun authViewModel_saveOfflineProfile_succeedsWithoutEmailOrPasswordAndGarmentEntityPreservesCommas() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val viewModel = AuthViewModel(AppContainer(context))
        val collectorScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        collectorScope.launch { viewModel.uiState.collect {} }

        try {
            viewModel.updateDisplayName("Winter Closet")
            viewModel.saveOfflineProfile()
            val completed = awaitUiState(viewModel.uiState) { it.authCompleted }
            assertTrue(completed.authCompleted)
            assertNull(completed.errorMessage)
            val signedIn = completed.accountState as AccountState.SignedIn
            assertEquals("Winter Closet", signedIn.displayName)
            assertEquals(AuthMethod.LOCAL, signedIn.authMethod)
        } finally {
            collectorScope.cancel()
        }

        val card =
            GarmentCard(
                id = 1L,
                name = "Wool Coat",
                brandOrNote = "",
                categoryLabel = "Outerwear",
                cycleTag = WashCycleTag.EVERYDAY_40,
                tag = CareTag(),
                seasonalCheckedIds = setOf("air_out,cedar", "moth_check"),
                updatedAtEpochMs = 1_000L,
            )
        val roundTripped = GarmentEntity.fromDomain(card).toDomain()
        assertEquals(setOf("air_out,cedar", "moth_check"), roundTripped.seasonalCheckedIds)
    }
}

@RunWith(RobolectricTestRunner::class)
class SettingsViewModelAccountTest {
    private val signedInUser =
        AccountState.SignedIn(
            uid = "user-123",
            displayName = "Alex Merino",
            email = "alex@loomtag.io",
            provider = "Email",
            isPreviewSession = false,
            authMethod = AuthMethod.EMAIL_PASSWORD,
        )

    @Test
    fun signOut_clearsSessionWithoutWipingLocalWardrobe() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        runBlocking {
            container.wardrobeRepository.save(
                GarmentCard(
                    name = "Indigo Selvedge Jacket",
                    categoryLabel = "Outerwear",
                    cycleTag = WashCycleTag.DARKS_COLD,
                    tag = CareTag(symbols = mapOf(CareCategory.WASH to "wash_30")),
                    updatedAtEpochMs = 1_700_000_000_000L,
                ),
                AppTier.FREE,
            )
        }
        val events = mutableListOf<String>()
        val fakeAuth = FakeAccountAuthRepository(signedInUser, events)
        val fakeSync = FakeCloudSyncRepository(events)
        val viewModel = SettingsViewModel(container, fakeAuth, fakeSync)
        val collectorScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        collectorScope.launch { viewModel.uiState.collect {} }

        try {
            awaitUiState(viewModel.uiState) { it.accountState == signedInUser && it.garmentCount == 1 }
            viewModel.signOut()
            val signedOutState =
                awaitUiState(viewModel.uiState) {
                    it.accountState == AccountState.SignedOut && it.statusMessage != null
                }
            assertEquals(AccountState.SignedOut, signedOutState.accountState)
            assertEquals(0, fakeSync.deleteUserDataCalls)
            assertEquals(1, fakeSync.clearMetadataCalls)
            assertEquals(listOf("auth_sign_out", "cloud_clear_local_metadata"), events)

            val remaining = runBlocking { container.wardrobeRepository.garments.first() }
            assertEquals(1, remaining.size)
            assertEquals("Indigo Selvedge Jacket", remaining.first().name)
        } finally {
            collectorScope.cancel()
        }
    }

    @Test
    fun deleteAccount_happyPath_deletesCloudDataBeforeAuthUserAndClearsSession() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val events = mutableListOf<String>()
        val fakeAuth = FakeAccountAuthRepository(signedInUser, events)
        val fakeSync = FakeCloudSyncRepository(events)
        val viewModel = SettingsViewModel(AppContainer(context), fakeAuth, fakeSync)
        val collectorScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        collectorScope.launch { viewModel.uiState.collect {} }

        try {
            awaitUiState(viewModel.uiState) { it.accountState == signedInUser }
            viewModel.deleteAccount()
            val deletedState =
                awaitUiState(viewModel.uiState) {
                    it.accountState == AccountState.SignedOut &&
                        !it.isDeletingAccount &&
                        it.statusMessage != null
                }
            assertEquals(AccountState.SignedOut, deletedState.accountState)
            assertEquals(1, fakeSync.deleteUserDataCalls)
            assertEquals(1, fakeSync.clearMetadataCalls)
            assertEquals(
                listOf("cloud_delete_all_user_data", "auth_delete_user", "cloud_clear_local_metadata"),
                events,
            )
        } finally {
            collectorScope.cancel()
        }
    }

    @Test
    fun deleteAccount_requiresRecentLogin_reauthsThenDeletesCloudAuthAndSession() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val events = mutableListOf<String>()
        val fakeAuth =
            FakeAccountAuthRepository(signedInUser, events).apply {
                requiresRecentLoginBeforeDelete = true
            }
        val fakeSync = FakeCloudSyncRepository(events)
        val viewModel = SettingsViewModel(AppContainer(context), fakeAuth, fakeSync)
        val collectorScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        collectorScope.launch { viewModel.uiState.collect {} }

        try {
            awaitUiState(viewModel.uiState) { it.accountState == signedInUser }
            viewModel.deleteAccount()
            val challengeState =
                awaitUiState(viewModel.uiState) {
                    it.reauthChallenge == AuthMethod.EMAIL_PASSWORD && !it.isDeletingAccount
                }
            assertEquals(AuthMethod.EMAIL_PASSWORD, challengeState.reauthChallenge)
            assertEquals(0, fakeSync.deleteUserDataCalls)
            assertEquals(0, fakeSync.clearMetadataCalls)
            assertEquals(signedInUser, fakeAuth.accountState.value)
            assertEquals(listOf("auth_requires_recent_login"), events)

            viewModel.reauthenticateAndDeleteWithEmail("secret")
            val deletedState =
                awaitUiState(viewModel.uiState) {
                    it.accountState == AccountState.SignedOut &&
                        it.reauthChallenge == null &&
                        !it.isDeletingAccount
                }
            assertNull(deletedState.reauthChallenge)
            assertNull(deletedState.reauthError)
            assertEquals(1, fakeSync.deleteUserDataCalls)
            assertEquals(1, fakeSync.clearMetadataCalls)
            assertEquals(
                listOf(
                    "auth_requires_recent_login",
                    "reauth_email",
                    "cloud_delete_all_user_data",
                    "auth_delete_user",
                    "cloud_clear_local_metadata",
                ),
                events,
            )
        } finally {
            collectorScope.cancel()
        }
    }
}

private class FakeAccountAuthRepository(initialAccount: AccountState, private val events: MutableList<String>) :
    AccountAuthRepository {
    private val _accountState = MutableStateFlow(initialAccount)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = true
    override val supportsCloudAccounts: Boolean = true
    var requiresRecentLoginBeforeDelete: Boolean = false
    private val expectedPassword: String = "secret"

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException())

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException())

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = Result.failure(UnsupportedOperationException())

    override suspend fun saveLocalProfile(displayName: String): Result<AccountState.SignedIn> {
        val local =
            AccountState.SignedIn(
                uid = "local-profile",
                displayName = displayName.trim().ifEmpty { "Local Profile" },
                email = "Stored on this device only",
                provider = "Offline Profile",
                isPreviewSession = true,
                authMethod = AuthMethod.LOCAL,
            )
        _accountState.value = local
        return Result.success(local)
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> {
        events += "reauth_email"
        return if (password == expectedPassword) {
            requiresRecentLoginBeforeDelete = false
            Result.success(Unit)
        } else {
            Result.failure(IllegalArgumentException("Incorrect password."))
        }
    }

    override suspend fun signOut() {
        events += "auth_sign_out"
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        onBeforeDeleteAuthUser: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val current = _accountState.value as? AccountState.SignedIn
        return when {
            current == null -> DeleteAccountResult.Deleted
            requiresRecentLoginBeforeDelete -> {
                events += "auth_requires_recent_login"
                DeleteAccountResult.RequiresRecentLogin(
                    authMethod = current.authMethod,
                    message = "Please verify your ${current.authMethod.label} sign-in before deleting your account.",
                )
            }
            else -> {
                val cleanup = onBeforeDeleteAuthUser(current.uid)
                if (cleanup.isFailure) {
                    DeleteAccountResult.Failure("Cloud cleanup failed.")
                } else {
                    events += "auth_delete_user"
                    _accountState.value = AccountState.SignedOut
                    DeleteAccountResult.Deleted
                }
            }
        }
    }
}

private class FakeCloudSyncRepository(private val events: MutableList<String>) : CloudSyncRepository {
    private val _syncStatus = MutableStateFlow(CloudSyncStatus(lastSyncedAtMs = 1_000L, lastSummary = "Synced"))
    override val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()
    override val isCloudSyncSupported: Boolean = true
    var deleteUserDataCalls: Int = 0
    var clearMetadataCalls: Int = 0

    override suspend fun syncNow(account: AccountState.SignedIn): CloudSyncResult =
        CloudSyncResult.Success(uploadedCount = 0, restoredCount = 0, syncedAtMs = 2_000L)

    override suspend fun deleteAllUserData(account: AccountState.SignedIn): Result<Unit> {
        deleteUserDataCalls++
        events += "cloud_delete_all_user_data"
        return Result.success(Unit)
    }

    override suspend fun clearLocalSyncMetadata() {
        clearMetadataCalls++
        events += "cloud_clear_local_metadata"
        _syncStatus.value = CloudSyncStatus()
    }
}

private fun <T> awaitUiState(flow: StateFlow<T>, predicate: (T) -> Boolean): T {
    val deadline = System.currentTimeMillis() + 5_000L
    while (System.currentTimeMillis() < deadline) {
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        val current = flow.value
        if (predicate(current)) return current
        Thread.sleep(15)
    }
    return flow.value.also {
        assertTrue("Timed out waiting for expected UI state: $it", predicate(it))
    }
}
