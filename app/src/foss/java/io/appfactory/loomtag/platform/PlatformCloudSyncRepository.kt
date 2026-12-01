package io.appfactory.loomtag.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pure offline no-op sync repository for the FOSS flavor (zero network/Firebase calls).
 */
class PlatformCloudSyncRepository : CloudSyncRepository {
    private val _syncStatus =
        MutableStateFlow(CloudSyncStatus(lastSummary = "Offline-only build — use local JSON export"))
    override val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()
    override val isCloudSyncSupported: Boolean = false

    override suspend fun syncNow(account: AccountState.SignedIn): CloudSyncResult =
        CloudSyncResult.Failure("Cloud sync is unavailable in the offline FOSS build.")

    override suspend fun deleteAllUserData(account: AccountState.SignedIn): Result<Unit> = Result.success(Unit)

    override suspend fun clearLocalSyncMetadata() {
        _syncStatus.value = CloudSyncStatus(lastSummary = "Offline-only build — use local JSON export")
    }
}
