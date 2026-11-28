package com.soyo.iconwidget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast

class ConfigureActivity : BaseEditorActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Default to CANCELED if user backs out
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        tvHeaderTitle.text = "配置 1×1 无水印图标"
        btnPrimaryAction.text = "保存并应用到桌面"
        tvUsageTip.visibility = View.GONE

        // If reconfiguring an existing widget, load its saved state
        val existing = WidgetStorage.loadConfig(this, appWidgetId)
        if (existing != null) {
            selectedPackage = existing.packageName
            tvSelectedAppPkg.text = existing.packageName
            try {
                val appInfo = packageManager.getApplicationInfo(existing.packageName, 0)
                tvSelectedAppName.text = packageManager.getApplicationLabel(appInfo)
                ivSelectedApp.setImageDrawable(packageManager.getApplicationIcon(appInfo))
            } catch (_: Exception) {
                tvSelectedAppName.text = existing.label.ifBlank { existing.packageName }
            }
            etLabel.setText(existing.label)
            switchHideLabel.isChecked = existing.hideLabel
            seekCorner.progress = existing.cornerPercent.coerceIn(0, 50)
            seekScale.progress = (existing.scalePercent - 70).coerceIn(0, 30)
            val savedBmp = WidgetStorage.loadIconBitmap(existing.iconFilePath)
            if (savedBmp != null) {
                sourceBitmap = savedBmp
                renderedBitmap = savedBmp
                ivPreview.setImageBitmap(savedBmp)
            }
            refreshPreviewLabel()
        }
    }

    override fun onPrimaryActionClicked() {
        val pkg = selectedPackage
        if (pkg.isNullOrBlank()) {
            Toast.makeText(this, "请先选择要打开的应用（比如哔哩哔哩）", Toast.LENGTH_SHORT).show()
            return
        }
        val bmp = renderedBitmap ?: sourceBitmap?.let {
            IconRenderer.render(it, currentCornerPercent(), currentScalePercent(), 256)
        }
        if (bmp == null) {
            Toast.makeText(this, "请先选择一张图标图片", Toast.LENGTH_SHORT).show()
            return
        }

        val iconPath = WidgetStorage.saveIconBitmap(this, "widget_${appWidgetId}.png", bmp)
        val config = WidgetConfig(
            packageName = pkg,
            label = currentLabel(),
            hideLabel = isHideLabel(),
            cornerPercent = currentCornerPercent(),
            scalePercent = currentScalePercent(),
            iconFilePath = iconPath
        )
        WidgetStorage.saveConfig(this, appWidgetId, config)

        val appWidgetManager = AppWidgetManager.getInstance(this)
        IconAppWidgetProvider.updateAppWidget(this, appWidgetManager, appWidgetId)

        val resultIntent = Intent().apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        setResult(RESULT_OK, resultIntent)
        finish()
    }
}
