package io.github.iwillcodesomething.kaydet

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import io.github.iwillcodesomething.kaydet.core.SmartMode

/**
 * Paylaşım menüsünde "Kaydet" olarak görünen, ekranı olmayan aktivite.
 * Gelen dosyaları (ya da metni) alır, ayara göre hedefi seçer, işi SaveService'e verip kapanır.
 * "Her seferinde sor" açıksa klasör seçimi için AskActivity'yi açar.
 */
class ShareActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            handle(intent)
        } finally {
            finish()
        }
    }

    private fun handle(intent: Intent?) {
        if (intent == null) return
        val settings = Settings(this)
        val uris = Shares.uris(intent, packageName)
        // Dosya varsa metin genelde yalnızca açıklamadır; o durumda metni ayrıca kaydetmiyoruz.
        val text = if (uris.isEmpty() && settings.saveText) Shares.textToCache(this, intent) else null

        if (uris.isEmpty() && text == null) {
            val msg = if (intent.hasExtra(Intent.EXTRA_TEXT)) R.string.share_text_disabled else R.string.share_no_file
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            return
        }

        when (settings.mode) {
            SaveMode.ASK -> {
                val ask = Intent(this, AskActivity::class.java)
                    .putExtra(AskActivity.EXTRA_MIME, intent.type)
                text?.let { ask.putExtra(AskActivity.EXTRA_TEXT_PATH, it.path).putExtra(AskActivity.EXTRA_TEXT_NAME, it.name) }
                if (uris.isNotEmpty()) {
                    val clip = ClipData.newRawUri("kaydet", uris.first())
                    uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
                    ask.clipData = clip
                    ask.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(ask)
            }
            SaveMode.FOLDER -> {
                val dest = if (settings.folderUsable()) {
                    DestSpec(DestSpec.TREE, settings.folder)
                } else {
                    Toast.makeText(this, R.string.folder_lost, Toast.LENGTH_LONG).show()
                    DestSpec.Downloads
                }
                SaveService.start(this, uris, intent.type, withSmart(dest, settings, uris), text)
            }
            SaveMode.DOWNLOADS ->
                SaveService.start(this, uris, intent.type, withSmart(DestSpec.Downloads, settings, uris), text)
        }
        // Doğrudan paylaşım satırındaki kısayolu güncel tut ve kullanımını bildir.
        DirectShare.publish(this)
    }

    /** Akıllı klasörleme açıksa hedefe ekler; kapalıysa hedef olduğu gibi kalır. */
    private fun withSmart(dest: DestSpec, settings: Settings, uris: List<android.net.Uri>): DestSpec =
        when (val smart = settings.smartMode) {
            SmartMode.OFF -> dest
            SmartMode.BY_TYPE -> dest.copy(smart = smart)
            SmartMode.BY_APP -> dest.copy(smart = smart, sourceApp = Shares.sourceAppLabel(this, referrer, uris))
        }
}
