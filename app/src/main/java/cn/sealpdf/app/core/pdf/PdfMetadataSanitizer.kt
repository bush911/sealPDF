package cn.sealpdf.app.core.pdf

import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSObject
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDDocumentInformation
import com.tom_roush.pdfbox.pdmodel.common.PDMetadata
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.IdentityHashMap
import java.util.Locale

/**
 * Deep PDF privacy auditor and metadata sanitizer.
 *
 * Strips all standard & custom /Info keys, Catalog XMP /Metadata, Page-level /Metadata,
 * embedded Image/Form XObject /Metadata, Adobe/Office /PieceInfo private app dicts,
 * and embedded page /Thumb thumbnails. Combined with a full non-incremental PDF save,
 * deleted incremental revision history is also eliminated.
 */
object PdfMetadataSanitizer {

    private val PIECE_INFO = COSName.getPDFName("PieceInfo")
    private val THUMB = COSName.getPDFName("Thumb")

    private val STANDARD_INFO_LABELS = mapOf(
        "Title" to "标题 (Title)",
        "Author" to "作者 (Author)",
        "Subject" to "主题 (Subject)",
        "Keywords" to "关键词 (Keywords)",
        "Creator" to "创建程序 (Creator)",
        "Producer" to "生成引擎 (Producer)",
        "CreationDate" to "创建时间",
        "ModDate" to "修改时间",
        "Trapped" to "陷印标记"
    )

    fun inspect(document: PDDocument): List<MetadataEntry> {
        val entries = mutableListOf<MetadataEntry>()

        // 1. /Info dictionary (standard + custom keys)
        val infoDict = document.documentInformation?.cosObject
        if (infoDict != null && infoDict.size() > 0) {
            for (key in infoDict.keySet()) {
                val keyName = key.name
                val rawValue = formatInfoValue(document.documentInformation, keyName, infoDict)
                if (rawValue.isNotBlank()) {
                    val isStandard = STANDARD_INFO_LABELS.containsKey(keyName)
                    entries += MetadataEntry(
                        category = if (isStandard) MetadataCategory.DOC_INFO else MetadataCategory.CUSTOM_INFO,
                        key = STANDARD_INFO_LABELS[keyName] ?: keyName,
                        valuePreview = rawValue.take(120)
                    )
                }
            }
        }

        // 2. Catalog XMP /Metadata stream
        val catalog = document.documentCatalog
        val catalogXmp = catalog.metadata
        if (catalogXmp != null) {
            val summary = summarizeXmp(catalogXmp)
            entries += MetadataEntry(
                category = MetadataCategory.XMP_CATALOG,
                key = "XMP XML 元数据包",
                valuePreview = summary
            )
        }

        // 3. Catalog /PieceInfo
        if (catalog.cosObject.containsKey(PIECE_INFO)) {
            entries += MetadataEntry(
                category = MetadataCategory.PIECE_INFO,
                key = "文档级 PieceInfo",
                valuePreview = "含编辑软件私有工程数据"
            )
        }

        // 4. Pages: page-level /Metadata, /PieceInfo, /Thumb, and XObjects
        var pageXmpCount = 0
        var pagePieceInfoCount = 0
        var pageThumbCount = 0
        var xObjectMetaCount = 0
        val visited = IdentityHashMap<COSBase, Boolean>()

        for (page in document.pages) {
            if (page.cosObject.containsKey(COSName.METADATA)) pageXmpCount++
            if (page.cosObject.containsKey(PIECE_INFO)) pagePieceInfoCount++
            if (page.cosObject.containsKey(THUMB)) pageThumbCount++
            xObjectMetaCount += countResourceMetadata(page.cosObject, visited)
        }

        if (pageXmpCount > 0) {
            entries += MetadataEntry(
                category = MetadataCategory.XMP_PAGE,
                key = "页面级 XMP 元数据",
                valuePreview = "共发现 $pageXmpCount 处"
            )
        }
        if (pagePieceInfoCount > 0) {
            entries += MetadataEntry(
                category = MetadataCategory.PIECE_INFO,
                key = "页面级 PieceInfo",
                valuePreview = "共发现 $pagePieceInfoCount 处"
            )
        }
        if (pageThumbCount > 0) {
            entries += MetadataEntry(
                category = MetadataCategory.THUMBNAIL,
                key = "嵌入页面缩略图",
                valuePreview = "共发现 $pageThumbCount 页缩略图"
            )
        }
        if (xObjectMetaCount > 0) {
            entries += MetadataEntry(
                category = MetadataCategory.XMP_XOBJECT,
                key = "嵌入图片/表单元数据",
                valuePreview = "共发现 $xObjectMetaCount 处（可能含 EXIF/软件痕迹）"
            )
        }

        return entries
    }

