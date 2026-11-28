package com.soyo.iconwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast

class MainActivity : BaseEditorActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tvHeaderTitle.text = "无水印桌面图标"
        btnPrimaryAction.text = "一键添加到桌面（1×1 无水印小组件）"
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

        val iconPath = WidgetStorage.saveIconBitmap(this, "pending_pin.png", bmp)
        val pendingConfig = WidgetConfig(
            packageName = pkg,
            label = currentLabel(),
            hideLabel = isHideLabel(),
            cornerPercent = currentCornerPercent(),
            scalePercent = currentScalePercent(),
            iconFilePath = iconPath
        )
        WidgetStorage.savePendingPin(this, pendingConfig)

        val appWidgetManager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, IconAppWidgetProvider::class.java)

        if (appWidgetManager.isRequestPinAppWidgetSupported) {
            val callbackIntent = Intent(this, PinWidgetSuccessReceiver::class.java)
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val successCallback = PendingIntent.getBroadcast(this, 0, callbackIntent, flags)
            val requested = appWidgetManager.requestPinAppWidget(provider, null, successCallback)
            if (requested) {
                Toast.makeText(this, "请在弹窗中确认添加到桌面", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(
                    this,
                    "当前桌面拦截了直接添加，请在桌面双指捏合 → 桌面卡片 → 经典小工具 添加「无水印图标 (1×1)」",
                    Toast.LENGTH_LONG
                ).show()
            }
        } else {
            Toast.makeText(
                this,
                "请在桌面双指捏合 → 桌面卡片 → 经典小工具 添加「无水印图标 (1×1)」",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
