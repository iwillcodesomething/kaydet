package io.github.iwillcodesomething.kaydet.core

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Bellekte çalışan hedef: MediaStore yerine testlerde kullanılır. */
class FakeDestination(preExisting: Collection<String> = emptyList()) : Destination {
    val files = linkedMapOf<String, ByteArray>().apply { preExisting.forEach { put(it, ByteArray(0)) } }
    val mimes = mutableMapOf<String, String>()
    var aborted = 0
    var failWriteAfter: Long? = null

    override fun exists(name: String) = files.containsKey(name)

    override fun create(name: String, mime: String): PendingTarget {
        val buf = ByteArrayOutputStream()
        return object : PendingTarget {
            override fun openOutput(): OutputStream = object : OutputStream() {
                var written = 0L
                override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)
                override fun write(b: ByteArray, off: Int, len: Int) {
                    val limit = failWriteAfter
                    if (limit != null && written + len > limit) throw IOException("write failed: ENOSPC (No space left on device)")
                    written += len
                    buf.write(b, off, len)
                }
            }
            override fun commit(): Saved {
                files[name] = buf.toByteArray(); mimes[name] = mime
                return Saved(name, name)
            }
            override fun abort() { aborted++ }
        }
    }
}

class FakeSource(
    private val name: String?,
    private val bytes: ByteArray,
    private val mime: String? = null,
    private val reportSize: Boolean = true,
    private val openError: Exception? = null,
) : SourceFile {
    override fun info() = SourceInfo(name, if (reportSize) bytes.size.toLong() else null, mime)
    override fun open(): InputStream { openError?.let { throw it }; return ByteArrayInputStream(bytes) }
}

/** Belleği doldurmadan büyük bir dosyayı taklit eden akış. */
class BigSource(private val size: Long) : SourceFile {
    override fun info() = SourceInfo("buyuk-video.mp4", size, "video/mp4")
    override fun open(): InputStream = object : InputStream() {
        var left = size
        override fun read(): Int = if (left-- > 0) 7 else -1
        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (left <= 0) return -1
            val n = minOf(len.toLong(), left).toInt()
            java.util.Arrays.fill(b, off, off + n, 7)
            left -= n
            return n
        }
    }
}

/** Yazılanı saymakla yetinen hedef (büyük dosya testi için). */
class CountingDestination : Destination {
    var bytes = 0L
    override fun exists(name: String) = false
    override fun create(name: String, mime: String) = object : PendingTarget {
        override fun openOutput() = object : OutputStream() {
            override fun write(b: Int) { bytes++ }
            override fun write(b: ByteArray, off: Int, len: Int) { bytes += len }
        }
        override fun commit() = Saved(name, null)
        override fun abort() {}
    }
}