    fun sanitize(document: PDDocument): SanitizationReport {
        var removedInfoFields = 0
        var removedXmpStreams = 0
        var removedPieceInfo = 0
        var removedThumbnails = 0
        var removedObjectMetadata = 0
        val removedKeys = mutableListOf<String>()

        // 1. Wipe /Info dictionary completely (standard + custom keys) and remove trailer reference
        val infoDict = document.documentInformation?.cosObject
        if (infoDict != null && infoDict.size() > 0) {
            val keys = infoDict.keySet().map { it.name }
            removedInfoFields = keys.size
            keys.forEach { keyName ->
                removedKeys += (STANDARD_INFO_LABELS[keyName] ?: keyName)
            }
            infoDict.clear()
        }
        document.documentInformation = PDDocumentInformation()
        document.document.trailer.removeItem(COSName.INFO)

        // 2. Wipe Catalog XMP /Metadata & /PieceInfo
        val catalog = document.documentCatalog
        if (catalog.metadata != null || catalog.cosObject.containsKey(COSName.METADATA)) {
            catalog.metadata = null
            catalog.cosObject.removeItem(COSName.METADATA)
            removedXmpStreams++
            removedKeys += "XMP XML 元数据包"
        }
        if (catalog.cosObject.containsKey(PIECE_INFO)) {
            catalog.cosObject.removeItem(PIECE_INFO)
            removedPieceInfo++
            removedKeys += "文档级 PieceInfo"
        }

        // 3. Wipe every page's /Metadata, /PieceInfo, /Thumb and embedded XObject metadata
        val visited = IdentityHashMap<COSBase, Boolean>()
        for (page in document.pages) {
            if (page.cosObject.containsKey(COSName.METADATA)) {
                page.metadata = null
                page.cosObject.removeItem(COSName.METADATA)
                removedXmpStreams++
            }
            if (page.cosObject.containsKey(PIECE_INFO)) {
                page.cosObject.removeItem(PIECE_INFO)
                removedPieceInfo++
            }
            if (page.cosObject.containsKey(THUMB)) {
                page.cosObject.removeItem(THUMB)
                removedThumbnails++
            }
            removedObjectMetadata += stripResourceMetadata(page.cosObject, visited)
        }

        if (removedThumbnails > 0) removedKeys += "页面缩略图 ($removedThumbnails)"
        if (removedObjectMetadata > 0) removedKeys += "内嵌对象元数据 ($removedObjectMetadata)"

        return SanitizationReport(
            removedInfoFields = removedInfoFields,
            removedXmpStreams = removedXmpStreams,
            removedPieceInfoCount = removedPieceInfo,
            removedThumbnails = removedThumbnails,
            removedObjectMetadataCount = removedObjectMetadata,
            removedKeysPreview = removedKeys.distinct()
        )
    }

    /**
     * Verifies that all targeted metadata vectors are absent after save & reload.
     */
    fun verifyClean(document: PDDocument): Boolean {
        val infoDict = document.documentInformation?.cosObject
        if (infoDict != null && infoDict.size() > 0) {
            return false
        }
        val catalog = document.documentCatalog
        if (catalog.metadata != null || catalog.cosObject.containsKey(COSName.METADATA)) {
            return false
        }
        if (catalog.cosObject.containsKey(PIECE_INFO)) {
            return false
        }
        val visited = IdentityHashMap<COSBase, Boolean>()
        for (page in document.pages) {
            if (page.cosObject.containsKey(COSName.METADATA)) return false
            if (page.cosObject.containsKey(PIECE_INFO)) return false
            if (page.cosObject.containsKey(THUMB)) return false
            if (countResourceMetadata(page.cosObject, visited) > 0) return false
        }
        return true
    }

