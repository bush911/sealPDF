package cn.sealpdf.app.core.pdf

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.security.SecureRandom

/**
 * Manages strictly app-private cache subdirectories with overwrite-before-delete cleanup.
 * No files are ever written to shared external storage unless explicitly chosen via SAF.
 */
object TempFileVault {

    private const val DIR_OUTGOING = "outgoing"
    private const val DIR_INCOMING = "incoming"
    private const val DIR_SCRATCH = "scratch"
    private const val DIR_VIEWER = "viewer"
    private const val MAX_WIPE_BYTES = 4 * 1024 * 1024 // Overwrite up to 4MB before unlinking

    private val secureRandom = SecureRandom()

    fun outgoingDir(context: Context): File = File(context.cacheDir, DIR_OUTGOING).apply { mkdirs() }
    fun incomingDir(context: Context): File = File(context.cacheDir, DIR_INCOMING).apply { mkdirs() }
    fun scratchDir(context: Context): File = File(context.cacheDir, DIR_SCRATCH).apply { mkdirs() }
    fun viewerDir(context: Context): File = File(context.cacheDir, DIR_VIEWER).apply { mkdirs() }

    /**
     * Stages a content:// URI into an app-private temporary file so PdfBox can read it safely
     * with random access without requesting storage permissions.
     */
    fun stageUriToPrivateFile(
        context: Context,
        uri: Uri,
        targetDir: File,
        prefix: String = "src"
    ): Pair<File, String> {
        targetDir.mkdirs()
        val displayName = resolveDisplayName(context, uri)
        val stagedFile = File(targetDir, "${prefix}_${System.nanoTime()}.pdf")

        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(stagedFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                }
            } ?: error("无法读取所选 PDF 文件流")
        } catch (e: Exception) {
            secureDelete(stagedFile)
            throw e
        }

        return stagedFile to displayName
    }

    fun resolveDisplayName(context: Context, uri: Uri): String {
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val name = cursor.getString(idx)
                            if (!name.isNullOrBlank()) return name
                        }
                    }
                }
            }
        }
        val fallback = uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        return fallback ?: "document.pdf"
    }

    fun secureDelete(file: File?) {
        if (file == null || !file.exists()) return
        if (file.isDirectory) {
            file.listFiles()?.forEach { secureDelete(it) }
            file.delete()
            return
        }
        runCatching {
            val length = file.length()
            if (length > 0L) {
                val wipeLen = length.coerceAtMost(MAX_WIPE_BYTES.toLong()).toInt()
                RandomAccessFile(file, "rws").use { raf ->
                    raf.seek(0L)
                    val buffer = ByteArray(16 * 1024)
                    var remaining = wipeLen
                    while (remaining > 0) {
                        secureRandom.nextBytes(buffer)
                        val chunk = remaining.coerceAtMost(buffer.size)
                        raf.write(buffer, 0, chunk)
                        remaining -= chunk
                    }
                }
            }
        }
        file.delete()
    }

    fun purgeDirectory(dir: File) {
        if (!dir.exists()) return
        dir.listFiles()?.forEach { secureDelete(it) }
    }

    fun purgeAllTempFiles(context: Context) {
        purgeDirectory(outgoingDir(context))
        purgeDirectory(incomingDir(context))
        purgeDirectory(scratchDir(context))
        purgeDirectory(viewerDir(context))
    }

    fun purgeNonOutgoing(context: Context) {
        purgeDirectory(incomingDir(context))
        purgeDirectory(scratchDir(context))
        purgeDirectory(viewerDir(context))
    }
}
