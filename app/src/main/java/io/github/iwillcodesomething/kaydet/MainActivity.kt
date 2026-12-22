package io.github.iwillcodesomething.kaydet

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.Settings as AndroidSettings
import android.text.format.DateUtils
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import io.github.iwillcodesomething.kaydet.core.DuplicatePolicy
import io.github.iwillcodesomething.kaydet.core.SmartMode

/**
 * Uygulama ekranı: kısa bilgi, ayarlar (nereye kaydedilsin, metin kaydetme, bildirimler)
 * ve son kaydedilenler listesi. Asıl iş paylaşım menüsünden yapılır.
 */
class MainActivity : Activity() {

    private lateinit var settings: Settings
    private lateinit var notifStatus: TextView
    private lateinit var notifButton: Button
    private lateinit var modeGroup: RadioGroup
    private lateinit var rbDownloads: RadioButton
    private lateinit var rbFolder: RadioButton
    private lateinit var rbAsk: RadioButton
    private lateinit var changeFolder: Button
    private lateinit var recentBox: LinearLayout
    private lateinit var smartGroup: RadioGroup
    private var updatingUi = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = Settings(this)
        val pad = dp(20)
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        column.addView(text(getString(R.string.app_name), 26f))
        column.addView(text(getString(R.string.main_howto), 16f))
        column.addView(text(getString(R.string.main_pin_tip), 15f))

        // --- Nereye kaydedilsin ---
        column.addView(header(getString(R.string.settings_where)))
        rbDownloads = RadioButton(this).apply { id = View.generateViewId(); text = getString(R.string.mode_downloads) }
        rbFolder = RadioButton(this).apply { id = View.generateViewId() }
        rbAsk = RadioButton(this).apply { id = View.generateViewId(); text = getString(R.string.mode_ask) }
        modeGroup = RadioGroup(this).apply {
            addView(rbDownloads); addView(rbFolder); addView(rbAsk)
            setOnCheckedChangeListener { _, checkedId -> if (!updatingUi) onModePicked(checkedId) }
        }
        column.addView(modeGroup)
        changeFolder = button(getString(R.string.folder_change)) { pickFolder() }
        column.addView(changeFolder)
        column.addView(text(getString(R.string.mode_ask_hint), 13f))

        // --- Akıllı klasörleme ---
        column.addView(header(getString(R.string.smart_title)))
        val smartIds = SmartMode.entries.associateWith { View.generateViewId() }
        val smartLabels = mapOf(
            SmartMode.OFF to R.string.smart_off,
            SmartMode.BY_TYPE to R.string.smart_type,
            SmartMode.BY_APP to R.string.smart_app,
        )
        smartGroup = RadioGroup(this).apply {
            SmartMode.entries.forEach { m ->
                addView(RadioButton(this@MainActivity).apply { id = smartIds.getValue(m); text = getString(smartLabels.getValue(m)) })
            }
            check(smartIds.getValue(settings.smartMode))
            setOnCheckedChangeListener { _, id ->
                smartIds.entries.firstOrNull { it.value == id }?.let { settings.smartMode = it.key }
            }
        }
        column.addView(smartGroup)
        column.addView(text(getString(R.string.smart_hint), 13f))

        // --- Yinelenen dosyalar ---
        column.addView(header(getString(R.string.dup_title)))
        val dupLabels = mapOf(
            DuplicatePolicy.SAVE to R.string.dup_save,
            DuplicatePolicy.SKIP to R.string.dup_skip,
            DuplicatePolicy.ASK to R.string.dup_ask,
        )
        val dupIds = DuplicatePolicy.entries.associateWith { View.generateViewId() }
        column.addView(RadioGroup(this).apply {
            DuplicatePolicy.entries.forEach { p ->
                addView(RadioButton(this@MainActivity).apply { id = dupIds.getValue(p); text = getString(dupLabels.getValue(p)) })
            }
            check(dupIds.getValue(settings.duplicatePolicy))
            setOnCheckedChangeListener { _, id ->
                dupIds.entries.firstOrNull { it.value == id }?.let { settings.duplicatePolicy = it.key }
            }
        })
        column.addView(text(getString(R.string.dup_hint), 13f))

        // --- Metin ---
        column.addView(CheckBox(this).apply {
            text = getString(R.string.settings_save_text)
            isChecked = settings.saveText
            setOnCheckedChangeListener { _, checked -> settings.saveText = checked }
        })