    private fun countResourceMetadata(
        dict: COSDictionary,
        visited: IdentityHashMap<COSBase, Boolean>
    ): Int {
        var count = 0
        val resources = resolveDictionary(dict.getDictionaryObject(COSName.RESOURCES)) ?: return 0
        val xObjects = resolveDictionary(resources.getDictionaryObject(COSName.XOBJECT)) ?: return 0
        for (name in xObjects.keySet()) {
            val xObj = resolveDictionary(xObjects.getDictionaryObject(name)) ?: continue
            if (visited.put(xObj, true) != null) continue
            if (xObj.containsKey(COSName.METADATA)) count++
            if (xObj.containsKey(PIECE_INFO)) count++
            // Recursively check Form XObject nested resources
            count += countResourceMetadata(xObj, visited)
        }
        return count
    }

    private fun stripResourceMetadata(
        dict: COSDictionary,
        visited: IdentityHashMap<COSBase, Boolean>
    ): Int {
        var removed = 0
        val resources = resolveDictionary(dict.getDictionaryObject(COSName.RESOURCES)) ?: return 0
        val xObjects = resolveDictionary(resources.getDictionaryObject(COSName.XOBJECT)) ?: return 0
        for (name in xObjects.keySet()) {
            val xObj = resolveDictionary(xObjects.getDictionaryObject(name)) ?: continue
            if (visited.put(xObj, true) != null) continue
            if (xObj.containsKey(COSName.METADATA)) {
                xObj.removeItem(COSName.METADATA)
                removed++
            }
            if (xObj.containsKey(PIECE_INFO)) {
                xObj.removeItem(PIECE_INFO)
                removed++
            }
            removed += stripResourceMetadata(xObj, visited)
        }
        return removed
    }

    private fun resolveDictionary(base: COSBase?): COSDictionary? {
        return when (base) {
            is COSDictionary -> base
            is COSObject -> base.`object` as? COSDictionary
            else -> null
        }
    }

    private fun formatInfoValue(
        info: PDDocumentInformation,
        keyName: String,
        dict: COSDictionary
    ): String {
        return when (keyName) {
            "CreationDate" -> formatCalendar(info.creationDate) ?: dict.getString(keyName).orEmpty()
            "ModDate" -> formatCalendar(info.modificationDate) ?: dict.getString(keyName).orEmpty()
            else -> info.getCustomMetadataValue(keyName)
                ?: dict.getString(COSName.getPDFName(keyName))
                ?: dict.getNameAsString(COSName.getPDFName(keyName))
                ?: ""
        }
    }

    private fun formatCalendar(cal: Calendar?): String? {
        cal ?: return null
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(cal.time)
    }

    private fun summarizeXmp(metadata: PDMetadata): String {
        return runCatching {
            val bytes = metadata.toByteArray()
            val xml = String(bytes, StandardCharsets.UTF_8)
            val highlights = mutableListOf<String>()
            extractXmlTag(xml, "xmp:CreatorTool")?.let { highlights += "工具: $it" }
            extractXmlTag(xml, "pdf:Producer")?.let { highlights += "引擎: $it" }
            extractXmlTag(xml, "dc:creator")?.let { highlights += "作者: $it" }
            extractXmlTag(xml, "xmpMM:DocumentID")?.let { highlights += "含文档追踪 ID" }
            if (highlights.isNotEmpty()) {
                highlights.joinToString(" · ")
            } else {
                "约 ${bytes.size} 字节 XML 元数据"
            }
        }.getOrDefault("含嵌入 XMP 元数据流")
    }

    private fun extractXmlTag(xml: String, tag: String): String? {
        val regex = Regex("<$tag[^>]*>(.*?)</$tag>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val match = regex.find(xml) ?: return null
        val cleaned = match.groupValues[1]
            .replace(Regex("<[^>]+>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return cleaned.takeIf { it.isNotBlank() }?.take(48)
    }
}
