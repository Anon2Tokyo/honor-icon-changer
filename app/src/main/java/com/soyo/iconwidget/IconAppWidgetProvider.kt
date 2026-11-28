package com.soyo.iconwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews

class IconAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            WidgetStorage.deleteConfig(context, appWidgetId)
        }
    }

    companion object {
        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            var config = WidgetStorage.loadConfig(context, appWidgetId)
            if (config == null) {
                // Adopt pending pin configuration if created via requestPinAppWidget
                config = WidgetStorage.consumePendingPin(context, appWidgetId)
            }

            val views = RemoteViews(context.packageName, R.layout.widget_icon)

            if (config == null) {
                views.setImageViewResource(R.id.widget_icon_image, R.drawable.ic_launcher_app)
                views.setTextViewText(R.id.widget_label, "点此配置")
                views.setViewVisibility(R.id.widget_label, View.VISIBLE)

                val configIntent = Intent(context, ConfigureActivity::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pi = PendingIntent.getActivity(
                    context,
                    appWidgetId,
                    configIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_root, pi)
            } else {
                val bitmap = WidgetStorage.loadIconBitmap(config.iconFilePath)
                if (bitmap != null) {
                    views.setImageViewBitmap(R.id.widget_icon_image, bitmap)
                } else {
                    views.setImageViewResource(R.id.widget_icon_image, R.drawable.ic_launcher_app)
                }

                if (config.hideLabel || config.label.isBlank()) {
                    views.setViewVisibility(R.id.widget_label, View.GONE)
                } else {
                    views.setTextViewText(R.id.widget_label, config.label)
                    views.setViewVisibility(R.id.widget_label, View.VISIBLE)
                }

                val launchIntent = context.packageManager.getLaunchIntentForPackage(config.packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                    )
                    val pi = PendingIntent.getActivity(
                        context,
                        appWidgetId,
                        launchIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_root, pi)
                }
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
