package ir.tizandish.backupmaster

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private val apps = mutableListOf<InstalledApp>()
    private val selected = linkedSetOf<String>()
    private lateinit var list: ListView
    private lateinit var adapter: AppsAdapter
    private lateinit var status: TextView
    private lateinit var destinationText: TextView
    private lateinit var backupButton: Button
    private lateinit var search: EditText
    private var destination: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = 0xff171411.toInt()
        window.navigationBarColor = 0xff171411.toInt()
        destination = getPreferences(MODE_PRIVATE).getString("tree", null)?.let(Uri::parse)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(16, 16, 16, 12)
            setBackgroundColor(0xff171411.toInt())
        }
        root.addView(text("Backup Master", 25f, 0xffd6b36a.toInt()))
        root.addView(text("پشتیبان‌گیری انتخابی از برنامه‌های گوشی", 13f, 0xffb6ac99.toInt()))
        destinationText = text("پوشهٔ مقصد انتخاب نشده", 12f, Color.WHITE)
        root.addView(destinationText)
        root.addView(button("انتخاب پوشهٔ ذخیره", true) { chooseFolder() })
        search = EditText(this).apply { hint = "جست‌وجوی برنامه"; setSingleLine(true) }
        root.addView(search)
        list = ListView(this)
        adapter = AppsAdapter()
        list.adapter = adapter
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(button("انتخاب همه", false) { selected.addAll(filtered().map { it.packageName }); adapter.notifyDataSetChanged() }, LinearLayout.LayoutParams(0, -2, 1f))
        actions.addView(button("لغو انتخاب", false) { selected.clear(); adapter.notifyDataSetChanged() }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(actions)
        backupButton = button("پشتیبان‌گیری از انتخاب‌ها", true) { startBackup() }
        root.addView(backupButton)
        status = text("در حال آماده‌سازی…", 12f, 0xffb6ac99.toInt())
        root.addView(status)
        setContentView(root)
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { adapter.replace(filtered()) }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        showDestination()
        loadApps()
    }

    private fun loadApps() {
        status.text = "در حال شناسایی برنامه‌ها…"
        worker.execute {
            val result = runCatching { AppsRepository(this).loadInstalledApps() }
            runOnUiThread {
                result.onSuccess { found -> apps.clear(); apps.addAll(found); adapter.replace(filtered()); status.text = "${found.size} برنامه پیدا شد." }
                    .onFailure { status.text = "خطا: ${it.message ?: "نامشخص"}" }
            }
        }
    }

    private fun filtered(): List<InstalledApp> {
        val q = search.text.toString().trim().lowercase()
        return apps.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }

    private fun chooseFolder() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, 4107)
    }

    @Deprecated("Uses Android Storage Access Framework folder picker")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 4107 || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val flags = data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        try {
            contentResolver.takePersistableUriPermission(uri, flags)
            destination = uri
            getPreferences(MODE_PRIVATE).edit().putString("tree", uri.toString()).apply()
            showDestination()
            status.text = "پوشهٔ مقصد ذخیره شد."
        } catch (e: SecurityException) { status.text = "مجوز پوشه ذخیره نشد: ${e.message}" }
    }

    private fun showDestination() {
        destinationText.text = destination?.let {
            val name = runCatching { DocumentsContract.getTreeDocumentId(it).substringAfter(':') }.getOrDefault("انتخاب‌شده")
            "پوشهٔ مقصد: $name"
        } ?: "پوشهٔ مقصد انتخاب نشده"
    }

    private fun startBackup() {
        val tree = destination ?: run { toast("ابتدا پوشهٔ مقصد را انتخاب کن."); return }
        val chosen = apps.filter { it.packageName in selected }
        if (chosen.isEmpty()) { toast("حداقل یک برنامه را انتخاب کن."); return }
        backupButton.isEnabled = false
        status.text = "پشتیبان‌گیری آغاز شد…"
        worker.execute {
            val result = runCatching { BackupEngine(this).backup(chosen, tree) { done, total, label ->
                runOnUiThread { status.text = "$done از $total: $label" }
            } }
            runOnUiThread {
                backupButton.isEnabled = true
                result.onSuccess { summary ->
                    status.text = "تمام شد: ${summary.successfulApps} موفق، ${summary.failedApps} ناموفق"
                    AlertDialog.Builder(this).setTitle("گزارش پشتیبان‌گیری")
                        .setMessage("موفق: ${summary.successfulApps}\nناموفق: ${summary.failedApps}\nحجم: ${summary.bytesWritten} بایت\n\nمسیر: Backup_Master/${summary.batchFolder}")
                        .setPositiveButton("باشه", null).show()
                }.onFailure { status.text = "خطا: ${it.message}" }
            }
        }
    }

    private inner class AppsAdapter : BaseAdapter() {
        private var items: List<InstalledApp> = emptyList()
        fun replace(next: List<InstalledApp>) { items = next; notifyDataSetChanged() }
        override fun getCount() = items.size
        override fun getItem(position: Int) = items[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, recycled: View?, parent: ViewGroup): View {
            val check = (recycled as? CheckBox) ?: CheckBox(this@MainActivity).apply { setTextColor(Color.WHITE) }
            val app = items[position]
            check.text = "${app.label}\n${app.packageName} · ${app.versionName}"
            check.setOnCheckedChangeListener(null)
            check.isChecked = app.packageName in selected
            check.setOnCheckedChangeListener { _, checked -> if (checked) selected.add(app.packageName) else selected.remove(app.packageName) }
            return check
        }
    }

    private fun text(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color); gravity = Gravity.CENTER_VERTICAL; setPadding(4, 8, 4, 8)
    }
    private fun button(value: String, primary: Boolean, action: () -> Unit) = Button(this).apply {
        text = value; isAllCaps = false; setTextColor(if (primary) 0xff171411.toInt() else Color.WHITE)
        setBackgroundColor(if (primary) 0xffd6b36a.toInt() else 0xff302b23.toInt())
        setOnClickListener { action() }
    }
    private fun toast(value: String) = Toast.makeText(this, value, Toast.LENGTH_LONG).show()
    override fun onDestroy() { worker.shutdownNow(); super.onDestroy() }
}
