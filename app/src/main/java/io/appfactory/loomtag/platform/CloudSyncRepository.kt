package io.appfactory.loomtag.platform

import kotlinx.coroutines.flow.StateFlow

data class CloudSyncStatus(
    val lastSyncedAtMs: Long? = null,
    val isSyncing: Boolean = false,
    val lastSummary: String = "Not synced yet",
    val isError: Boolean = false,
)

sealed interface CloudSyncResult {
    data class Success(val uploadedCount: Int, val restoredCount: Int, val syncedAtMs: Long) : CloudSyncResult

    data class Failure(val message: String) : CloudSyncResult
}

/**
 * Optional cloud backup & sync abstraction.
 * `foss` provides a pure offline no-op implementation; `play` isolates writes to LoomTag's
 * named Firestore database (`loom-tag`) under `/users/{uid}/backups` and `/users/{uid}/preferences`.
 */
interface CloudSyncRepository {
    val syncStatus: StateFlow<CloudSyncStatus>
    val isCloudSyncSupported: Boolean

    suspend fun syncNow(account: AccountState.SignedIn): CloudSyncResult

    suspend fun deleteAllUserData(account: AccountState.SignedIn): Result<Unit>

    suspend fun clearLocalSyncMetadata()
}
