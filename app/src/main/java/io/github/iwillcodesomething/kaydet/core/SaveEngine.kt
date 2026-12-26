package io.github.iwillcodesomething.kaydet.core

import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.Date

/** Paylaşılan bir öğe hakkında kaynağın verdiği bilgiler (hepsi eksik olabilir). */
data class SourceInfo(val displayName: String?, val size: Long?, val mime: String?)

/** Kopyalanacak bir kaynak (Android'de bir content:// URI'si). */
interface SourceFile {
    fun info(): SourceInfo
    fun open(): InputStream
}

/** Dosyanın yazılacağı yer (Android'de MediaStore Downloads/Kaydet). */
interface Destination {
    /** Bu adda bir dosya bizim klasörümüzde zaten var mı? */
    fun exists(name: String): Boolean
    /** [name] adında yazılmaya hazır (bekleyen) bir dosya açar. */
    fun create(name: String, mime: String): PendingTarget
    /** Kullanıcıya gösterilecek konum, ör. "İndirilenler/Kaydet/ad.pdf". */
    fun describe(savedName: String): String = savedName
}

interface PendingTarget {
    fun openOutput(): OutputStream
    /** Yazmayı bitirir ve dosyanın gerçekte aldığı adı döner. */
    fun commit(): Saved
    /** Yarım kalan dosyayı siler. */
    fun abort()
}

/**
 * Kaydedilen dosya: [handle] Android'de dosyanın content:// URI'sidir; [folder] biliniyorsa
 * içinde bulunduğu klasörün adresi ("klasörde göster" için).
 */
data class Saved(val name: String, val handle: Any?, val folder: Any? = null)

enum class FailReason(val message: String) {
    NO_ACCESS("Paylaşan uygulama dosyaya erişim izni vermedi."),
    NOT_FOUND("Dosya bulunamadı ya da artık yok."),
    NO_SPACE("Telefonda yer kalmadı."),
    CANNOT_WRITE("Hedef klasöre yazılamadı. Klasör silinmiş ya da erişim kalkmış olabilir."),
    READ_ERROR("Dosya okunurken hata oluştu."),
    CANCELLED("İptal edildi."),
}

sealed class SaveResult {
    /** [duplicateOf]: "sor" kuralında, aynı içerikte daha önce kaydedilmiş dosya. */
    data class Success(val saved: Saved, val bytes: Long, val mime: String, val duplicateOf: KnownFile? = null) : SaveResult()
    /** "Kaydetme" kuralında aynı dosya zaten kayıtlı olduğu için kaydedilmedi. */
    data class Skipped(val name: String, val existing: KnownFile) : SaveResult()
    data class Failure(val nameHint: String?, val reason: FailReason, val detail: String?) : SaveResult()
}

/** İlerleme: [index]. dosya, şu ana dek [copied] bayt, toplam [total] bayt (bilinmiyorsa null). */
data class Progress(val index: Int, val count: Int, val name: String, val copied: Long, val total: Long?)

class CancelledException : IOException("cancelled")

/**
 * Asıl işi yapan sınıf: kaynakları okuyup hedefe kopyalar, adları belirler,
 * hataları anlaşılır nedenlere çevirir.
 */
