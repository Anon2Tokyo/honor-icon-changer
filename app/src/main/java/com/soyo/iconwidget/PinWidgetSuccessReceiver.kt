package com.soyo.iconwidget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class PinWidgetSuccessReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            WidgetStorage.consumePendingPin(context, appWidgetId)
            val mgr = AppWidgetManager.getInstance(context)
            IconAppWidgetProvider.updateAppWidget(context, mgr, appWidgetId)
        }
    }
}
