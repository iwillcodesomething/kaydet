package io.github.iwillcodesomething.kaydet

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import io.github.iwillcodesomething.kaydet.core.RecentCodec
import io.github.iwillcodesomething.kaydet.core.RecentEntry
import io.github.iwillcodesomething.kaydet.core.DuplicatePolicy
import io.github.iwillcodesomething.kaydet.core.SmartMode

enum class SaveMode { DOWNLOADS, FOLDER, ASK }

/** Ayarlar ve son kaydedilenler (SharedPreferences). */
class Settings(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("kaydet", Context.MODE_PRIVATE)

    var mode: SaveMode
        get() = runCatching { SaveMode.valueOf(prefs.getString("mode", null) ?: "DOWNLOADS") }
            .getOrDefault(SaveMode.DOWNLOADS)
        set(v) = prefs.edit().putString("mode", v.name).apply()

    /** Ayarlarda seçilen klasör (SAF ağaç URI'si). */
    var folder: Uri?
        get() = prefs.getString("folder", null)?.let(Uri::parse)
        set(v) = prefs.edit().putString("folder", v?.toString()).apply()

    /** "Her seferinde sor"da en son seçilen klasör; seçici orada açılır. */
    var lastAskFolder: Uri?
        get() = prefs.getString("last_ask_folder", null)?.let(Uri::parse)
        set(v) = prefs.edit().putString("last_ask_folder", v?.toString()).apply()

    /** Akıllı klasörleme (varsayılan kapalı). "Her seferinde sor"da uygulanmaz. */
    var smartMode: SmartMode
        get() = runCatching { SmartMode.valueOf(prefs.getString("smart", null) ?: "OFF") }.getOrDefault(SmartMode.OFF)
        set(v) = prefs.edit().putString("smart", v.name).apply()

    /** Aynı dosya zaten kayıtlıysa ne yapılacağı (varsayılan: yine kaydet). */
    var duplicatePolicy: DuplicatePolicy
        get() = runCatching { DuplicatePolicy.valueOf(prefs.getString("dup", null) ?: "SAVE") }.getOrDefault(DuplicatePolicy.SAVE)
        set(v) = prefs.edit().putString("dup", v.name).apply()

    var saveText: Boolean
        get() = prefs.getBoolean("save_text", true)
        set(v) = prefs.edit().putBoolean("save_text", v).apply()

    /** Seçili klasöre hâlâ yazma iznimiz var mı? (Klasör silinirse ya da izin kalkarsa false.) */
    fun folderUsable(): Boolean {
        val f = folder ?: return false
        return app.contentResolver.persistedUriPermissions.any { it.uri == f && it.isWritePermission }
    }

    fun folderLabel(tree: Uri? = folder): String? {
        tree ?: return null
        return try {
            val docId = DocumentsContract.getTreeDocumentId(tree)
            // "primary:Download/Faturalar" -> "Download/Faturalar"
            docId.substringAfter(':').ifEmpty { app.getString(R.string.folder_root) }
        } catch (_: Exception) {
            tree.lastPathSegment
        }
    }

    /** Klasör izni kalıcı alınır; artık kullanılmayan eski izin bırakılır. */
    fun takeFolder(tree: Uri, forAsk: Boolean) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        app.contentResolver.takePersistableUriPermission(tree, flags)
        val old = if (forAsk) lastAskFolder else folder
        if (forAsk) lastAskFolder = tree else folder = tree
        if (old != null && old != tree && old != folder && old != lastAskFolder) release(old)
    }

    fun release(uri: Uri) {
        try {
            app.contentResolver.releasePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        } catch (_: Exception) {
        }
    }

    // --- Son kaydedilenler ---

    fun recent(): List<RecentEntry> = RecentCodec.decode(prefs.getString("recent", null))

    @Synchronized
    fun addRecent(entries: List<RecentEntry>) {
        if (entries.isEmpty()) return
        val (kept, dropped) = RecentCodec.add(recent(), entries)
        prefs.edit().putString("recent", RecentCodec.encode(kept)).apply()
        // Tek tek seçilen dosyaların izinleri listeden düşünce bırakılır (Android'in sınırı var).
        dropped.filter { it.kind == "doc" }.forEach { release(Uri.parse(it.uri)) }
    }

    /** Yeniden adlandırılan dosyanın kaydını günceller. */
    @Synchronized
    fun replaceRecent(old: Uri, newName: String, newUri: Uri) {
        val list = recent().map { if (it.uri == old.toString()) it.copy(name = newName, uri = newUri.toString(),
            location = it.location.substringBeforeLast('/', "").let { p -> if (p.isEmpty()) newName else "$p/$newName" }) else it }
        prefs.edit().putString("recent", RecentCodec.encode(list)).apply()
    }

    /** Geri alınan dosyaları listeden çıkarır (izinleri de bırakır). */
    @Synchronized
    fun removeRecent(uris: List<Uri>) {
        val gone = uris.map { it.toString() }.toSet()
        val (removed, kept) = recent().partition { it.uri in gone }
        removed.filter { it.kind == "doc" }.forEach { release(Uri.parse(it.uri)) }
        prefs.edit().putString("recent", RecentCodec.encode(kept)).apply()
    }

    @Synchronized
    fun clearRecent() {
        recent().filter { it.kind == "doc" }.forEach { release(Uri.parse(it.uri)) }
        prefs.edit().remove("recent").apply()
    }
}
