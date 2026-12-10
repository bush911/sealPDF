package cn.sealpdf.app.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import cn.sealpdf.app.core.crypto.EncryptionAlgorithm
import cn.sealpdf.app.core.crypto.OutputFormatMode
import cn.sealpdf.app.core.crypto.PasswordPreset
import cn.sealpdf.app.core.crypto.PasswordStrengthLevel
import cn.sealpdf.app.core.pdf.MetadataCategory
import cn.sealpdf.app.data.AppLanguage
import java.util.Locale

data class SealStrings(
    val isChinese: Boolean,

    // Common
    val appTitle: String,
    val appSubtitle: String,
    val backCd: String,
    val cancel: String,
    val confirm: String,
    val delete: String,
    val remove: String,
    val closeAndReturn: String,
    val processingLocalNote: String,
    val moreOptionsCd: String,

    // Home
    val homeShieldBadge: String,
    val homeHeroTitle: String,
    val homeHeroSubtitle: String,
    val homePickPdfBtn: String,
    val homeGroupTitle: String,
    val homeOfflineReaderTitle: String,
    val homeOfflineReaderSub: String,
    val homeCertTitle: String,
    val homeAppleMetaTitle: String,
    val homeAppleMetaSub: String,
    val cdCertManager: String,
    val cdSettings: String,

    // Configure Encrypt
    val configureTitle: String,
    val configureSubtitle: String,
    val metadataStripTitle: String,
    val metadataStripCleanSub: String,
    val metadataInspectBtnClean: String,
    val tabPassword: String,
    val tabCertificate: String,
    val setPasswordTitle: String,
    val setPasswordSub: String,
    val passwordFieldLabel: String,
    val passwordFieldPlaceholder: String,
    val passwordCopiedToast: String,
    val randomPasswordTitle: String,
    val certModeBannerTitle: String,
    val certModeBannerBody: String,
    val selectRecipientsTitle: String,
    val manageImportBtn: String,
    val emptyCertsHint: String,
    val recipientBookLabel: String,
    val myCertsLabel: String,
    val selfCertSuffix: String,
    val selfCertAutoUnlockPrefix: String,
    val privateKeyFingerprintPrefix: String,
    val publicKeyFingerprintPrefix: String,
    val outputModeSectionTitle: String,
    val certAlgoSectionTitle: String,
    val exclusiveBannerTitle: String,
    val exclusiveBannerBody: String,
    val aes256RecShort: String,
    val aes128CompatShort: String,
    val advancedTitle: String,
    val outputPreviewPrefix: String,
    val obfuscateNameTitle: String,
    val obfuscateNameSub: String,
    val customNameLabel: String,
    val allowPrintTitle: String,
    val allowPrintSub: String,
    val allowCopyTitle: String,
    val allowCopySub: String,
    val allowModifyTitle: String,
    val allowModifySub: String,
    val exclusivePolicyFootnote: String,
    val btnSealExclusiveAndStrip: String,
    val btnSealExclusive: String,
    val btnEncryptAndStrip: String,
    val btnEncryptOnly: String,

    // Inspect / Source Password
    val inspectingTitle: String,
    val sourceEncryptedTitle: String,
    val sourcePasswordLabel: String,
    val sourcePasswordWrong: String,
    val unlockContinueBtn: String,

    // Result Screen
    val resultTopTitle: String,
    val resultTopSub: String,
    val resultNewBtn: String,
    val resultHeroCert: String,
    val resultHeroExclusive: String,
    val resultHeroStandard: String,
    val badgeNoKeyReject: String,
    val badgeWeChatReject: String,
    val badgeNoPwdReject: String,
    val badgePkcs7Ok: String,
    val badgeGcmOk: String,
    val badgePwdOk: String,
    val badgeMetaClean: String,
    val authorizedRecipientsTitle: String,
    val openPasswordTitle: String,
    val copyPasswordBtn: String,
    val copyPasswordToast: String,
    val summaryTitle: String,
    val summaryMetaCleanEmpty: String,
    val summaryMetaKept: String,
    val guidanceTitle: String,
    val guidanceCert: String,
    val guidanceExclusive: String,
    val guidanceStandard: String,
    val shareWeChatExclusive: String,
    val shareWeChatCert: String,
    val shareWeChatStandard: String,
    val shareGenericExclusive: String,
    val shareGenericStandard: String,
    val menuSaveSaf: String,
    val menuSystemShare: String,
    val menuVerifySandbox: String,
    val btnVerifySandbox: String,
    val btnSaveToDevice: String,
    val btnBurnAfterShare: String,
    val btnBurnAndHome: String,
    val toastNoShareTarget: String,
    val toastNoChooser: String,

    // Metadata Sheet
    val metaSheetCleanTitle: String,
    val metaSheetWillStripSub: String,
    val metaSheetKeepSub: String,
    val metaSheetCleanBody: String,

    // Stealth Viewer
    val viewerLoadingTitle: String,
    val viewerErrorTitle: String,
    val viewerCertTopTitle: String,
    val viewerCertTopSub: String,
    val viewerCertShield: String,
    val viewerCertDesc: String,
    val viewerNoP12Title: String,
    val viewerNoP12Body: String,
    val viewerGoImportP12Btn: String,
    val viewerImportNewP12Btn: String,
    val viewerAutoMatchBtn: String,
    val viewerEnterP12PwdLabel: String,
    val viewerUnlockDocBtn: String,
    val viewerPwdTopTitle: String,
    val viewerPwdTopSub: String,
    val viewerPwdShieldExclusive: String,
    val viewerPwdShieldStandard: String,
    val viewerPwdDescExclusive: String,
    val viewerPwdDescStandard: String,
    val viewerEnterOpenPwdLabel: String,
    val viewerWrongPwdHint: String,
    val viewerDecryptingBtn: String,
    val viewerDecryptReadBtn: String,
    val viewerEncryptShortBtn: String,
    val viewerBottomCert: String,
    val viewerBottomExclusive: String,
    val viewerBottomEncrypted: String,
    val viewerBottomPlain: String,

    // Certificate Manager
    val certMgrTitle: String,
    val certMgrSubtitle: String,
    val certGuideTitle: String,
    val certGuideBody: String,
    val btnGenerateCert: String,
    val btnImportP12: String,
    val emptyIdentitiesTitle: String,
    val emptyIdentitiesBody: String,
    val groupLocalIdentities: String,
    val autoUnlockBadge: String,
    val manualPwdBadge: String,
    val btnShareCer: String,
    val btnExportP12: String,
    val btnImportRecipientCer: String,
    val emptyRecipientsTitle: String,
    val emptyRecipientsBody: String,
    val groupRecipients: String,
    val dialogGenTitle: String,
    val dialogGenNameLabel: String,
    val dialogGenNameHint: String,
    val dialogGenPwdLabel: String,
    val dialogGenPwdHint: String,
    val dialogAutoUnlockTitle: String,
    val dialogAutoUnlockSub: String,
    val dialogGenConfirm: String,
    val dialogImportP12Title: String,
    val dialogImportLabelOptional: String,
    val dialogImportPwdLabel: String,
    val dialogImportAutoTitle: String,
    val dialogImportAutoSub: String,
    val dialogImportConfirm: String,
    val dialogDeleteIdTitle: String,
    val dialogDeleteRecTitle: String,
    val toastDeletedId: String,
    val toastRemovedRec: String,
    val toastExportedP12: String,

    // Settings & About & Quick Guide
    val settingsTitle: String,
    val auditPassTitle: String,
    val auditPassBodyPrefix: String,
    val groupAppearance: String,
    val labelThemeMode: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val labelThemeColor: String,
    val labelLanguage: String,
    val langSystem: String,
    val langZh: String,
    val langEn: String,
    val groupSecurityDefaults: String,
    val labelDefaultAlgo: String,
    val algo256Rec: String,
    val algo128Compat: String,
    val toggleFlagSecureTitle: String,
    val toggleFlagSecureSub: String,
    val toggleStripMetaTitle: String,
    val toggleStripMetaSub: String,
    val toggleObfuscateTitle: String,
    val toggleObfuscateSub: String,
    val toggleAutoCleanTitle: String,
    val toggleAutoCleanSub: String,
    val actionPurgeCacheTitle: String,
    val actionPurgeCacheSub: String,
    val toastPurgedCache: String,
    val groupCertsAndHelp: String,
    val rowCertMgrTitle: String,
    val rowQuickGuideTitle: String,
    val rowQuickGuideSub: String,
    val rowAboutTitle: String,
    val aboutTitle: String,
    val aboutLicenseBadge: String,
    val aboutGroupSecurity: String,
    val aboutBullet1: String,
    val aboutBullet2: String,
    val aboutBullet3: String,
    val aboutBullet4: String,
    val aboutGroupOpenSource: String,
    val aboutRepoTitle: String,
    val quickGuideTitle: String,
    val guideStep1Title: String,
    val guideStep1Body: String,
    val guideStep2Title: String,
    val guideStep2Body: String,
    val guideStep3Title: String,
    val guideStep3Body: String,
    val guideStep4Title: String,
    val guideStep4Body: String
) {
    fun homeCertSummary(identities: Int, recipients: Int): String =
        if (isChinese) {
            "我的证书 $identities · 好友公钥 $recipients（免传口令，兼容 Acrobat/Foxit）"
        } else {
            "$identities My IDs · $recipients Recipients (Passwordless, Acrobat/Foxit compatible)"
        }

    fun settingsCertSummary(identities: Int, recipients: Int): String =
        if (isChinese) "我的私钥身份 $identities · 好友公钥簿 $recipients"
        else "$identities Private IDs · $recipients Public Certs"

    fun settingsAboutSummary(version: String): String =
        if (isChinese) "版本 v$version · GPL-3.0 零联网开源架构"
        else "Version v$version · GPL-3.0 Zero-Network Open Source"

    fun detectedMetadataSub(count: Int): String =
        if (isChinese) "检出 $count 项作者/软件/XMP 痕迹"
        else "$count author/software/XMP traces detected"

    fun detectedMetadataBtn(count: Int): String =
        if (isChinese) "查看检出的 $count 项元数据详情"
        else "Inspect $count detected metadata items"

    fun metaSheetFoundTitle(count: Int): String =
        if (isChinese) "检出 $count 项隐私元数据"
        else "$count Metadata Items Detected"

    fun btnEncryptWithCerts(count: Int): String =
        if (isChinese) "使用 $count 张证书加密并净化"
        else "Encrypt & Sanitize with $count Cert(s)"

    fun fileMetaLine(pages: Int, sizeStr: String, version: Float, wasEncrypted: Boolean): String =
        if (isChinese) {
            buildString {
                append("$pages 页 · $sizeStr · PDF $version")
                if (wasEncrypted) append(" · 已解锁重加密")
            }
        } else {
            buildString {
                append("$pages pages · $sizeStr · PDF $version")
                if (wasEncrypted) append(" · Unlocked for re-encryption")
            }
        }

    fun sourceEncryptedBody(name: String): String =
        if (isChinese) "「$name」已有打开口令，请先输入原口令解锁，再执行净化与重新加密。"
        else "\"$name\" is already password-protected. Enter the current password to unlock before sanitizing and re-encrypting."

    fun resultStatsLine(pages: Int, sizeStr: String, durationMs: Long): String =
        if (isChinese) "共 $pages 页 · $sizeStr · 耗时 $durationMs ms\n"
        else "$pages pages · $sizeStr · $durationMs ms\n"

    fun resultRemovedMetaText(total: Int, preview: List<String>): String =
        if (isChinese) {
            buildString {
                append("已彻底剥离 $total 项隐私痕迹")
                if (preview.isNotEmpty()) append("（含 ${preview.take(4).joinToString("、")}）")
                append("，并已全量重写丢弃历史增量记录。")
            }
        } else {
            buildString {
                append("Stripped $total metadata traces")
                if (preview.isNotEmpty()) append(" (${preview.take(4).joinToString(", ")})")
                append(" and rewrote the document cleanly to discard incremental edit history.")
            }
        }

    fun viewerTopSubtitle(
        page: Int,
        total: Int,
        isCert: Boolean,
        certLabel: String?,
        isExclusive: Boolean
    ): String = if (isChinese) {
        when {
            isCert -> "第 $page / $total 页 · 证书「${certLabel.orEmpty()}」免口令解密"
            isExclusive -> "第 $page / $total 页 · 专享密匣 · 防截屏禁导出"
            else -> "第 $page / $total 页 · 零联网防截屏沙箱"
        }
    } else {
        when {
            isCert -> "Page $page / $total · Cert \"${certLabel.orEmpty()}\" unlocked"
            isExclusive -> "Page $page / $total · Exclusive Vault · No Screenshot/Export"
            else -> "Page $page / $total · Zero-Network Anti-Screenshot Sandbox"
        }
    }

    fun viewerCertItemSub(autoUnlock: Boolean, fpPrefix: String): String =
        if (isChinese) {
            if (autoUnlock) "点击直接免口令尝试解锁 · 指纹 $fpPrefix…"
            else "点击输入私钥密码解锁 · 指纹 $fpPrefix…"
        } else {
            if (autoUnlock) "Tap for passwordless unlock · FP $fpPrefix…"
            else "Tap to enter private key passphrase · FP $fpPrefix…"
        }

    fun viewerP12DialogTitle(label: String): String =
        if (isChinese) "输入「$label」私钥密码" else "Passphrase for \"$label\""

    fun tabIdentitiesLabel(count: Int): String =
        if (isChinese) "我的证书 ($count)" else "My IDs ($count)"

    fun tabRecipientsLabel(count: Int): String =
        if (isChinese) "好友公钥簿 ($count)" else "Recipients ($count)"

    fun certValidUntil(bits: Int, dateStr: String): String =
        if (isChinese) "RSA-$bits · 有效期至 $dateStr" else "RSA-$bits · Valid until $dateStr"

    fun dialogDeleteIdBody(label: String): String =
        if (isChinese) "删除「$label」后，如果你没有导出过 .p12 备份，今后将无法打开用此证书加密过的 PDF 文档。确定删除吗？"
        else "After deleting \"$label\", you will no longer be able to decrypt PDFs locked to this certificate unless you backed up the .p12 file. Continue?"

    fun dialogDeleteRecBody(label: String): String =
        if (isChinese) "确定从公钥簿中移除「$label」吗？"
        else "Remove \"$label\" from your recipient certificate book?"

    fun auditCountFallback(count: Int): String =
        if (isChinese) "已声明系统权限数：$count" else "Declared permissions: $count"

    fun presetLabel(preset: PasswordPreset): String = when (preset) {
        PasswordPreset.READABLE_GROUPS -> if (isChinese) "易读分组" else "Readable Groups"
        PasswordPreset.ALPHANUMERIC -> if (isChinese) "高强字母数字" else "Alphanumeric 14"
        PasswordPreset.FULL_SYMBOL -> if (isChinese) "极强含符号" else "Full Symbols 16"
    }

    fun strengthLabel(level: PasswordStrengthLevel): String = when (level) {
        PasswordStrengthLevel.EMPTY -> if (isChinese) "未设置" else "Empty"
        PasswordStrengthLevel.WEAK -> if (isChinese) "偏弱" else "Weak"
        PasswordStrengthLevel.FAIR -> if (isChinese) "中等" else "Fair"
        PasswordStrengthLevel.STRONG -> if (isChinese) "强" else "Strong"
        PasswordStrengthLevel.EXCELLENT -> if (isChinese) "极强" else "Excellent"
    }

    fun strengthHint(level: PasswordStrengthLevel, entropyBits: Double): String = if (isChinese) {
        when (level) {
            PasswordStrengthLevel.EMPTY -> "请输入打开口令，建议 8 位以上包含字母与数字"
            PasswordStrengthLevel.WEAK -> "口令较短或过于简单，容易被离线暴力破解"
            PasswordStrengthLevel.FAIR -> "中等强度，建议增加至 10 位以上或混用大小写"
            PasswordStrengthLevel.STRONG -> "高强度口令，可有效抵御离线破解"
            PasswordStrengthLevel.EXCELLENT -> "极强口令（约 ${entropyBits.toInt()} bit 熵），安全性极佳"
        }
    } else {
        when (level) {
            PasswordStrengthLevel.EMPTY -> "Enter an open password (8+ mixed characters recommended)"
            PasswordStrengthLevel.WEAK -> "Too short or predictable — vulnerable to offline brute-force"
            PasswordStrengthLevel.FAIR -> "Moderate strength — consider 10+ mixed characters"
            PasswordStrengthLevel.STRONG -> "Strong password resistant to offline cracking"
            PasswordStrengthLevel.EXCELLENT -> "Excellent strength (~${entropyBits.toInt()}-bit entropy)"
        }
    }

    fun outputModeShort(mode: OutputFormatMode): String = when (mode) {
        OutputFormatMode.STANDARD_PDF -> if (isChinese) "通用加密 PDF" else "Standard PDF"
        OutputFormatMode.SEALPDF_EXCLUSIVE -> if (isChinese) "密匣专享格式" else "Exclusive Vault"
    }

    fun outputModeBadge(mode: OutputFormatMode): String = when (mode) {
        OutputFormatMode.STANDARD_PDF -> if (isChinese) "兼容 iPhone · 通用" else "iOS Zero-Install · Universal"
        OutputFormatMode.SEALPDF_EXCLUSIVE -> if (isChinese) "仅限 PDF 密匣 · 防截屏" else "SealPDF Only · Anti-Screenshot"
    }

    fun outputModeDesc(mode: OutputFormatMode): String = when (mode) {
        OutputFormatMode.STANDARD_PDF -> if (isChinese) {
            "输出国际标准加密 .pdf；iPhone 无需安装第三方软件即可在微信或自带「文件 / 图书」输口令阅读。"
        } else {
            "Outputs an ISO-standard encrypted .pdf. iPhone recipients can open it natively via QuickLook / Files / Books without installing third-party apps."
        }
        OutputFormatMode.SEALPDF_EXCLUSIVE -> if (isChinese) {
            "Argon2id + AES-256-GCM 封装；微信、WPS 与第三方 PDF 软件完全无法打开，强制仅限安卓端 PDF 密匣零联网防截屏阅读。"
        } else {
            "Argon2id + AES-256-GCM container unreadable by WeChat, WPS, or browsers — enforces Android SealPDF offline anti-screenshot viewing."
        }
    }

    fun algoDesc(algo: EncryptionAlgorithm): String = when (algo) {
        EncryptionAlgorithm.AES_256 -> if (isChinese) {
            "抗暴力破解最强；iPhone（iOS 11+）与现代阅读器原生支持"
        } else {
            "Strongest brute-force resistance; natively supported on iOS 11+ and modern viewers"
        }
        EncryptionAlgorithm.AES_128 -> if (isChinese) {
            "对旧设备及部分安卓微信内置查看器兼容性更高，强制 AES 非 RC4"
        } else {
            "Broader legacy & built-in mobile viewer compatibility (enforces AES, never RC4)"
        }
    }

    fun metadataCategoryLabel(category: MetadataCategory): String = when (category) {
        MetadataCategory.DOC_INFO -> if (isChinese) "文档属性 (/Info)" else "Document Info (/Info)"
        MetadataCategory.CUSTOM_INFO -> if (isChinese) "自定义字段" else "Custom Field"
        MetadataCategory.XMP_CATALOG -> if (isChinese) "文档级 XMP 流" else "Catalog XMP"
        MetadataCategory.XMP_PAGE -> if (isChinese) "页面级 XMP 流" else "Page XMP"
        MetadataCategory.XMP_XOBJECT -> if (isChinese) "内嵌图片/对象元数据" else "Embedded XObject"
        MetadataCategory.PIECE_INFO -> if (isChinese) "软件私有工程数据" else "Private PieceInfo"
        MetadataCategory.THUMBNAIL -> if (isChinese) "旧版页面缩略图" else "Page Thumbnail"
    }

    companion object {
        fun resolve(language: AppLanguage, locale: Locale = Locale.getDefault()): SealStrings {
            val useZh = when (language) {
                AppLanguage.ZH -> true
                AppLanguage.EN -> false
                AppLanguage.SYSTEM -> locale.language.equals("zh", ignoreCase = true)
            }
            return if (useZh) ZhSealStrings else EnSealStrings
        }
    }
}

