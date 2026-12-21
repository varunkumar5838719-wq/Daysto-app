package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.CountdownEntity
import com.example.data.DaysToDatabase
import com.example.data.WidgetSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

abstract class BaseDaysToWidgetProvider(private val widgetSize: WidgetSize) : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val entity = DaysToWidgetUpdater.getActiveWidgetCountdown(context)
                appWidgetIds.forEach { widgetId ->
                    updateWidgetInstance(context, appWidgetManager, widgetId, widgetSize, entity)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class DaysToSmallWidgetProvider : BaseDaysToWidgetProvider(WidgetSize.SMALL)
class DaysToMediumWidgetProvider : BaseDaysToWidgetProvider(WidgetSize.MEDIUM)
class DaysToLargeWidgetProvider : BaseDaysToWidgetProvider(WidgetSize.LARGE)

private fun updateWidgetInstance(
    context: Context,
    appWidgetManager: AppWidgetManager,
    widgetId: Int,
    size: WidgetSize,
    entity: CountdownEntity?
) {
    val views = RemoteViews(context.packageName, R.layout.widget_daysto)
    val bitmap = DaysToWidgetRenderer.renderWidgetBitmap(context, entity, size)
    views.setImageViewBitmap(R.id.widget_image, bitmap)

    val launchIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        if (entity != null) {
            putExtra(DaysToWidgetUpdater.EXTRA_COUNTDOWN_ID, entity.id)
        }
    }
    val pending = PendingIntent.getActivity(
        context,
        widgetId,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    views.setOnClickPendingIntent(R.id.widget_image, pending)
    appWidgetManager.updateAppWidget(widgetId, views)
}

object DaysToWidgetUpdater {
    const val EXTRA_COUNTDOWN_ID = "com.example.EXTRA_COUNTDOWN_ID"
    private const val PREFS_NAME = "daysto_widget_prefs"
    private const val KEY_SELECTED_COUNTDOWN_ID = "selected_countdown_id"

    fun setSelectedCountdownForWidgets(context: Context, countdownId: Long) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_SELECTED_COUNTDOWN_ID, countdownId)
            .apply()
        refreshAllAsync(context)
    }

    suspend fun getActiveWidgetCountdown(context: Context): CountdownEntity? {
        val db = DaysToDatabase.getInstance(context)
        val all = db.countdownDao().getAllOnce().filter { !it.isArchived }
        if (all.isEmpty()) return null
        val selectedId = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_SELECTED_COUNTDOWN_ID, -1L)
        return all.firstOrNull { it.id == selectedId }
            ?: all.firstOrNull { it.isPinned }
            ?: all.first()
    }

    fun refreshAllAsync(context: Context) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            val entity = getActiveWidgetCountdown(appContext)
            val manager = AppWidgetManager.getInstance(appContext)
            listOf(
                DaysToSmallWidgetProvider::class.java to WidgetSize.SMALL,
                DaysToMediumWidgetProvider::class.java to WidgetSize.MEDIUM,
                DaysToLargeWidgetProvider::class.java to WidgetSize.LARGE
            ).forEach { (clazz, size) ->
                val ids = manager.getAppWidgetIds(ComponentName(appContext, clazz))
                ids.forEach { id ->
                    updateWidgetInstance(appContext, manager, id, size, entity)
                }
            }
        }
    }

    fun requestPinWidget(context: Context, size: WidgetSize, countdownId: Long): Boolean {
        setSelectedCountdownForWidgets(context, countdownId)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val providerClass = when (size) {
            WidgetSize.SMALL -> DaysToSmallWidgetProvider::class.java
            WidgetSize.MEDIUM -> DaysToMediumWidgetProvider::class.java
            WidgetSize.LARGE -> DaysToLargeWidgetProvider::class.java
        }
        return manager.requestPinAppWidget(ComponentName(context, providerClass), null, null)
    }
}
