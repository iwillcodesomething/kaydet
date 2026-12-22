package io.github.iwillcodesomething.kaydet

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import io.github.iwillcodesomething.kaydet.core.TextShare
import java.io.File
import java.util.Date
import java.util.UUID

/**
 * "Panodakini kaydet": Hızlı Ayarlar kutucuğundan ya da uygulama kısayolundan açılır.
 * Pano yalnızca bu pencere öndeyken ve odaktayken okunur (arka planda okuma yok) ve
 * kullanıcı "Kaydet"e basmadan hiçbir şey kaydedilmez.
 */
class ClipboardSaveActivity : Activity() {
    private var asked = false

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // Android 10+: pano yalnızca odaktaki uygulamaya açıktır; bu yüzden odağı bekliyoruz.
        if (!hasFocus || asked) return
        asked = true
        val clip = getSystemService(ClipboardManager::class.java)?.primaryClip
        val item = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)
        val uri = item?.uri?.takeIf { it.scheme == "content" && !(it.authority ?: "").startsWith(packageName) }
        val text = item?.coerceToText(this)?.toString()?.takeIf { it.isNotBlank() }
        when {
            uri != null -> confirm(getString(R.string.clip_file), uri.lastPathSegment ?: uri.toString()) { saveUri(uri, clip.description?.getMimeType(0)) }
            text != null -> confirm(getString(R.string.clip_text), text.take(200)) { saveText(text) }
            else -> {
                Toast.makeText(this, R.string.clip_empty, Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }

    private fun confirm(title: String, preview: String, onSave: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(preview)
            .setPositiveButton(R.string.clip_save) { _, _ -> onSave(); finish() }
            .setNegativeButton(R.string.clip_cancel) { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun saveText(text: String) {
        val dir = File(cacheDir, "shared-text").apply { mkdirs() }
        val file = File(dir, UUID.randomUUID().toString() + ".txt").apply { writeText(text, Charsets.UTF_8) }
        val spec = TextSpec(file.absolutePath, TextShare.fileName(null, text, Date()))
        SaveService.start(this, emptyList(), "text/plain", destinationFromSettings(), spec)
    }

    private fun saveUri(uri: Uri, mime: String?) {
        SaveService.start(this, listOf(uri), mime, destinationFromSettings(), null)
    }

    /** "Her seferinde sor" burada uygulanmaz; seçilen klasör ya da İndirilenler/Kaydet kullanılır. */
    private fun destinationFromSettings(): DestSpec {
        val s = Settings(this)
        return if (s.mode == SaveMode.FOLDER && s.folderUsable()) DestSpec(DestSpec.TREE, s.folder) else DestSpec.Downloads
    }

    companion object {
        fun intent(activity: android.content.Context) =
            Intent(activity, ClipboardSaveActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