val LocalSealStrings = staticCompositionLocalOf { ZhSealStrings }

val ZhSealStrings = SealStrings(
    isChinese = true,
    appTitle = "PDF 密匣",
    appSubtitle = "SealPDF · 零联网本地隐私封缄",
    backCd = "返回",
    cancel = "取消",
    confirm = "确认",
    delete = "确认删除",
    remove = "移除",
    closeAndReturn = "关闭并返回",
    processingLocalNote = "全程本地计算，绝无数据上传",
    moreOptionsCd = "更多导出与分享选项",

    homeShieldBadge = "纯离线运行 · 0 网络权限 · 口令 / 证书双模",
    homeHeroTitle = "选择要加密的 PDF",
    homeHeroSubtitle = "本地强加密并彻底剥离隐私元数据\n支持苹果免装软件口令直开、X.509 证书加密与安卓防截屏密匣",
    homePickPdfBtn = "从手机选择 PDF 文档",
    homeGroupTitle = "离线沙箱与证书",
    homeOfflineReaderTitle = "离线防截屏沙箱阅读",
    homeOfflineReaderSub = "零联网解密验证：支持口令 PDF、X.509 证书 PDF（免口令）与 .sealpdf 专享密匣",
    homeCertTitle = "X.509 证书加密与私钥簿",
    homeAppleMetaTitle = "苹果免装软件 + 深度元数据净化",
    homeAppleMetaSub = "默认 AES-256，iPhone 原生输口令直开；彻底剥离作者、软件、XMP 与历史记录",
    cdCertManager = "证书与密钥管理",
    cdSettings = "设置与安全",

    configureTitle = "配置本地加密",
    configureSubtitle = "纯离线处理 · 口令 / X.509 证书 / 专享密匣",
    metadataStripTitle = "深度剥离隐私元数据",
    metadataStripCleanSub = "全量重写并清除隐藏历史痕迹",
    metadataInspectBtnClean = "查看元数据体检详情",
    tabPassword = "口令加密",
    tabCertificate = "证书加密 (X.509)",
    setPasswordTitle = "设置打开口令",
    setPasswordSub = "朋友收到文件后，需输入此口令才能在本地解密阅读",
    passwordFieldLabel = "打开口令（User Password）",
    passwordFieldPlaceholder = "输入口令或点击下方一键生成",
    passwordCopiedToast = "口令已安全复制（已标记敏感内容）",
    randomPasswordTitle = "离线随机生成强口令",
    certModeBannerTitle = "ISO 32000 PKCS#7 公钥证书加密 · 免传文档口令",
    certModeBannerBody = "接收方通过对应私钥 (.p12) 直接解锁，支持本机 PDF 密匣免口令离线打开及 PC 端 Adobe Acrobat / Foxit 互通。\n⚠️ 苹果自带预览与 PC 浏览器暂不支持证书加密 PDF。",
    selectRecipientsTitle = "选择授权接收人证书（可多选）",
    manageImportBtn = "管理 / 导入",
    emptyCertsHint = "尚未导入好友公钥 (.cer) 或生成个人证书。请点右上角「管理 / 导入」一键生成或导入好友公钥证书。",
    recipientBookLabel = "好友公钥簿",
    myCertsLabel = "我的证书（勾选后允许你自己在本机打开并执行解密自检）",
    selfCertSuffix = "（我）",
    selfCertAutoUnlockPrefix = "本机免口令自动解密 · ",
    privateKeyFingerprintPrefix = "私钥指纹 ",
    publicKeyFingerprintPrefix = "公钥指纹 ",
    outputModeSectionTitle = "输出格式与加密标准",
    certAlgoSectionTitle = "PKCS#7 证书加密算法强度",
    exclusiveBannerTitle = "Argon2id + AES-256-GCM 强制专享密匣",
    exclusiveBannerBody = "微信内置、WPS、Acrobat 与浏览器均无法打开此文件，强制仅限安卓端「PDF 密匣」零联网防截屏阅读，且禁止导出明文。\n⚠️ 发给 iPhone 好友请切回「通用加密 PDF」。",
    aes256RecShort = "AES-256 推荐",
    aes128CompatShort = "AES-128 兼容",
    advancedTitle = "高级隐私与权限",
    outputPreviewPrefix = "输出名预览：",
    obfuscateNameTitle = "输出文件名随机脱敏",
    obfuscateNameSub = "防止文件名本身在微信聊天记录中泄露敏感主题",
    customNameLabel = "自定义输出文件名（可选）",
    allowPrintTitle = "允许打印文档",
    allowPrintSub = "PDF 标准权限标志",
    allowCopyTitle = "允许复制文本内容",
    allowCopySub = "关闭后可阻止遵循规范的阅读器直接复制文字",
    allowModifyTitle = "允许修改或增删页面",
    allowModifySub = "关闭后将禁止编辑文档结构",
    exclusivePolicyFootnote = "密匣专享模式自动强制锁定：禁止截屏录屏（FLAG_SECURE）、禁止导出明文、仅限安卓端 PDF 密匣离线解密渲染。",
    btnSealExclusiveAndStrip = "封缄为专享密匣并净化元数据",
    btnSealExclusive = "封缄为安卓专享密匣 (.sealpdf)",
    btnEncryptAndStrip = "本地加密并净化元数据",
    btnEncryptOnly = "开始本地加密",

    inspectingTitle = "正在本地体检 PDF 与元数据…",
    sourceEncryptedTitle = "原文件已加密",
    sourcePasswordLabel = "原打开口令",
    sourcePasswordWrong = "口令错误，请重试",
    unlockContinueBtn = "解锁继续",

    resultTopTitle = "封缄完成",
    resultTopSub = "点击左上角返回首页，或点右侧新建",
    resultNewBtn = "新加密",
    resultHeroCert = "证书加密完成 · 自检通过",
    resultHeroExclusive = "专享密匣封缄 · 自检通过",
    resultHeroStandard = "加密完成 · 本地自检通过",
    badgeNoKeyReject = "无私钥拒开 ✓",
    badgeWeChatReject = "微信/WPS 拒开 ✓",
    badgeNoPwdReject = "无密拒开 ✓",
    badgePkcs7Ok = "PKCS#7 验通 ✓",
    badgeGcmOk = "GCM 防篡改验通 ✓",
    badgePwdOk = "口令验通 ✓",
    badgeMetaClean = "元数据已净空 ✓",
    authorizedRecipientsTitle = "已授权证书接收人（无需发送口令）",
    openPasswordTitle = "打开口令",
    copyPasswordBtn = "复制口令",
    copyPasswordToast = "口令已安全复制（系统悬浮预览已屏蔽）",
    summaryTitle = "文件与净化摘要",
    summaryMetaCleanEmpty = "原文件未检出显式元数据，已执行全量重写以清除潜在历史记录。",
    summaryMetaKept = "已按你的配置保留原有元数据。",
    guidanceTitle = "发送与打开指引",
    guidanceCert = "此 PDF 已采用公钥证书加密，可直接发送微信无需额外传口令。接收方用 PDF 密匣（本机免口令自动匹配私钥）或 PC 端 Adobe Acrobat / Foxit（导入对应 .p12）即可直接阅读。",
    guidanceExclusive = "请勿把口令明文发在同一个微信聊天窗口。此 .sealpdf 文件微信与任何第三方软件均无法打开，安卓接收方点「用其他应用打开 → PDF 密匣」即可在防截屏零联网沙箱中阅读。",
    guidanceStandard = "请勿把口令明文发在同一个微信聊天窗口，建议通过电话、短信或口头告知。苹果接收方可在微信直接打开或点「用其他应用打开 → 图书/文件」；安卓可用本应用离线防截屏打开。",
    shareWeChatExclusive = "发送专享密匣给微信好友",
    shareWeChatCert = "发送证书加密 PDF 给微信好友",
    shareWeChatStandard = "发送给微信好友",
    shareGenericExclusive = "分享专享密匣文件",
    shareGenericStandard = "分享加密 PDF",
    menuSaveSaf = "另存到手机目录 (SAF)",
    menuSystemShare = "通过系统分享给其他应用",
    menuVerifySandbox = "在离线沙箱中验看此加密文件",
    btnVerifySandbox = "离线沙箱验看",
    btnSaveToDevice = "另存到手机",
    btnBurnAfterShare = "发送完成 · 销毁临时副本并返回首页",
    btnBurnAndHome = "销毁临时副本并返回首页",
    toastNoShareTarget = "未找到可接收该文件的应用",
    toastNoChooser = "无法唤起系统分享面板",

    metaSheetCleanTitle = "未检出显式元数据",
    metaSheetWillStripSub = "加密时将全量清除并重写文件，同时丢弃历史增量编辑记录",
    metaSheetKeepSub = "当前未开启元数据剥离，建议开启以防泄露作者与软件痕迹",
    metaSheetCleanBody = "原文档未发现作者、软件工具、XMP 或私有 PieceInfo 字段。启用「深度剥离」后，保存时仍会执行全量重写以消除隐藏的历史增量数据。",

    viewerLoadingTitle = "正在载入离线安全沙箱…",
    viewerErrorTitle = "无法打开文档",
    viewerCertTopTitle = "证书加密 PDF 解锁",
    viewerCertTopSub = "ISO 32000 PKCS#7 · 零联网防截屏沙箱",
    viewerCertShield = "私钥证书匹配解密 · 零联网 · 防截屏",
    viewerCertDesc = "此 PDF 使用 X.509 公钥证书加密，需要匹配的本地 .p12 私钥证书才能解密阅读。",
    viewerNoP12Title = "本机尚未导入任何私钥证书 (.p12)",
    viewerNoP12Body = "请先进入「证书与密钥管理」导入你对应的 .p12 / .pfx 私钥，返回后点重试即可自动免口令解锁。",
    viewerGoImportP12Btn = "去导入 .p12 私钥证书",
    viewerImportNewP12Btn = "导入新 .p12 证书",
    viewerAutoMatchBtn = "自动匹配本机证书",
    viewerEnterP12PwdLabel = "私钥保护密码",
    viewerUnlockDocBtn = "解锁文档",
    viewerPwdTopTitle = "离线安全阅览",
    viewerPwdTopSub = "零联网防截屏沙箱",
    viewerPwdShieldExclusive = "专享密匣 · 仅限本应用 · 防截屏 · 禁导出",
    viewerPwdShieldStandard = "离线沙箱解密 · 零联网 · 防截屏",
    viewerPwdDescExclusive = "此文件采用 Argon2id + AES-256-GCM 专享容器保护，仅限 PDF 密匣离线解密阅读，全程禁止截屏与明文导出",
    viewerPwdDescStandard = "文档已加密，输入打开口令后在纯离线内存中解密，退出即销毁",
    viewerEnterOpenPwdLabel = "输入打开口令",
    viewerWrongPwdHint = "口令不正确，请核对大小写后重试",
    viewerDecryptingBtn = "正在本地解密…",
    viewerDecryptReadBtn = "本地解密阅读",
    viewerEncryptShortBtn = "加密",
    viewerBottomCert = "已通过本机私钥免口令解密 · 防截屏 · 退出彻底销毁",
    viewerBottomExclusive = "专享密匣受保护阅览中 · 禁止截屏与导出 · 退出彻底销毁",
    viewerBottomEncrypted = "明文句柄已从磁盘解除链接 · 退出即彻底销毁",
    viewerBottomPlain = "纯离线本地预览 · 支持双击缩放或右上角一键加密",

    certMgrTitle = "证书与密钥管理",
    certMgrSubtitle = "ISO 32000 PKCS#7 · 公钥上锁 / 私钥免口令解锁",
    certGuideTitle = "免口令证书加密怎么用？",
    certGuideBody = "① 接收方在「我的证书」一键生成证书，把公钥 (.cer) 微信发给你；\n② 你在「好友公钥簿」导入对方 .cer，加密时选择「证书加密」并勾选对方；\n③ 发过去后无需再传文档口令，对方用 PDF 密匣（或电脑 Acrobat / Foxit 导入 .p12）即可直接打开。",
    btnGenerateCert = "一键生成证书",
    btnImportP12 = "导入 .p12",
    emptyIdentitiesTitle = "还没有个人私钥证书",
    emptyIdentitiesBody = "点击上方「一键生成证书」即可在本地生成标准 RSA-2048 X.509 密钥对。私钥严格留在本机（禁用云备份），公钥 .cer 可放心发给好友用于给你加密 PDF。",
    groupLocalIdentities = "本机私钥身份（用于打开证书加密的 PDF）",
    autoUnlockBadge = "本机免口令自动匹配 ✓",
    manualPwdBadge = "解密需输私钥密码",
    btnShareCer = "发公钥 .cer",
    btnExportP12 = "导出 .p12",
    btnImportRecipientCer = "导入好友公钥证书 (.cer / .crt / .pem)",
    emptyRecipientsTitle = "好友公钥簿为空",
    emptyRecipientsBody = "让好友导出他们的 .cer 公钥发给你后，点上方按钮导入这里。公钥仅用于加密，可安全存放在列表中反复使用。",
    groupRecipients = "已导入接收人公钥（加密时可多选）",
    dialogGenTitle = "一键生成个人 X.509 证书",
    dialogGenNameLabel = "证书名称（如你的名字/设备名）",
    dialogGenNameHint = "例如：我的安卓手机",
    dialogGenPwdLabel = "私钥备份保护密码（用于导出 .p12）",
    dialogGenPwdHint = "至少 4 位，导入电脑 Acrobat 时使用",
    dialogAutoUnlockTitle = "本机免口令自动匹配解锁",
    dialogAutoUnlockSub = "通过 AndroidKeyStore 托管密码，打开证书加密 PDF 无需再输密码",
    dialogGenConfirm = "立即生成",
    dialogImportP12Title = "导入 .p12 / .pfx 私钥证书",
    dialogImportLabelOptional = "自定义备注名（可选）",
    dialogImportPwdLabel = "请输入此 .p12 证书保护密码",
    dialogImportAutoTitle = "允许本机免口令自动解密",
    dialogImportAutoSub = "本机硬件 Keystore 托管密码，后续收到证书加密 PDF 直接打开",
    dialogImportConfirm = "验证并导入",
    dialogDeleteIdTitle = "删除我的私钥证书？",
    dialogDeleteRecTitle = "移除好友公钥？",
    toastDeletedId = "已安全删除私钥证书",
    toastRemovedRec = "已移除接收人公钥",
    toastExportedP12 = "已导出 .p12 私钥备份（可导入电脑 Acrobat / Foxit）",

    settingsTitle = "设置与安全",
    auditPassTitle = "系统权限实时自检通过：0 网络权限 · 0 存储权限",
    auditPassBodyPrefix = "本应用不具备联网能力，且已禁用 Android 云备份（allowBackup=false），全部加密、净化与证书操作均在本地沙箱完成。",
    groupAppearance = "外观与语言",
    labelThemeMode = "主题模式",
    themeSystem = "跟随系统",
    themeLight = "浅色",
    themeDark = "深色",
    labelThemeColor = "主题配色",
    labelLanguage = "界面语言",
    langSystem = "跟随系统",
    langZh = "简体中文",
    langEn = "English",
    groupSecurityDefaults = "加密与隐私策略",
    labelDefaultAlgo = "默认 PDF 加密算法",
    algo256Rec = "AES-256（推荐）",
    algo128Compat = "AES-128（高兼容）",
    toggleFlagSecureTitle = "防截屏与录屏保护 (FLAG_SECURE)",
    toggleFlagSecureSub = "防止口令界面及系统最近任务截留敏感画面（离线阅读器始终强制开启）",
    toggleStripMetaTitle = "默认开启深度元数据剥离",
    toggleStripMetaSub = "自动清空作者、导出软件、XMP、缩略图与历史增量编辑记录",
    toggleObfuscateTitle = "默认开启输出文件名脱敏",
    toggleObfuscateSub = "自动重命名为 DOC_日期_随机码，避免文件名泄露文档主题",
    toggleAutoCleanTitle = "每次启动自动清理临时缓存",
    toggleAutoCleanSub = "随机字节覆写并销毁上次会话残留的私有待分享文件",
    actionPurgeCacheTitle = "立即覆写并清空全部临时缓存",
    actionPurgeCacheSub = "销毁 outgoing / scratch / viewer 私有临时文件",
    toastPurgedCache = "全部私有临时缓存已覆写并销毁",
    groupCertsAndHelp = "证书与帮助",
    rowCertMgrTitle = "证书与密钥管理 (X.509 / PKCS#7)",
    rowQuickGuideTitle = "快速操作指南",
    rowQuickGuideSub = "口令加密、证书免密打开与专享密匣 1 分钟上手",
    rowAboutTitle = "关于 PDF 密匣",
    aboutTitle = "关于 PDF 密匣",
    aboutLicenseBadge = "GPL-3.0",
    aboutGroupSecurity = "安全架构声明",
    aboutBullet1 = "• 零网络权限：安装包彻底不含 INTERNET / NETWORK 权限，从操作系统底层阻断任何网络外传。",
    aboutBullet2 = "• 标准跨端兼容：支持 ISO 32000-2 AES-256/128 口令加密（iPhone 零第三方软件直开）以及 ISO 32000 PKCS#7 X.509 公钥证书加密（Acrobat / Foxit 互通）。",
    aboutBullet3 = "• 安卓强管控专享：支持 Argon2id + 分块 AES-256-GCM 密匣容器（.sealpdf），拦截微信与第三方软件打开，配合 FLAG_SECURE 与 Unlink-While-Open 句柄防截屏防留痕。",
    aboutBullet4 = "• 开源协议与致谢：遵循 GNU GPL-3.0 协议。致谢 Google Gemini、Apache PDFBox-Android (Apache 2.0)、BouncyCastle (MIT)、Jetpack Compose Material 3 Expressive。",
    aboutGroupOpenSource = "开源项目",
    aboutRepoTitle = "GitHub 源代码仓库",
    quickGuideTitle = "快速操作指南",
    guideStep1Title = "发给苹果或通用好友（口令加密）",
    guideStep1Body = "首页选 PDF → 输入或一键生成强口令 → 默认「通用加密 PDF + AES-256」→ 发给微信好友。请通过电话/短信另行告知口令；iPhone 无需装软件，微信或自带「文件 / 图书」即可输口令打开。",
    guideStep2Title = "免传口令的证书加密（X.509 / PKCS#7）",
    guideStep2Body = "接收方在「证书管理」一键生成个人证书，把公钥 (.cer) 发给发送方；发送方导入公钥并在加密时切换「证书加密」勾选对方。发出后无需传口令，安卓端用本应用自动免密秒开；Windows 端双击 .p12 导入系统个人证书库后，Adobe Acrobat 也可免口令直开。",
    guideStep3Title = "安卓强制专享密匣（.sealpdf）",
    guideStep3Body = "仅发给装了 PDF 密匣的安卓好友时可切换此模式：微信、WPS、浏览器均无法打开，强制仅限本应用防截屏零联网沙箱阅览，且禁止导出明文（苹果手机无法直接打开此格式）。",
    guideStep4Title = "隐私收尾与备份提醒",
    guideStep4Body = "加密时默认彻底剥离作者、导出软件、XMP 与历史编辑痕迹；发完微信后建议点「销毁临时副本」。个人私钥证书 (.p12) 绝不云备份，请及时导出备份以防卸载丢失。"
)

