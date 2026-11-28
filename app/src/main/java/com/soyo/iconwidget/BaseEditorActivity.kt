package com.soyo.iconwidget

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import java.text.Collator
import java.util.Locale

data class AppEntry(
    val packageName: String,
    val label: String,
    val icon: Drawable
)

abstract class BaseEditorActivity : AppCompatActivity() {

    protected lateinit var tvHeaderTitle: TextView
    protected lateinit var tvHeaderSubtitle: TextView
    protected lateinit var ivPreview: ImageView
    protected lateinit var tvPreviewLabel: TextView
    protected lateinit var ivSelectedApp: ImageView
    protected lateinit var tvSelectedAppName: TextView
    protected lateinit var tvSelectedAppPkg: TextView
    protected lateinit var btnPickApp: MaterialButton
    protected lateinit var btnPickImage: MaterialButton
    protected lateinit var seekCorner: SeekBar
    protected lateinit var tvCornerVal: TextView
    protected lateinit var seekScale: SeekBar
    protected lateinit var tvScaleVal: TextView
    protected lateinit var etLabel: TextInputEditText
    protected lateinit var switchHideLabel: MaterialSwitch
    protected lateinit var btnPrimaryAction: MaterialButton
    protected lateinit var tvUsageTip: TextView

    protected var selectedPackage: String? = null
    protected var sourceBitmap: Bitmap? = null
    protected var renderedBitmap: Bitmap? = null

