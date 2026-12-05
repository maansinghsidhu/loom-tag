package io.appfactory.loomtag.platform

import android.content.Context
import android.database.sqlite.SQLiteException
import android.os.Build
import android.util.Log
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.firestore.FirebaseFirestore
import io.appfactory.loomtag.BuildConfig
import io.appfactory.loomtag.data.preferences.LoomTagPreferencesRepository
import io.appfactory.loomtag.data.repository.WardrobeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import java.io.IOException

private val Context.cloudSyncMetaStore by preferencesDataStore(
    name = "cloud_sync_meta",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Play-flavor Firestore Cloud Sync scoped strictly to [BuildConfig.FIRESTORE_DATABASE_ID] (`loom-tag`).
 * Reads and writes only `/users/{uid}/backups/wardrobe` and `/users/{uid}/preferences/settings`,
 * excluding sensitive device secrets (such as BYOK Gemini keys).
 */
class PlatformCloudSyncRepository(
    private val context: Context,
    private val wardrobeRepository: WardrobeRepository,
    private val preferencesRepository: LoomTagPreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : CloudSyncRepository {
    private val lastSyncedKey = longPreferencesKey("last_synced_at_ms")
    private val lastSummaryKey = stringPreferencesKey("last_sync_summary")
    private val _syncStatus = MutableStateFlow(CloudSyncStatus())

    override val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()
    override val isCloudSyncSupported: Boolean = true

    private val isRobolectric: Boolean
        get() = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    private fun isLiveFirestoreReady(account: AccountState.SignedIn): Boolean = !isRobolectric &&
        !account.isPreviewSession &&
        BuildConfig.FIREBASE_TENANT_ID.isNotBlank() &&
        BuildConfig.FIRESTORE_DATABASE_ID.isNotBlank() &&
        FirebaseApp.getApps(context).isNotEmpty()

    private fun namedFirestore(): FirebaseFirestore =
        FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)

    init {
        scope.launch { loadPersistedStatus() }
    }

    override suspend fun syncNow(account: AccountState.SignedIn): CloudSyncResult {
        _syncStatus.value = _syncStatus.value.copy(isSyncing = true, isError = false)
        return if (!isLiveFirestoreReady(account)) {
            completePreviewSync()
        } else {
            performLiveFirestoreSync(account.uid)
        }
    }

    private suspend fun performLiveFirestoreSync(uid: String): CloudSyncResult = try {
        val db = namedFirestore()
        val userDoc = db.collection("users").document(uid)
        val backupRef = userDoc.collection("backups").document("wardrobe")
        val restoredCount = restoreRemoteIfLocalEmpty(backupRef)
        val json = wardrobeRepository.exportJson()
        val cardCount = runCatching { JSONArray(json).length() }.getOrDefault(0)
        if (json.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_BYTES) {
            val msg = "Wardrobe backup exceeds the 500 KB cloud snapshot limit."
            _syncStatus.value = _syncStatus.value.copy(isSyncing = false, isError = true, lastSummary = msg)
            CloudSyncResult.Failure(msg)
        } else {
            val nowMs = System.currentTimeMillis()
            backupRef
                .set(mapOf("updatedAtMs" to nowMs, "payloadJson" to json, "itemCount" to cardCount))
                .await()
            uploadSafePreferences(userDoc, nowMs)
            val summary = buildSyncSummary(cardCount, restoredCount)
            persistStatus(nowMs, summary)
            CloudSyncResult.Success(uploadedCount = cardCount, restoredCount = restoredCount, syncedAtMs = nowMs)
        }
    } catch (e: FirebaseException) {
        Log.w(TAG, "Cloud sync failed", e)
        val msg = FirebaseErrorMapper.firestoreMessage(e, "Cloud sync failed. Local data is safe.")
        _syncStatus.value = _syncStatus.value.copy(isSyncing = false, isError = true, lastSummary = msg)
        CloudSyncResult.Failure(msg)
    } catch (e: SQLiteException) {
        Log.w(TAG, "Local database read failed during sync", e)
        val msg = "Could not read local wardrobe for sync. Local data is safe."
        _syncStatus.value = _syncStatus.value.copy(isSyncing = false, isError = true, lastSummary = msg)
        CloudSyncResult.Failure(msg)
    } catch (e: IOException) {
        Log.w(TAG, "Preferences I/O failed during sync", e)
        val msg = "Could not update sync status. Local data is safe."
        _syncStatus.value = _syncStatus.value.copy(isSyncing = false, isError = true, lastSummary = msg)
        CloudSyncResult.Failure(msg)
    } catch (e: IllegalStateException) {
        Log.w(TAG, "Unexpected cloud sync state", e)
        val msg = "Cloud sync could not complete. Local data is safe."
        _syncStatus.value = _syncStatus.value.copy(isSyncing = false, isError = true, lastSummary = msg)
        CloudSyncResult.Failure(msg)
    } catch (e: SecurityException) {
        Log.w(TAG, "Cloud sync permission error", e)
        val msg = "Cloud sync could not complete. Local data is safe."
        _syncStatus.value = _syncStatus.value.copy(isSyncing = false, isError = true, lastSummary = msg)
        CloudSyncResult.Failure(msg)
    }

    override suspend fun deleteAllUserData(account: AccountState.SignedIn): Result<Unit> =
        if (!isLiveFirestoreReady(account)) {
            clearLocalSyncMetadata()
            Result.success(Unit)
        } else {
            try {
                val db = namedFirestore()
                val userDoc = db.collection("users").document(account.uid)
                val backups = userDoc.collection("backups").get().await()
                val prefs = userDoc.collection("preferences").get().await()
                val allDocs = backups.documents + prefs.documents
                allDocs.chunked(MAX_BATCH_SIZE).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc -> batch.delete(doc.reference) }
                    batch.commit().await()
                }
                clearLocalSyncMetadata()
                Result.success(Unit)
            } catch (e: FirebaseException) {
                Log.w(TAG, "Failed deleting user Firestore data", e)
                Result.failure(
                    IllegalStateException(
                        FirebaseErrorMapper.firestoreMessage(e, "Could not delete cloud backups. Please try again."),
                    ),
                )
            }
        }

    override suspend fun clearLocalSyncMetadata() {
        try {
            context.cloudSyncMetaStore.edit { it.clear() }
        } catch (e: IOException) {
            Log.w(TAG, "Unable to clear local sync metadata", e)
        }
        _syncStatus.value = CloudSyncStatus()
    }

    private suspend fun restoreRemoteIfLocalEmpty(backupRef: com.google.firebase.firestore.DocumentReference): Int {
        val localEmpty = wardrobeRepository.databaseCountOrZero() == 0
        if (!localEmpty) return 0
        val snapshot = backupRef.get().await()
        val remoteJson = snapshot.getString("payloadJson").orEmpty()
        return if (snapshot.exists() && remoteJson.isNotBlank()) {
            wardrobeRepository.importJson(remoteJson, entitlementRepository.tier.value)
        } else {
            0
        }
    }

    private suspend fun WardrobeRepository.databaseCountOrZero(): Int =
        runCatching { JSONArray(exportJson()).length() }.getOrDefault(0)

    private suspend fun uploadSafePreferences(userDoc: com.google.firebase.firestore.DocumentReference, nowMs: Long) {
        val prefs = preferencesRepository.getSync()
        val safePrefs =
            mapOf(
                "themePreference" to prefs.themePreference.name,
                "useDynamicColor" to prefs.useDynamicColor,
                "hapticsEnabled" to prefs.hapticsEnabled,
                "claheEnabled" to prefs.claheEnabled,
                "useFahrenheit" to prefs.useFahrenheit,
                "plannedLoadSummary" to prefs.plannedLoadSummary.take(MAX_SUMMARY_LEN),
                "updatedAtMs" to nowMs,
            )
        userDoc.collection("preferences").document("settings").set(safePrefs).await()
    }

    private suspend fun completePreviewSync(): CloudSyncResult {
        val json = wardrobeRepository.exportJson()
        val count = runCatching { JSONArray(json).length() }.getOrDefault(0)
        val nowMs = System.currentTimeMillis()
        val summary = "Preview sync saved $count care card(s) locally"
        persistStatus(nowMs, summary)
        return CloudSyncResult.Success(uploadedCount = count, restoredCount = 0, syncedAtMs = nowMs)
    }

    private suspend fun loadPersistedStatus() {
        val prefs =
            try {
                context.cloudSyncMetaStore.data
                    .catch { err -> if (err is IOException) emit(emptyPreferences()) else throw err }
                    .first()
            } catch (e: IOException) {
                Log.w(TAG, "Unable to read local sync status", e)
                null
            }
        val ts = prefs?.get(lastSyncedKey)
        val summary = prefs?.get(lastSummaryKey) ?: "Not synced yet"
        _syncStatus.value = CloudSyncStatus(lastSyncedAtMs = ts, lastSummary = summary)
    }

    private suspend fun persistStatus(timestampMs: Long, summary: String) {
        try {
            context.cloudSyncMetaStore.edit { prefs ->
                prefs[lastSyncedKey] = timestampMs
                prefs[lastSummaryKey] = summary
            }
        } catch (e: IOException) {
            Log.w(TAG, "Unable to save sync timestamp", e)
        }
        _syncStatus.value = CloudSyncStatus(lastSyncedAtMs = timestampMs, isSyncing = false, lastSummary = summary)
    }

    private fun buildSyncSummary(uploadedCount: Int, restoredCount: Int): String = if (restoredCount > 0) {
        "Synced $uploadedCount card(s) · restored $restoredCount from cloud"
    } else {
        "Backed up $uploadedCount care card(s)"
    }

    private companion object {
        const val TAG = "PlatformCloudSync"
        const val MAX_BACKUP_BYTES = 500_000
        const val MAX_SUMMARY_LEN = 200
        const val MAX_BATCH_SIZE = 400
    }
}
