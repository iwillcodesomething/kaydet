package io.github.iwillcodesomething.kaydet

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.TypedValue
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Uygulama simgesine dokununca açılan kısa bilgi ekranı. Asıl iş paylaşım menüsünden yapılır. */
class MainActivity : Activity() {

    private lateinit var notifStatus: TextView
    private lateinit var notifButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = dp(20)
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        column.addView(text(getString(R.string.app_name), 26f))
        column.addView(text(getString(R.string.main_howto), 16f))
        column.addView(text(getString(R.string.main_pin_tip), 15f))
        notifStatus = text("", 15f)
        column.addView(notifStatus)
        notifButton = button(getString(R.string.main_allow_notifications)) { askNotifications() }
        column.addView(notifButton)
        column.addView(button(getString(R.string.main_open_folder)) { OpenActivity.openDownloads(this) })
        column.addView(text(getString(R.string.main_version, packageManager.getPackageInfo(packageName, 0).versionName ?: ""), 13f))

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
        val enabled = getSystemService(NotificationManager::class.java).areNotificationsEnabled()
        notifStatus.text = getString(if (enabled) R.string.main_notif_on else R.string.main_notif_off)
        notifButton.visibility = if (enabled) Button.GONE else Button.VISIBLE
    }

    private fun askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            !prefsAskedBefore()
        ) {
            getSharedPreferences("kaydet", MODE_PRIVATE).edit().putBoolean("asked", true).apply()
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        } else {
            startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    .setData(Uri.fromParts("package", packageName, null))
            )
        }
    }

    private fun prefsAskedBefore() = getSharedPreferences("kaydet", MODE_PRIVATE).getBoolean("asked", false)

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        onResume()
    }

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
}
