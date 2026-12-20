package io.github.iwillcodesomething.kaydet

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.widget.Toast
import io.github.iwillcodesomething.kaydet.core.Destination
import io.github.iwillcodesomething.kaydet.core.PendingTarget
import io.github.iwillcodesomething.kaydet.core.SaveEngine
import java.io.File
import java.util.Date

/**
 * "Her seferinde sor" modu: tek dosyada "Farklı kaydet" ekranı (ad da değiştirilebilir),
 * birden çok dosyada klasör seçici açar. Seçimden sonra işi SaveService'e verir.
 */
class AskActivity : Activity() {

    private val uris: List<Uri>
        get() = intent.clipData?.let { c -> (0 until c.itemCount).mapNotNull { c.getItemAt(it).uri } }.orEmpty()

    private val text: TextSpec?
        get() {
            val path = intent.getStringExtra(EXTRA_TEXT_PATH) ?: return null
            return TextSpec(path, intent.getStringExtra(EXTRA_TEXT_NAME) ?: File(path).name)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return // seçici zaten açık
        val settings = Settings(this)
        val count = uris.size + (if (text != null) 1 else 0)
        val picker = if (count == 1) {
            val (name, mime) = planSingle()
            Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType(mime)
                .putExtra(Intent.EXTRA_TITLE, name)
        } else {
            Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        }
        settings.lastAskFolder?.let { picker.putExtra(DocumentsContract.EXTRA_INITIAL_URI, it) }
        try {
            startActivityForResult(picker, if (count == 1) REQ_DOC else REQ_TREE)
        } catch (e: Exception) {
            Toast.makeText(this, R.string.ask_no_picker, Toast.LENGTH_LONG).show()
            SaveService.start(this, uris, intent.getStringExtra(EXTRA_MIME), DestSpec.Downloads, text)
            finish()
        }
    }

    /** Tek dosyada önerilecek ad ve tür: kaydetme motoruyla aynı kurallar. */
    private fun planSingle(): Pair<String, String> {
        text?.let { return it.name to "text/plain" }
        val noClash = object : Destination {
            override fun exists(name: String) = false
            override fun create(name: String, mime: String): PendingTarget = throw UnsupportedOperationException()
        }
        val engine = SaveEngine(noClash, Mime::extFor, Mime::mimeFor)
        val info = UriSource(contentResolver, uris.first(), intent.getStringExtra(EXTRA_MIME)).info()
        return engine.plan(info, 0, Date())
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val picked = data?.data
        if (resultCode != RESULT_OK || picked == null) {
            text?.let { File(it.path).delete() }
            Toast.makeText(this, R.string.cancelled, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        val settings = Settings(this)
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        val dest = when (requestCode) {
            REQ_TREE -> {
                settings.takeFolder(picked, forAsk = true)
                DestSpec(DestSpec.TREE, picked)
            }
            else -> {
                // Son kaydedilenler listesinden sonra da açılabilsin diye izin kalıcı alınır.
                try {
                    contentResolver.takePersistableUriPermission(picked, flags)
                } catch (_: Exception) {
                }
                DestSpec(DestSpec.DOCUMENT, picked)
            }
        }
        SaveService.start(this, uris, intent.getStringExtra(EXTRA_MIME), dest, text)
        finish()
    }

    companion object {
        const val EXTRA_MIME = "mime"
        const val EXTRA_TEXT_PATH = "text_path"
        const val EXTRA_TEXT_NAME = "text_name"
        private const val REQ_DOC = 1
        private const val REQ_TREE = 2
    }
}
