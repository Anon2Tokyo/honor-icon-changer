package com.soyo.iconwidget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream

data class WidgetConfig(
    val packageName: String,
    val label: String,
    val hideLabel: Boolean,
    val cornerPercent: Int,
    val scalePercent: Int,
    val iconFilePath: String
)

object WidgetStorage {
    private const val PREFS_NAME = "honor_icon_widget_prefs"
    private const val PENDING_PREFIX = "pending_pin_"
    private const val KEY_PENDING_TIME = "pending_pin_timestamp"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun iconDir(context: Context): File {
        val dir = File(context.filesDir, "widget_icons")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun saveIconBitmap(context: Context, fileName: String, bitmap: Bitmap): String {
        val file = File(iconDir(context), fileName)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file.absolutePath
    }

    fun loadIconBitmap(path: String): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return BitmapFactory.decodeFile(file.absolutePath)
    }

    fun saveConfig(context: Context, appWidgetId: Int, config: WidgetConfig) {
        val prefix = "w_${appWidgetId}_"
        prefs(context).edit()
            .putString("${prefix}pkg", config.packageName)
            .putString("${prefix}label", config.label)
            .putBoolean("${prefix}hide", config.hideLabel)
            .putInt("${prefix}corner", config.cornerPercent)
            .putInt("${prefix}scale", config.scalePercent)
            .putString("${prefix}icon", config.iconFilePath)
            .apply()
    }

    fun loadConfig(context: Context, appWidgetId: Int): WidgetConfig? {
        val p = prefs(context)
        val prefix = "w_${appWidgetId}_"
        val pkg = p.getString("${prefix}pkg", null) ?: return null
        return WidgetConfig(
            packageName = pkg,
            label = p.getString("${prefix}label", "") ?: "",
            hideLabel = p.getBoolean("${prefix}hide", false),
            cornerPercent = p.getInt("${prefix}corner", 22),
            scalePercent = p.getInt("${prefix}scale", 90),
            iconFilePath = p.getString("${prefix}icon", "") ?: ""
        )
    }

    fun deleteConfig(context: Context, appWidgetId: Int) {
        val old = loadConfig(context, appWidgetId)
        if (old != null && old.iconFilePath.isNotBlank()) {
            File(old.iconFilePath).delete()
        }
        val prefix = "w_${appWidgetId}_"
        prefs(context).edit()
            .remove("${prefix}pkg")
            .remove("${prefix}label")
            .remove("${prefix}hide")
            .remove("${prefix}corner")
            .remove("${prefix}scale")
            .remove("${prefix}icon")
            .apply()
    }

    fun savePendingPin(context: Context, config: WidgetConfig) {
        prefs(context).edit()
            .putString("${PENDING_PREFIX}pkg", config.packageName)
            .putString("${PENDING_PREFIX}label", config.label)
            .putBoolean("${PENDING_PREFIX}hide", config.hideLabel)
            .putInt("${PENDING_PREFIX}corner", config.cornerPercent)
            .putInt("${PENDING_PREFIX}scale", config.scalePercent)
            .putString("${PENDING_PREFIX}icon", config.iconFilePath)
            .putLong(KEY_PENDING_TIME, System.currentTimeMillis())
            .apply()
    }

    fun consumePendingPin(context: Context, appWidgetId: Int, maxAgeMs: Long = 60_000L): WidgetConfig? {
        val p = prefs(context)
        val ts = p.getLong(KEY_PENDING_TIME, 0L)
        if (ts == 0L || System.currentTimeMillis() - ts > maxAgeMs) return null
        val pkg = p.getString("${PENDING_PREFIX}pkg", null) ?: return null
        val pendingIconPath = p.getString("${PENDING_PREFIX}icon", "") ?: ""

        // Copy pending icon to a dedicated file for this widget ID
        var finalIconPath = ""
        val srcFile = File(pendingIconPath)
        if (pendingIconPath.isNotBlank() && srcFile.exists()) {
            val destFile = File(iconDir(context), "widget_${appWidgetId}.png")
            srcFile.copyTo(destFile, overwrite = true)
            finalIconPath = destFile.absolutePath
        }

        val config = WidgetConfig(
            packageName = pkg,
            label = p.getString("${PENDING_PREFIX}label", "") ?: "",
            hideLabel = p.getBoolean("${PENDING_PREFIX}hide", false),
            cornerPercent = p.getInt("${PENDING_PREFIX}corner", 22),
            scalePercent = p.getInt("${PENDING_PREFIX}scale", 90),
            iconFilePath = finalIconPath
        )

        saveConfig(context, appWidgetId, config)
        p.edit().remove(KEY_PENDING_TIME).apply()
        return config
    }
}
