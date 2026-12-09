package cn.sealpdf.app.ui.encrypt

import cn.sealpdf.app.core.crypto.DocumentPermissions
import cn.sealpdf.app.core.crypto.EncryptionAlgorithm
import cn.sealpdf.app.core.crypto.OutputFormatMode
import cn.sealpdf.app.core.crypto.ProtectionCredentialMode
import cn.sealpdf.app.core.pdf.EncryptOutcome
import cn.sealpdf.app.core.pdf.PdfInspectionReport
import java.io.File

sealed interface EncryptUiState {

    data object Home : EncryptUiState

    data class InspectingSource(
        val displayName: String
    ) : EncryptUiState

    data class NeedsSourcePassword(
        val stagedFile: File,
        val displayName: String,
        val fileSizeBytes: Long,
        val wrongPassword: Boolean = false
    ) : EncryptUiState

    data class Configure(
        val stagedFile: File,
        val sourcePassword: String?,
        val report: PdfInspectionReport,
        val credentialMode: ProtectionCredentialMode = ProtectionCredentialMode.PASSWORD,
        val password: String = "",
        val passwordVisible: Boolean = true,
        val selectedRecipientIds: Set<String> = emptySet(),
        val selectedSelfIdentityIds: Set<String> = emptySet(),
        val outputMode: OutputFormatMode = OutputFormatMode.STANDARD_PDF,
        val algorithm: EncryptionAlgorithm = EncryptionAlgorithm.AES_256,
        val stripMetadata: Boolean = true,
        val obfuscateFilename: Boolean = false,
        val customOutputName: String = "",
        val permissions: DocumentPermissions = DocumentPermissions(),
        val advancedExpanded: Boolean = false,
        val errorMessage: String? = null
    ) : EncryptUiState

    data class Encrypting(
        val displayName: String,
        val progress: Float,
        val stageMessage: String
    ) : EncryptUiState

    data class Result(
        val outcome: EncryptOutcome,
        val passwordUsed: String?,
        val passwordVisible: Boolean = false,
        val hasSharedOnce: Boolean = false,
        val savedToDeviceMessage: String? = null
    ) : EncryptUiState
}