    private var cachedApps: List<AppEntry>? = null

    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val bmp = decodeSampledBitmap(uri, 512)
            if (bmp != null) {
                sourceBitmap = bmp
                refreshPreview()
            } else {
                Toast.makeText(this, "读取图片失败，请换一张试试", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_editor)

        tvHeaderTitle = findViewById(R.id.tv_header_title)
        tvHeaderSubtitle = findViewById(R.id.tv_header_subtitle)
        ivPreview = findViewById(R.id.iv_preview)
        tvPreviewLabel = findViewById(R.id.tv_preview_label)
        ivSelectedApp = findViewById(R.id.iv_selected_app)
        tvSelectedAppName = findViewById(R.id.tv_selected_app_name)
        tvSelectedAppPkg = findViewById(R.id.tv_selected_app_pkg)
        btnPickApp = findViewById(R.id.btn_pick_app)
        btnPickImage = findViewById(R.id.btn_pick_image)
        seekCorner = findViewById(R.id.seek_corner)
        tvCornerVal = findViewById(R.id.tv_corner_val)
        seekScale = findViewById(R.id.seek_scale)
        tvScaleVal = findViewById(R.id.tv_scale_val)
        etLabel = findViewById(R.id.et_label)
        switchHideLabel = findViewById(R.id.switch_hide_label)
        btnPrimaryAction = findViewById(R.id.btn_primary_action)
        tvUsageTip = findViewById(R.id.tv_usage_tip)

        btnPickApp.setOnClickListener { showAppPickerDialog() }
        btnPickImage.setOnClickListener { imagePickerLauncher.launch("image/*") }

        seekCorner.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                tvCornerVal.text = "${progress}%"
                refreshPreview()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        seekScale.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val scale = 70 + progress
                tvScaleVal.text = "${scale}%"
                refreshPreview()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        etLabel.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                refreshPreviewLabel()
            }
        })

        switchHideLabel.setOnCheckedChangeListener { _, _ ->
            refreshPreviewLabel()
        }

        btnPrimaryAction.setOnClickListener { onPrimaryActionClicked() }

        // Preload app list in background
        preloadApps()
    }

    protected abstract fun onPrimaryActionClicked()

    protected fun currentCornerPercent(): Int = seekCorner.progress

    protected fun currentScalePercent(): Int = 70 + seekScale.progress

    protected fun currentLabel(): String = etLabel.text?.toString()?.trim() ?: ""

    protected fun isHideLabel(): Boolean = switchHideLabel.isChecked

    protected fun refreshPreview() {
        val src = sourceBitmap
        if (src != null) {
            val out = IconRenderer.render(src, currentCornerPercent(), currentScalePercent(), 256)
            renderedBitmap = out
            ivPreview.setImageBitmap(out)
        }
        refreshPreviewLabel()
    }

    protected fun refreshPreviewLabel() {
        val text = currentLabel()
        if (isHideLabel() || text.isBlank()) {
            tvPreviewLabel.visibility = View.GONE
        } else {
            tvPreviewLabel.visibility = View.VISIBLE
            tvPreviewLabel.text = text
        }
    }

    private fun preloadApps() {
        Thread {
            val apps = queryLaunchableApps()
            cachedApps = apps
        }.start()
    }

    private fun queryLaunchableApps(): List<AppEntry> {
        val pm = packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
        val seen = HashSet<String>()
        val result = ArrayList<AppEntry>(resolveInfos.size)
        for (ri in resolveInfos) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == packageName) continue
            if (!seen.add(pkg)) continue
            val label = ri.loadLabel(pm)?.toString() ?: pkg
            val icon = ri.loadIcon(pm)
            result.add(AppEntry(pkg, label, icon))
        }
        val collator = Collator.getInstance(Locale.CHINA)
        result.sortWith { a, b -> collator.compare(a.label, b.label) }
        return result
    }

    private fun showAppPickerDialog() {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_app_picker, null)
        val etSearch = view.findViewById<EditText>(R.id.et_search_app)
        val rvApps = view.findViewById<RecyclerView>(R.id.rv_apps)
        rvApps.layoutManager = LinearLayoutManager(this)

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("选择目标应用")
            .setView(view)
            .setNegativeButton("取消", null)
            .create()

        fun bindList(allApps: List<AppEntry>) {
            val adapter = AppListAdapter(allApps) { entry ->
                onAppSelected(entry)
                dialog.dismiss()
            }
            rvApps.adapter = adapter
            etSearch.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    val q = s?.toString()?.trim()?.lowercase(Locale.getDefault()) ?: ""
                    if (q.isEmpty()) {
                        adapter.updateItems(allApps)
                    } else {
                        adapter.updateItems(
                            allApps.filter {
                                it.label.lowercase(Locale.getDefault()).contains(q) ||
                                    it.packageName.lowercase(Locale.getDefault()).contains(q)
                            }
                        )
                    }
                }
            })
        }

        val ready = cachedApps
        if (ready != null) {
            bindList(ready)
        } else {
            Thread {
                val loaded = queryLaunchableApps()
                cachedApps = loaded
                runOnUiThread {
                    if (dialog.isShowing) {
                        bindList(loaded)
                    }
                }
            }.start()
        }

        dialog.show()
    }

    protected fun onAppSelected(entry: AppEntry) {
        selectedPackage = entry.packageName
        ivSelectedApp.setImageDrawable(entry.icon)
        tvSelectedAppName.text = entry.label
        tvSelectedAppPkg.text = entry.packageName
        etLabel.setText(entry.label)
        if (sourceBitmap == null) {
            sourceBitmap = IconRenderer.drawableToBitmap(entry.icon, 256)
        }
        refreshPreview()
    }

    private fun decodeSampledBitmap(uri: Uri, maxDim: Int): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            var sampleSize = 1
            while (opts.outWidth / sampleSize > maxDim * 2 || opts.outHeight / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        } catch (_: Exception) {
            null
        }
    }

    private class AppListAdapter(
        private var items: List<AppEntry>,
        private val onClick: (AppEntry) -> Unit
    ) : RecyclerView.Adapter<AppListAdapter.VH>() {

        class VH(view: View) : RecyclerView.ViewHolder(view) {
            val icon: ImageView = view.findViewById(R.id.iv_app_icon)
            val name: TextView = view.findViewById(R.id.tv_app_name)
            val pkg: TextView = view.findViewById(R.id.tv_app_pkg)
        }

        fun updateItems(newItems: List<AppEntry>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.icon.setImageDrawable(item.icon)
            holder.name.text = item.label
            holder.pkg.text = item.packageName
            holder.itemView.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