val EnSealStrings = SealStrings(
    isChinese = false,
    appTitle = "SealPDF",
    appSubtitle = "Zero-Network Local PDF Encryption",
    backCd = "Back",
    cancel = "Cancel",
    confirm = "Confirm",
    delete = "Delete",
    remove = "Remove",
    closeAndReturn = "Close & Return",
    processingLocalNote = "100% local computation · Zero network upload",
    moreOptionsCd = "More export and share options",

    homeShieldBadge = "Offline Only · 0 Network Perms · Password / X.509",
    homeHeroTitle = "Select a PDF to Seal",
    homeHeroSubtitle = "Strong local encryption with deep metadata wiping.\nNative iOS open without apps, X.509 certificates, or Android anti-screenshot vault.",
    homePickPdfBtn = "Choose PDF Document",
    homeGroupTitle = "Offline Sandbox & Certificates",
    homeOfflineReaderTitle = "Anti-Screenshot Offline Viewer",
    homeOfflineReaderSub = "Zero-network local reader for password PDFs, X.509 cert PDFs (passwordless), & .sealpdf vaults",
    homeCertTitle = "X.509 Certificates & Keys",
    homeAppleMetaTitle = "iOS Zero-Install + Deep Metadata Wipe",
    homeAppleMetaSub = "AES-256 default opens natively on iPhone; strips author, creator, XMP & edit history",
    cdCertManager = "Certificate Manager",
    cdSettings = "Settings & Security",

    configureTitle = "Configure Encryption",
    configureSubtitle = "100% Offline · Password / X.509 / Exclusive Vault",
    metadataStripTitle = "Deep Metadata Sanitization",
    metadataStripCleanSub = "Full non-incremental rewrite discards hidden edit history",
    metadataInspectBtnClean = "Inspect Metadata Audit",
    tabPassword = "Password",
    tabCertificate = "Certificate (X.509)",
    setPasswordTitle = "Set Open Password",
    setPasswordSub = "Recipients will need this password to unlock and read the document locally",
    passwordFieldLabel = "Open Password (User Password)",
    passwordFieldPlaceholder = "Type a password or tap a generator below",
    passwordCopiedToast = "Password copied securely (marked sensitive)",
    randomPasswordTitle = "Offline SecureRandom Generator",
    certModeBannerTitle = "ISO 32000 PKCS#7 Public-Key Encryption · No Document Password",
    certModeBannerBody = "Recipients unlock with their private .p12 key — supports passwordless opening in SealPDF and desktop Adobe Acrobat / Foxit.\n⚠️ Native iOS QuickLook and web browsers do not support certificate-encrypted PDFs.",
    selectRecipientsTitle = "Authorized Recipient Certificates",
    manageImportBtn = "Manage / Import",
    emptyCertsHint = "No recipient public certs (.cer) or personal IDs found. Tap \"Manage / Import\" to generate or import certificates.",
    recipientBookLabel = "Recipient Public Certs",
    myCertsLabel = "My Identities (check to allow opening on this device & self-verification)",
    selfCertSuffix = " (Me)",
    selfCertAutoUnlockPrefix = "Passwordless local unlock · ",
    privateKeyFingerprintPrefix = "Key FP ",
    publicKeyFingerprintPrefix = "Cert FP ",
    outputModeSectionTitle = "Output Format & Encryption Standard",
    certAlgoSectionTitle = "PKCS#7 Certificate Encryption Strength",
    exclusiveBannerTitle = "Argon2id + AES-256-GCM Exclusive Vault",
    exclusiveBannerBody = "Unreadable by WeChat, WPS, Acrobat, or browsers. Enforces Android SealPDF-only offline anti-screenshot viewing with no plaintext export.\n⚠️ Switch back to \"Standard PDF\" for iPhone recipients.",
    aes256RecShort = "AES-256 Rec.",
    aes128CompatShort = "AES-128 Compat.",
    advancedTitle = "Advanced Privacy & Permissions",
    outputPreviewPrefix = "Output name: ",
    obfuscateNameTitle = "Randomize Output Filename",
    obfuscateNameSub = "Prevents sensitive document titles from leaking in chat history",
    customNameLabel = "Custom Output Filename (Optional)",
    allowPrintTitle = "Allow Printing",
    allowPrintSub = "Standard PDF viewer permission flag",
    allowCopyTitle = "Allow Copying Text",
    allowCopySub = "Disabling prevents compliant readers from copying content",
    allowModifyTitle = "Allow Document Modification",
    allowModifySub = "Disabling locks page assembly and structural edits",
    exclusivePolicyFootnote = "Exclusive Vault enforces FLAG_SECURE anti-screenshot, blocks plaintext export, and restricts rendering to Android SealPDF.",
    btnSealExclusiveAndStrip = "Seal Exclusive Vault & Strip Metadata",
    btnSealExclusive = "Seal Exclusive Vault (.sealpdf)",
    btnEncryptAndStrip = "Encrypt Locally & Strip Metadata",
    btnEncryptOnly = "Start Local Encryption",

    inspectingTitle = "Inspecting PDF & metadata locally…",
    sourceEncryptedTitle = "Source PDF Is Encrypted",
    sourcePasswordLabel = "Current Open Password",
    sourcePasswordWrong = "Incorrect password, please try again",
    unlockContinueBtn = "Unlock & Continue",

    resultTopTitle = "Sealed & Verified",
    resultTopSub = "Tap back to return home, or New on the right",
    resultNewBtn = "New",
    resultHeroCert = "Certificate Encrypted · Verified",
    resultHeroExclusive = "Exclusive Vault Sealed · Verified",
    resultHeroStandard = "Encrypted · Self-Check Passed",
    badgeNoKeyReject = "Locked w/o Key ✓",
    badgeWeChatReject = "Blocked by PDF Apps ✓",
    badgeNoPwdReject = "Locked w/o Pwd ✓",
    badgePkcs7Ok = "PKCS#7 Verified ✓",
    badgeGcmOk = "GCM Tamper-Proof ✓",
    badgePwdOk = "Password Verified ✓",
    badgeMetaClean = "Metadata Wiped ✓",
    authorizedRecipientsTitle = "Authorized Certificate Recipients (No Password Needed)",
    openPasswordTitle = "Open Password",
    copyPasswordBtn = "Copy",
    copyPasswordToast = "Password copied securely (OS preview masked)",
    summaryTitle = "Document & Sanitization Summary",
    summaryMetaCleanEmpty = "No explicit metadata detected; full rewrite performed to eliminate any incremental history.",
    summaryMetaKept = "Original metadata retained as configured.",
    guidanceTitle = "Sharing & Opening Guide",
    guidanceCert = "This PDF is locked with public-key certificates — share directly without sending any password. Recipients open it passwordlessly in SealPDF or desktop Adobe Acrobat / Foxit (with their .p12).",
    guidanceExclusive = "Never send the password in the same chat thread. WeChat and third-party PDF viewers cannot open .sealpdf files — Android recipients choose \"Open with other app → SealPDF\" for anti-screenshot viewing.",
    guidanceStandard = "Never send the password in the same chat thread — share it via call or SMS. iPhone recipients can open directly or via \"Open in Files / Books\"; Android users can open offline in SealPDF.",
    shareWeChatExclusive = "Send Exclusive Vault to WeChat",
    shareWeChatCert = "Send Cert-Encrypted PDF to WeChat",
    shareWeChatStandard = "Send to WeChat",
    shareGenericExclusive = "Share Exclusive Vault",
    shareGenericStandard = "Share Encrypted PDF",
    menuSaveSaf = "Save to Device (SAF)",
    menuSystemShare = "Share via System Sheet",
    menuVerifySandbox = "Preview in Offline Sandbox",
    btnVerifySandbox = "Offline Preview",
    btnSaveToDevice = "Save Locally",
    btnBurnAfterShare = "Done · Shred Temp Copy & Go Home",
    btnBurnAndHome = "Shred Temp Copy & Go Home",
    toastNoShareTarget = "No compatible app found to receive this file",
    toastNoChooser = "Unable to open system share sheet",

    metaSheetCleanTitle = "No Explicit Metadata Found",
    metaSheetWillStripSub = "Full non-incremental rewrite will still eliminate hidden edit history",
    metaSheetKeepSub = "Metadata stripping is off; enabling it is recommended to hide author/tool traces",
    metaSheetCleanBody = "No Author, Creator, XMP, or private PieceInfo fields were detected. Enabling deep sanitization still performs a full rewrite to discard incremental revisions.",

    viewerLoadingTitle = "Loading zero-network sandbox…",
    viewerErrorTitle = "Unable to Open Document",
    viewerCertTopTitle = "Unlock Certificate PDF",
    viewerCertTopSub = "ISO 32000 PKCS#7 · Anti-Screenshot Sandbox",
    viewerCertShield = "Private Key Decryption · Offline · No Screenshots",
    viewerCertDesc = "This PDF is encrypted with X.509 public-key certificates and requires a matching local .p12 private key.",
    viewerNoP12Title = "No Local Private Key (.p12) Installed",
    viewerNoP12Body = "Go to Certificate Manager to import your matching .p12 / .pfx private key, then retry for automatic passwordless unlock.",
    viewerGoImportP12Btn = "Import .p12 Private Key",
    viewerImportNewP12Btn = "Import New .p12",
    viewerAutoMatchBtn = "Auto-Match Local Keys",
    viewerEnterP12PwdLabel = "Private Key Passphrase",
    viewerUnlockDocBtn = "Unlock Document",
    viewerPwdTopTitle = "Secure Offline Viewer",
    viewerPwdTopSub = "Zero-Network Anti-Screenshot Sandbox",
    viewerPwdShieldExclusive = "Exclusive Vault · SealPDF Only · No Screenshot/Export",
    viewerPwdShieldStandard = "Offline Sandbox · Zero Network · No Screenshots",
    viewerPwdDescExclusive = "Protected with Argon2id + AES-256-GCM. Restricted to SealPDF offline rendering with screenshots and export disabled.",
    viewerPwdDescStandard = "Encrypted document. Enter the open password to decrypt offline in memory — destroyed on exit.",
    viewerEnterOpenPwdLabel = "Enter Open Password",
    viewerWrongPwdHint = "Incorrect password — check letter case and try again",
    viewerDecryptingBtn = "Decrypting locally…",
    viewerDecryptReadBtn = "Decrypt & Read Locally",
    viewerEncryptShortBtn = "Encrypt",
    viewerBottomCert = "Unlocked passwordlessly via local private key · No screenshots · Destroyed on exit",
    viewerBottomExclusive = "Exclusive Vault protected view · No screenshots or export · Destroyed on exit",
    viewerBottomEncrypted = "Plaintext path unlinked from disk · Handle destroyed on exit",
    viewerBottomPlain = "Offline local preview · Double-tap to zoom or encrypt above",

    certMgrTitle = "Certificates & Keys",
    certMgrSubtitle = "ISO 32000 PKCS#7 · Public Lock / Private Key Unlock",
    certGuideTitle = "How Passwordless Certificate Encryption Works",
    certGuideBody = "1. Recipient generates a personal cert in \"My IDs\" and sends you their public .cer file (safe to share).\n2. Import their .cer under \"Recipients\" and select them under \"Certificate (X.509)\" when encrypting.\n3. Send the PDF with zero password needed — they open it automatically in SealPDF or desktop Acrobat / Foxit.",
    btnGenerateCert = "Generate Cert",
    btnImportP12 = "Import .p12",
    emptyIdentitiesTitle = "No Personal Private Certificates Yet",
    emptyIdentitiesBody = "Tap \"Generate Cert\" above to create a standard RSA-2048 X.509 key pair locally. Private keys stay strictly on-device (cloud backup disabled); share the .cer publicly with contacts.",
    groupLocalIdentities = "Local Private Identities (Decrypt Cert-Locked PDFs)",
    autoUnlockBadge = "Passwordless Auto-Match ✓",
    manualPwdBadge = "Passphrase Required",
    btnShareCer = "Share .cer",
    btnExportP12 = "Export .p12",
    btnImportRecipientCer = "Import Recipient Public Cert (.cer / .crt / .pem)",
    emptyRecipientsTitle = "Recipient Book Is Empty",
    emptyRecipientsBody = "Ask your contact to export and send their public .cer certificate, then import it here to encrypt PDFs for them.",
    groupRecipients = "Saved Recipient Public Certificates (Multi-Select)",
    dialogGenTitle = "Generate Personal X.509 Certificate",
    dialogGenNameLabel = "Certificate Name (Your Name / Device)",
    dialogGenNameHint = "e.g. My Android Phone",
    dialogGenPwdLabel = "Backup Passphrase (for .p12 Export)",
    dialogGenPwdHint = "At least 4 chars; used when importing to Acrobat",
    dialogAutoUnlockTitle = "Enable Passwordless Local Unlock",
    dialogAutoUnlockSub = "Wraps passphrase in AndroidKeyStore so opening cert PDFs requires zero typing",
    dialogGenConfirm = "Generate",
    dialogImportP12Title = "Import .p12 / .pfx Private Identity",
    dialogImportLabelOptional = "Custom Display Name (Optional)",
    dialogImportPwdLabel = "Enter .p12 Protection Passphrase",
    dialogImportAutoTitle = "Enable Passwordless Local Unlock",
    dialogImportAutoSub = "Wraps passphrase in hardware Keystore for automatic future decryption",
    dialogImportConfirm = "Verify & Import",
    dialogDeleteIdTitle = "Delete Personal Private Key?",
    dialogDeleteRecTitle = "Remove Recipient Certificate?",
    toastDeletedId = "Private certificate securely deleted",
    toastRemovedRec = "Recipient certificate removed",
    toastExportedP12 = "Exported .p12 backup (compatible with desktop Acrobat / Foxit)",

    settingsTitle = "Settings & Security",
    auditPassTitle = "Live Permission Audit Passed: 0 Network · 0 Storage",
    auditPassBodyPrefix = "This app has zero network capability and disables Android cloud backup (allowBackup=false). All crypto, sanitization, and certificate ops run locally.",
    groupAppearance = "Appearance & Language",
    labelThemeMode = "Theme Mode",
    themeSystem = "System",
    themeLight = "Light",
    themeDark = "Dark",
    labelThemeColor = "Accent Color",
    labelLanguage = "Language",
    langSystem = "System",
    langZh = "简体中文",
    langEn = "English",
    groupSecurityDefaults = "Encryption & Privacy Defaults",
    labelDefaultAlgo = "Default PDF Algorithm",
    algo256Rec = "AES-256 (Rec.)",
    algo128Compat = "AES-128 (Compat.)",
    toggleFlagSecureTitle = "Anti-Screenshot & Recents Mask (FLAG_SECURE)",
    toggleFlagSecureSub = "Blocks screenshots, recording, and task thumbnails (always enforced in Offline Viewer)",
    toggleStripMetaTitle = "Deep Metadata Stripping by Default",
    toggleStripMetaSub = "Removes author, creator software, XMP, thumbnails & incremental edit history",
    toggleObfuscateTitle = "Randomize Output Filename by Default",
    toggleObfuscateSub = "Renames output to DOC_YYYYMMDD_XXXX to hide sensitive titles",
    toggleAutoCleanTitle = "Auto-Purge Temp Cache on Launch",
    toggleAutoCleanSub = "Overwrites and deletes leftover private cache files on startup",
    actionPurgeCacheTitle = "Shred & Clear All Temp Cache Now",
    actionPurgeCacheSub = "Wipes outgoing / scratch / viewer private temporary files",
    toastPurgedCache = "All private temporary cache overwritten and purged",
    groupCertsAndHelp = "Certificates & Help",
    rowCertMgrTitle = "Certificates & Keys (X.509 / PKCS#7)",
    rowQuickGuideTitle = "Quick Start Guide",
    rowQuickGuideSub = "1-minute guide to passwords, certificates & exclusive vaults",
    rowAboutTitle = "About SealPDF",
    aboutTitle = "About SealPDF",
    aboutLicenseBadge = "GPL-3.0",
    aboutGroupSecurity = "Security Architecture",
    aboutBullet1 = "• Zero Network Permissions: Manifest declares no INTERNET or NETWORK permissions, blocking outbound network access at the OS level.",
    aboutBullet2 = "• Standards Compatibility: ISO 32000-2 AES-256/128 password PDFs (native iOS QuickLook without extra apps) and ISO 32000 PKCS#7 X.509 certificates (Acrobat / Foxit interoperable).",
    aboutBullet3 = "• Android Exclusive Vault: Argon2id + chunked AES-256-GCM (.sealpdf) unreadable by WeChat or third-party PDF viewers, paired with FLAG_SECURE and Unlink-While-Open handles.",
    aboutBullet4 = "• License & Credits: Licensed under GNU GPL-3.0. Built with gratitude to Google Gemini, Apache PDFBox-Android (Apache 2.0), BouncyCastle (MIT), and Jetpack Compose Material 3 Expressive.",
    aboutGroupOpenSource = "Open Source",
    aboutRepoTitle = "GitHub Source Repository",
    quickGuideTitle = "Quick Start Guide",
    guideStep1Title = "Sharing to iPhone / Universal Recipients (Password)",
    guideStep1Body = "Pick a PDF → type or generate a strong password → keep \"Standard PDF + AES-256\" → share via WeChat. Send the password via call or SMS. iPhone users open natively in WeChat or Files/Books without extra apps.",
    guideStep2Title = "Passwordless Certificate Encryption (X.509 / PKCS#7)",
    guideStep2Body = "Recipient generates a personal cert in Certificate Manager and shares their public .cer file. Import it, switch to \"Certificate (X.509)\", select them, and send — zero password needed! SealPDF unlocks automatically; on Windows, double-click .p12 to import into Current User → Personal store for passwordless Adobe Acrobat opening.",
    guideStep3Title = "Android Exclusive Vault (.sealpdf)",
    guideStep3Body = "Switch to Exclusive Vault when sending strictly to Android contacts with SealPDF installed: WeChat, WPS, and browsers cannot open it, enforcing anti-screenshot zero-network viewing with no plaintext export.",
    guideStep4Title = "Privacy Cleanup & Key Backup",
    guideStep4Body = "Author, creator software, XMP, and edit history are wiped by default. Tap \"Shred Temp Copy\" after sharing. Private .p12 keys are never cloud-backed — always export a backup if needed long-term."
)