        // --- Bildirimler ---
        column.addView(header(getString(R.string.settings_notifications)))
        notifStatus = text("", 15f)
        column.addView(notifStatus)
        notifButton = button(getString(R.string.main_allow_notifications)) { askNotifications() }
        column.addView(notifButton)

        // --- Son kaydedilenler ---
        column.addView(header(getString(R.string.recent_title)))
        recentBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        column.addView(recentBox)
        column.addView(button(getString(R.string.main_open_folder)) { OpenActivity.openDownloads(this) })
        column.addView(button(getString(R.string.recent_clear)) {
            settings.clearRecent(); refresh()
        })

        val version = packageManager.getPackageInfo(packageName, 0).versionName ?: ""
        column.addView(text(getString(R.string.main_version, version), 13f))

        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            addView(column, MATCH_PARENT, WRAP_CONTENT)
        })
    }

    override fun onStart() {
        super.onStart()
        DirectShare.publish(this)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        updatingUi = true
        val usable = settings.folderUsable()
        // Klasör silindiyse ya da izin kalktıysa ayar kendiliğinden İndirilenler'e döner.
        if (settings.mode == SaveMode.FOLDER && !usable) settings.mode = SaveMode.DOWNLOADS
        rbFolder.text = if (usable) {
            getString(R.string.mode_folder_set, settings.folderLabel())
        } else {
            getString(R.string.mode_folder_unset)
        }
        modeGroup.check(
            when (settings.mode) {
                SaveMode.DOWNLOADS -> rbDownloads.id
                SaveMode.FOLDER -> rbFolder.id
                SaveMode.ASK -> rbAsk.id
            }
        )
        changeFolder.visibility = if (settings.mode == SaveMode.FOLDER) View.VISIBLE else View.GONE
        updatingUi = false

        val enabled = getSystemService(NotificationManager::class.java).areNotificationsEnabled()
        notifStatus.text = getString(if (enabled) R.string.main_notif_on else R.string.main_notif_off)
        notifButton.visibility = if (enabled) View.GONE else View.VISIBLE

        recentBox.removeAllViews()
        val recent = settings.recent()
        if (recent.isEmpty()) {
            recentBox.addView(text(getString(R.string.recent_empty), 14f))
        }
        recent.forEach { e ->
            val ago = DateUtils.getRelativeTimeSpanString(e.time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
            recentBox.addView(text("${e.name}\n${e.location} · $ago", 14f).apply {
                isClickable = true
                setBackgroundResource(android.R.drawable.list_selector_background)
                setOnClickListener { open(Uri.parse(e.uri), e.mime) }
            })
        }
    }

    private fun onModePicked(checkedId: Int) {
        when (checkedId) {
            rbDownloads.id -> settings.mode = SaveMode.DOWNLOADS
            rbAsk.id -> settings.mode = SaveMode.ASK
            rbFolder.id -> if (settings.folderUsable()) settings.mode = SaveMode.FOLDER else pickFolder()
        }
        refresh()
    }

    private fun pickFolder() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        settings.folder?.let { i.putExtra(DocumentsContract.EXTRA_INITIAL_URI, it) }
        try {
            startActivityForResult(i, REQ_FOLDER)
        } catch (e: Exception) {
            Toast.makeText(this, R.string.ask_no_picker, Toast.LENGTH_LONG).show()
            refresh()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_FOLDER) {
            val tree = data?.data
            if (resultCode == RESULT_OK && tree != null) {
                try {
                    settings.takeFolder(tree, forAsk = false)
                    settings.mode = SaveMode.FOLDER
                } catch (e: Exception) {
                    Toast.makeText(this, R.string.folder_failed, Toast.LENGTH_LONG).show()
                }
            }
            refresh()
        }
    }

    private fun open(uri: Uri, mime: String) {
        startActivity(Intent(this, OpenActivity::class.java).setDataAndType(uri, mime))
    }

    private fun askNotifications() {
        val prefs = getSharedPreferences("kaydet_ui", MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            !prefs.getBoolean("asked", false)
        ) {
            prefs.edit().putBoolean("asked", true).apply()
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIF)
        } else {
            startActivity(
                Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, packageName)
            )
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refresh()
    }

    private fun header(s: String) = text(s, 18f).apply { setPadding(0, dp(20), 0, dp(4)) }

    private fun text(s: String, sp: Float) = TextView(this).apply {
        text = s
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        setPadding(0, dp(8), 0, dp(8))
    }

    private fun button(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { onClick() }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQ_FOLDER = 10
        private const val REQ_NOTIF = 11
    }
}
