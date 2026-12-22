package io.github.iwillcodesomething.kaydet

import android.app.Activity
import android.content.Intent
import android.widget.Toast

/**
 * Yedek yol: sistem ön plan servisini ekransız aktiviteden başlatmayı reddederse buraya
 * gelinir. Bu aktivite bir an görünür olduğu için servis artık başlatılabilir.
 */
class StartActivity : Activity() {
    private var started = false

    override fun onResume() {
        super.onResume()
        if (started) return
        started = true
        try {
            startForegroundService(Intent(intent).setClass(this, SaveService::class.java).setAction(SaveService.ACTION_SAVE))
        } catch (e: Exception) {
            Toast.makeText(this, R.string.start_failed, Toast.LENGTH_LONG).show()
        }
        finish()
    }
}
