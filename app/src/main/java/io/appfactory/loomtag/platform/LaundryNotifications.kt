package io.appfactory.loomtag.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteException
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.appfactory.loomtag.AppContainer
import io.appfactory.loomtag.MainActivity
import io.appfactory.loomtag.R
import io.appfactory.loomtag.domain.stain.FabricType
import io.appfactory.loomtag.domain.stain.StainTriageEngine
import io.appfactory.loomtag.domain.stain.StainType
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException

object LaundryTimerNotificationHelper {
    private const val TAG = "LaundryNotifications"
    const val CHANNEL_ID = "laundry_timer"
    const val NOTIFICATION_ID = 4208
    const val ACTION_NEXT_STEP = "io.appfactory.loomtag.action.NEXT_STEP"
    const val ACTION_DONE = "io.appfactory.loomtag.action.DONE"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notif_channel_desc)
            }
        try {
            manager.createNotificationChannel(channel)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Unable to create notification channel", e)
        }
    }

    @Suppress("LongParameterList")
    fun postStepNotification(
        context: Context,
        stain: StainType,
        fabric: FabricType,
        stepIndex: Int,
        totalSteps: Int,
        stepTitle: String,
        stepDetail: String,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)
        val openAppPending = createOpenAppPendingIntent(context, stain)
        val nextPending = createActionPendingIntent(context, ACTION_NEXT_STEP, requestCode = 101)
        val donePending = createActionPendingIntent(context, ACTION_DONE, requestCode = 102)
        val nextLabel =
            if (stepIndex + 1 >= totalSteps) {
                context.getString(R.string.notif_action_finish)
            } else {
                context.getString(R.string.notif_action_next_step)
            }
        val header =
            context.getString(
                R.string.notif_step_header_format,
                context.getString(stain.labelRes),
                context.getString(fabric.labelRes),
                stepIndex + 1,
                totalSteps,
            )
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_loom)
                .setContentTitle(context.getString(R.string.notif_step_title_format, header, stepTitle))
                .setContentText(stepDetail)
                .setStyle(NotificationCompat.BigTextStyle().bigText(stepDetail))
                .setContentIntent(openAppPending)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .addAction(0, nextLabel, nextPending)
                .addAction(0, context.getString(R.string.action_done), donePending)
                .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification permission denied when posting", e)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "NotificationManager unavailable", e)
        }
    }

    fun cancel(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification permission denied when cancelling", e)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "NotificationManager unavailable on cancel", e)
        }
    }

    private fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED

    private fun createOpenAppPendingIntent(context: Context, stain: StainType): PendingIntent {
        val intent =
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(LaunchExtras.EXTRA_LAUNCH_MODE, LaunchExtras.MODE_STAIN_SOS)
                putExtra(LaunchExtras.EXTRA_STAIN_TYPE, stain.name)
            }
        return PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun createActionPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, LaundryNotificationActionReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class LaundryNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val isSupported =
            action == LaundryTimerNotificationHelper.ACTION_NEXT_STEP ||
                action == LaundryTimerNotificationHelper.ACTION_DONE
        if (!isSupported) return
        val pendingResult = goAsync()
        val handler =
            CoroutineExceptionHandler { _, throwable ->
                Log.w(TAG, "Notification receiver failure", throwable)
            }
        CoroutineScope(SupervisorJob() + Dispatchers.IO + handler).launch {
            try {
                actionMutex.withLock {
                    handleActionSafe(context.applicationContext ?: context, action)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleActionSafe(context: Context, action: String) {
        try {
            handleAction(context, action)
        } catch (e: IOException) {
            Log.w(TAG, "Notification action I/O error", e)
        } catch (e: SQLiteException) {
            Log.w(TAG, "Notification action DB error", e)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Notification action state error", e)
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Notification action argument error", e)
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification action permission error", e)
        }
    }

    private suspend fun handleAction(context: Context, action: String) {
        val prefsRepo = AppContainer.from(context).preferencesRepository
        if (action == LaundryTimerNotificationHelper.ACTION_DONE) {
            prefsRepo.clearActiveStainTimer()
            LaundryTimerNotificationHelper.cancel(context)
            return
        }
        val prefs = prefsRepo.getSync()
        val stain = StainType.entries.firstOrNull { it.name == prefs.activeStainName }
        val fabric = FabricType.entries.firstOrNull { it.name == prefs.activeFabricName }
        if (stain == null || fabric == null) {
            prefsRepo.clearActiveStainTimer()
            LaundryTimerNotificationHelper.cancel(context)
            return
        }
        val protocol = StainTriageEngine.triage(stain, fabric)
        val nextIndex = prefs.activeStainStep + 1
        if (nextIndex >= protocol.steps.size) {
            prefsRepo.clearActiveStainTimer()
            LaundryTimerNotificationHelper.cancel(context)
        } else {
            prefsRepo.setActiveStainTimer(stain.name, fabric.name, nextIndex)
            val step = protocol.steps[nextIndex]
            LaundryTimerNotificationHelper.postStepNotification(
                context = context,
                stain = stain,
                fabric = fabric,
                stepIndex = nextIndex,
                totalSteps = protocol.steps.size,
                stepTitle = step.titleText?.resolve(context) ?: step.title,
                stepDetail = step.detailText?.resolve(context) ?: step.detail,
            )
        }
    }

    private companion object {
        const val TAG = "LaundryActionReceiver"
        val actionMutex = Mutex()
    }
}