class SaveEngine(
    private val destination: Destination,
    private val extForMime: (String) -> String?,
    private val mimeForExt: (String) -> String?,
    private val now: () -> Date = { Date() },
    private val bufferSize: Int = 256 * 1024,
    private val duplicates: DuplicateIndex? = null,
    private val policy: DuplicatePolicy = DuplicatePolicy.SAVE,
) {

    fun saveAll(
        sources: List<SourceFile>,
        isCancelled: () -> Boolean = { false },
        onProgress: (Progress) -> Unit = {},
    ): List<SaveResult> {
        val batchTime = now()
        return sources.mapIndexed { index, source ->
            if (isCancelled()) {
                SaveResult.Failure(null, FailReason.CANCELLED, null)
            } else {
                saveOne(source, index, sources.size, batchTime, isCancelled, onProgress)
            }
        }
    }

    /** Kaynağın bilgisinden kaydedilecek adı ve MediaStore'a verilecek MIME türünü üretir. */
    fun plan(info: SourceInfo, index: Int, batchTime: Date): Pair<String, String> {
        val sourceMime = info.mime?.takeUnless { it.isBlank() || it.contains('*') }
        val cleaned = FileNames.sanitize(info.displayName)
        val base = if (cleaned != null) {
            FileNames.ensureExtension(cleaned, sourceMime, extForMime)
        } else {
            FileNames.fallbackName(batchTime, index, sourceMime?.let(extForMime))
        }
        val name = FileNames.unique(base) { destination.exists(it) }
        // MIME türünü dosyanın kendi uzantısından alıyoruz; böylece sistem adın
        // sonuna başka bir uzantı eklemez ve orijinal ad korunur.
        val mime = FileNames.extensionOf(name)?.let(mimeForExt) ?: "application/octet-stream"
        return name to mime
    }

    private fun saveOne(
        source: SourceFile,
        index: Int,
        count: Int,
        batchTime: Date,
        isCancelled: () -> Boolean,
        onProgress: (Progress) -> Unit,
    ): SaveResult {
        val info = try {
            source.info()
        } catch (e: Exception) {
            SourceInfo(null, null, null)
        }
        // Ad belirlerken hedef klasöre bakılır; klasör silinmişse ya da erişim kalkmışsa
        // burada hata çıkabilir. Bu tek dosyanın hatası sayılır, işin tamamı durmaz.
        val (name, mime) = try {
            plan(info, index, batchTime)
        } catch (e: Exception) {
            return SaveResult.Failure(info.displayName, classifyWrite(e), e.message)
        }

        val input = try {
            source.open()
        } catch (e: Exception) {
            return SaveResult.Failure(info.displayName ?: name, classifyRead(e), e.message)
        }

        val target = try {
            destination.create(name, mime)
        } catch (e: Exception) {
            input.closeQuietly()
            return SaveResult.Failure(name, classifyWrite(e), e.message)
        }

        var copied = 0L
        // Kopyalarken SHA-256 da hesaplanır; dosya ikinci kez okunmaz.
        val digest = if (duplicates != null) MessageDigest.getInstance("SHA-256") else null
        try {
            input.use { ins ->
                target.openOutput().use { out ->
                    val buf = ByteArray(bufferSize)
                    onProgress(Progress(index, count, name, 0, info.size))
                    while (true) {
                        if (isCancelled()) throw CancelledException()
                        val n = try {
                            ins.read(buf)
                        } catch (e: IOException) {
                            throw ReadFailure(e)
                        }
                        if (n < 0) break
                        out.write(buf, 0, n)
                        digest?.update(buf, 0, n)
                        copied += n
                        onProgress(Progress(index, count, name, copied, info.size))
                    }
                }
            }
            val hash = digest?.digest()?.joinToString("") { "%02x".format(it) }
            // Yinelenen dizini yardımcıdır: okunamazsa ya da yazılamazsa kayıt yine de sürer.
            val match = if (hash != null) runCatching { duplicates?.find(copied, hash) }.getOrNull() else null
            if (match != null && policy == DuplicatePolicy.SKIP) {
                target.abortQuietly()
                return SaveResult.Skipped(name, match)
            }
            val saved = target.commit()
            // Buradan sonra dosya kaydedilmiştir: hiçbir hata onu silmemeli.
            if (hash != null) {
                runCatching { duplicates?.record(KnownFile(copied, hash, saved.name, saved.handle, destination.describe(saved.name))) }
            }
            return SaveResult.Success(saved, copied, mime, duplicateOf = match.takeIf { policy == DuplicatePolicy.ASK })
        } catch (e: Exception) {
            target.abortQuietly()
            val reason = when (e) {
                is CancelledException -> FailReason.CANCELLED
                is ReadFailure -> classifyRead(e.cause ?: e)
                else -> classifyWrite(e)
            }
            return SaveResult.Failure(name, reason, (e.cause ?: e).message)
        }
    }

    private class ReadFailure(cause: Throwable) : IOException(cause.message, cause)

    private fun classifyRead(e: Throwable): FailReason = when (e) {
        is SecurityException -> FailReason.NO_ACCESS
        is FileNotFoundException -> FailReason.NOT_FOUND
        else -> FailReason.READ_ERROR
    }

    private fun classifyWrite(e: Throwable): FailReason {
        val msg = (e.message ?: "") + " " + (e.cause?.message ?: "")
        return if (msg.contains("ENOSPC") || msg.contains("No space left", ignoreCase = true)) {
            FailReason.NO_SPACE
        } else {
            FailReason.CANNOT_WRITE
        }
    }

    private fun InputStream.closeQuietly() = try { close() } catch (_: Exception) {}
    private fun PendingTarget.abortQuietly() = try { abort() } catch (_: Exception) {}
}
