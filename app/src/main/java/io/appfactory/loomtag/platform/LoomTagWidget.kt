package io.appfactory.loomtag.platform

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.appfactory.loomtag.AppContainer
import java.io.IOException
import io.appfactory.loomtag.MainActivity
import io.appfactory.loomtag.R
import io.appfactory.loomtag.domain.stain.StainType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

private data class WidgetSnapshot(val plannedLoadSummary: String, val pinnedCount: Int, val pinnedSampleName: String?)

private object WidgetPalette {
    val canvas = ColorProvider(day = Color(0xFFF4F1EA), night = Color(0xFF121722))
    val tile = ColorProvider(day = Color(0xFFECE7DC), night = Color(0xFF1A2131))
    val ink = ColorProvider(day = Color(0xFF1E2230), night = Color(0xFFE7E4DC))
    val primary = ColorProvider(day = Color(0xFF1D4ED8), night = Color(0xFF9DB6FF))
    val secondaryText = ColorProvider(day = Color(0xFF064E47), night = Color(0xFF5EDCCB))
    val danger = ColorProvider(day = Color(0xFFE11D48), night = Color(0xFFFF8FA6))
    val dangerText = ColorProvider(day = Color(0xFF881337), night = Color(0xFFFF8FA6))
    val onAccent = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF121722))
}

class LoomTagWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = loadSnapshot(context)
        provideContent {
            WidgetContent(context = context, snapshot = snapshot)
        }
    }

    private suspend fun loadSnapshot(context: Context): WidgetSnapshot = withContext(Dispatchers.IO) {
        try {
            val container = AppContainer.from(context)
            val prefs = container.preferencesRepository.getSync()
            val garments = container.database.garmentDao().getAllSync()
            val pinned = garments.filter { it.isPinnedDelicate }
            val fallbackSummary = context.getString(R.string.widget_no_load_planned)
            WidgetSnapshot(
                plannedLoadSummary = prefs.plannedLoadSummary.ifBlank { fallbackSummary },
                pinnedCount = pinned.size,
                pinnedSampleName = pinned.firstOrNull()?.name,
            )
        } catch (e: IOException) {
            Log.w(TAG, "Unable to read widget preferences", e)
            WidgetSnapshot(context.getString(R.string.widget_no_load_planned), 0, null)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Unable to read widget state", e)
            WidgetSnapshot(context.getString(R.string.widget_no_load_planned), 0, null)
        } catch (e: SQLiteException) {
            Log.w(TAG, "Unable to read widget database", e)
            WidgetSnapshot(context.getString(R.string.widget_no_load_planned), 0, null)
        }
    }

    @Composable
    private fun WidgetContent(context: Context, snapshot: WidgetSnapshot) {
        Column(
            modifier =
            GlanceModifier
                .fillMaxSize()
                .background(WidgetPalette.canvas)
                .cornerRadius(20.dp)
                .padding(12.dp),
        ) {
            WidgetHeader(context)
            Spacer(modifier = GlanceModifier.height(6.dp))
            StatusCard(context = context, snapshot = snapshot)
            Spacer(modifier = GlanceModifier.height(8.dp))
            ActionRow(context = context)
        }
    }

    @Composable
    private fun WidgetHeader(context: Context) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = context.getString(R.string.app_name),
                style = TextStyle(color = WidgetPalette.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold),
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = context.getString(R.string.widget_subtitle),
                style =
                TextStyle(
                    color = WidgetPalette.secondaryText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
    }

    @Composable
    private fun StatusCard(context: Context, snapshot: WidgetSnapshot) {
        val loadIntent = buildLaunchIntent(context, LaunchExtras.MODE_LOAD_CHECK, stainType = null)
        val delicatesLabel =
            if (snapshot.pinnedCount > 0) {
                val sample = snapshot.pinnedSampleName.orEmpty()
                context.getString(R.string.widget_delicates_pinned_format, snapshot.pinnedCount, sample)
            } else {
                context.getString(R.string.widget_no_pinned_delicates)
            }
        val displayedSummary =
            if (snapshot.plannedLoadSummary == "No load planned yet") {
                context.getString(R.string.widget_no_load_planned)
            } else {
                snapshot.plannedLoadSummary
            }
        Column(
            modifier =
            GlanceModifier
                .fillMaxWidth()
                .background(WidgetPalette.tile)
                .cornerRadius(12.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .clickable(actionStartActivity(loadIntent)),
        ) {
            Text(
                text = displayedSummary,
                style = TextStyle(color = WidgetPalette.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
            Text(
                text = delicatesLabel,
                style = TextStyle(color = WidgetPalette.secondaryText, fontSize = 11.sp),
                maxLines = 1,
            )
        }
    }

    @Composable
    private fun ActionRow(context: Context) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActionPill(
                label = context.getString(R.string.widget_action_scan),
                bg = WidgetPalette.primary,
                fg = WidgetPalette.onAccent,
                intent = buildLaunchIntent(context, LaunchExtras.MODE_SCAN, stainType = null),
                modifier = GlanceModifier.defaultWeight(),
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            ActionPill(
                label = context.getString(R.string.widget_action_wine),
                bg = WidgetPalette.danger,
                fg = WidgetPalette.onAccent,
                intent = buildLaunchIntent(context, LaunchExtras.MODE_STAIN_SOS, StainType.RED_WINE),
                modifier = GlanceModifier.defaultWeight(),
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            ActionPill(
                label = context.getString(R.string.widget_action_grease),
                bg = WidgetPalette.tile,
                fg = WidgetPalette.ink,
                intent = buildLaunchIntent(context, LaunchExtras.MODE_STAIN_SOS, StainType.GREASE),
                modifier = GlanceModifier.defaultWeight(),
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            ActionPill(
                label = context.getString(R.string.widget_action_blood),
                bg = WidgetPalette.tile,
                fg = WidgetPalette.dangerText,
                intent = buildLaunchIntent(context, LaunchExtras.MODE_STAIN_SOS, StainType.BLOOD),
                modifier = GlanceModifier.defaultWeight(),
            )
        }
    }

    @Composable
    private fun ActionPill(
        label: String,
        bg: ColorProvider,
        fg: ColorProvider,
        intent: Intent,
        modifier: GlanceModifier,
    ) {
        Column(
            modifier =
            modifier
                .background(bg)
                .cornerRadius(12.dp)
                .padding(vertical = 8.dp, horizontal = 4.dp)
                .clickable(actionStartActivity(intent)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = TextStyle(color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }

    private fun buildLaunchIntent(context: Context, mode: String, stainType: StainType?): Intent =
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(LaunchExtras.EXTRA_LAUNCH_MODE, mode)
            if (stainType != null) {
                putExtra(LaunchExtras.EXTRA_STAIN_TYPE, stainType.name)
            }
        }

    private companion object {
        const val TAG = "LoomTagWidget"
    }
}

class LoomTagWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LoomTagWidget()
}

object LoomTagWidgetUpdater {
    private const val TAG = "LoomTagWidgetUpdater"

    suspend fun refreshAll(context: Context) {
        try {
            LoomTagWidget().updateAll(context)
        } catch (e: IOException) {
            Log.w(TAG, "Widget update skipped (io)", e)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Widget update skipped (state)", e)
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Widget update skipped (args)", e)
        } catch (e: SecurityException) {
            Log.w(TAG, "Widget update skipped (permission)", e)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Widget update skipped (runtime)", e)
        }
    }
}
