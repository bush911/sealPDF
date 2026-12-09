package cn.sealpdf.app.core.share

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream

/**
 * Handles secure read-only FileProvider handoff to WeChat / System Share Sheet,
 * SAF Save-As export, and Android 13+ sensitive-flagged clipboard copying.
 */
object WeChatShareHelper {

    private const val WECHAT_PACKAGE = "com.tencent.mm"

    fun isWeChatInstalled(context: Context): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    WECHAT_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(WECHAT_PACKAGE, 0)
            }
            true
        }.getOrDefault(false)
    }

    fun createShareUri(context: Context, file: File): Uri {
        val authority = "${context.packageName}.fileprovider"
        return FileProvider.getUriForFile(context, authority, file)
    }

    /**
     * Shares the encrypted document (`.pdf` or `.sealpdf`) directly into WeChat when installed,
     * otherwise falls back smoothly to the Android Share Sheet.
     */
    fun shareToWeChatOrChooser(
        context: Context,
        encryptedFile: File,
        displayName: String,
        mimeType: String = "application/pdf",
        preferDirectWeChat: Boolean = true
    ): Boolean {
        val uri = createShareUri(context, encryptedFile)
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, displayName)
            putExtra(Intent.EXTRA_SUBJECT, displayName)
            clipData = ClipData.newUri(context.contentResolver, displayName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        if (preferDirectWeChat && isWeChatInstalled(context)) {
            val wechatIntent = Intent(baseIntent).apply {
                setPackage(WECHAT_PACKAGE)
            }
            val handlers = context.packageManager.queryIntentActivities(wechatIntent, 0)
            if (handlers.isNotEmpty()) {
                return runCatching {
                    context.startActivity(wechatIntent)
                    true
                }.getOrElse {
                    launchSystemChooser(context, baseIntent, displayName)
                }
            }
        }

        return launchSystemChooser(context, baseIntent, displayName)
    }

    fun shareViaSystemChooser(
        context: Context,
        encryptedFile: File,
        displayName: String,
        mimeType: String = "application/pdf"
    ): Boolean {
        val uri = createShareUri(context, encryptedFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, displayName)
            clipData = ClipData.newUri(context.contentResolver, displayName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return launchSystemChooser(context, intent, displayName)
    }

    private fun launchSystemChooser(
        context: Context,
        sendIntent: Intent,
        displayName: String
    ): Boolean {
        return runCatching {
            val chooser = Intent.createChooser(sendIntent, "分享加密文档：$displayName").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun copyFileToUri(context: Context, sourceFile: File, destinationUri: Uri): Result<Unit> {
        return runCatching {
            context.contentResolver.openOutputStream(destinationUri, "w")?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out, bufferSize = 32 * 1024)
                }
            } ?: error("无法写入目标文件位置")
        }
    }

    fun copySensitivePassword(context: Context, password: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = ClipData.newPlainText("PDF 打开口令", password)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean("android.content.extra.IS_SENSITIVE", true)
            }
        }
        clipboard.setPrimaryClip(clip)
    }
}
