package com.example.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

const val LOCAL_MATERIAL_PREFIX = "local://materials/"
const val MAX_LOCAL_MATERIAL_BYTES = 50L * 1024L * 1024L // 50 MB safety cap

val MATERIAL_PICKER_MIME_TYPES = arrayOf(
    "application/vnd.ms-powerpoint",
    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
    "application/pdf",
    "application/msword",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "image/*",
    "application/octet-stream",
)

data class PickedDeviceFile(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val sizeLabel: String,
    val detectedType: MaterialType,
    val extension: String,
    val mimeType: String,
)

object DeviceFileHelper {

    fun inspectUri(context: Context, uri: Uri): PickedDeviceFile? {
        val resolver = context.contentResolver
        var displayName = "presentation.pptx"
        var sizeBytes = 0L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                    displayName = cursor.getString(nameIdx).orEmpty().ifBlank { displayName }
                }
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    sizeBytes = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                }
            }
        }

        val mime = resolver.getType(uri).orEmpty().lowercase(Locale.US)
        val extFromName = displayName.substringAfterLast('.', "").lowercase(Locale.US)
        val detectedType = detectMaterialType(extFromName, mime)
        val safeExt = when {
            extFromName.matches(Regex("^[a-z0-9]{2,5}$")) -> extFromName
            detectedType == MaterialType.PPT -> "ppt"
            detectedType == MaterialType.PPTX -> "pptx"
            detectedType == MaterialType.PDF -> "pdf"
            detectedType == MaterialType.DOC -> "doc"
            detectedType == MaterialType.DOCX -> "docx"
            detectedType == MaterialType.IMAGE -> "jpg"
            else -> "pptx"
        }

        val effectiveMime = if (mime.isNotBlank() && mime != "application/octet-stream") {
            mime
        } else {
            mimeTypeFor(safeExt, detectedType)
        }

        return PickedDeviceFile(
            uri = uri,
            displayName = displayName,
            sizeBytes = sizeBytes,
            sizeLabel = formatSize(sizeBytes),
            detectedType = detectedType,
            extension = safeExt,
            mimeType = effectiveMime,
        )
    }

    suspend fun copyIntoAppStorage(context: Context, picked: PickedDeviceFile): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            try {
                if (picked.sizeBytes > MAX_LOCAL_MATERIAL_BYTES) {
                    return@withContext Result.failure(
                        IllegalArgumentException("File is larger than 50 MB. Please choose a smaller presentation or use a cloud link.")
                    )
                }
                val dir = File(context.filesDir, "materials").apply { if (!exists()) mkdirs() }
                val safeFileName = "${UUID.randomUUID()}.${picked.extension}"
                val targetFile = File(dir, safeFileName)

                var totalBytes = 0L
                val input = context.contentResolver.openInputStream(picked.uri)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to read the selected file from device."))
                input.use { src ->
                    targetFile.outputStream().use { dst ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = src.read(buffer)
                            if (read <= 0) break
                            totalBytes += read
                            if (totalBytes > MAX_LOCAL_MATERIAL_BYTES) {
                                dst.close()
                                targetFile.delete()
                                return@withContext Result.failure(
                                    IllegalArgumentException("File exceeds the 50 MB limit. Please compress it or share an HTTPS link.")
                                )
                            }
                            dst.write(buffer, 0, read)
                        }
                    }
                }
                if (totalBytes == 0L) {
                    targetFile.delete()
                    return@withContext Result.failure(IllegalStateException("The selected file appears to be empty."))
                }
                Result.success("$LOCAL_MATERIAL_PREFIX$safeFileName" to formatSize(totalBytes))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun resolveLocalFile(context: Context, fileUrl: String): File? {
        if (!fileUrl.startsWith(LOCAL_MATERIAL_PREFIX)) return null
        val fileName = fileUrl.removePrefix(LOCAL_MATERIAL_PREFIX)
        if (fileName.contains("/") || fileName.contains("..") || fileName.isBlank()) return null
        val file = File(File(context.filesDir, "materials"), fileName)
        return file.takeIf { it.exists() && it.isFile }
    }

    fun openMaterial(context: Context, mat: LearningMaterial): String? {
        return when {
            mat.fileUrl.startsWith(LOCAL_MATERIAL_PREFIX) -> {
                val file = resolveLocalFile(context, mat.fileUrl)
                    ?: return "This file is saved on the device that uploaded it. Ask your Admin for a cloud HTTPS link to view it here."
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
                val mime = mimeTypeFor(file.extension.lowercase(Locale.US), mat.materialType)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(contentUri, mime)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                try {
                    context.startActivity(Intent.createChooser(intent, "Open ${mat.title}"))
                    null
                } catch (_: ActivityNotFoundException) {
                    "No app found to open ${mat.materialType.label} files. Install Google Slides, PowerPoint, or a PDF viewer."
                }
            }
            mat.fileUrl.startsWith("https://") || mat.fileUrl.startsWith("http://") -> {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mat.fileUrl)))
                    null
                } catch (_: ActivityNotFoundException) {
                    "No browser or viewer app found to open this link."
                }
            }
            else -> "No file or link is attached to this material yet."
        }
    }

    fun shareMaterial(context: Context, mat: LearningMaterial): String? {
        return when {
            mat.fileUrl.startsWith(LOCAL_MATERIAL_PREFIX) -> {
                val file = resolveLocalFile(context, mat.fileUrl)
                    ?: return "File is stored on the uploader's device and cannot be shared from here."
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
                val mime = mimeTypeFor(file.extension.lowercase(Locale.US), mat.materialType)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = mime
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    putExtra(Intent.EXTRA_SUBJECT, mat.title)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Share ${mat.title}"))
                null
            }
            mat.fileUrl.startsWith("https://") || mat.fileUrl.startsWith("http://") -> {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, mat.title)
                    putExtra(Intent.EXTRA_TEXT, "${mat.title} (${mat.materialType.label})\n${mat.fileUrl}")
                }
                context.startActivity(Intent.createChooser(intent, "Share ${mat.title}"))
                null
            }
            else -> "No file or link available to share."
        }
    }

    fun deleteLocalFileQuietly(context: Context, fileUrl: String) {
        resolveLocalFile(context, fileUrl)?.delete()
    }

    private fun detectMaterialType(ext: String, mime: String): MaterialType = when {
        ext == "pptx" || mime.contains("presentationml") -> MaterialType.PPTX
        ext == "ppt" || mime.contains("ms-powerpoint") -> MaterialType.PPT
        ext == "pdf" || mime == "application/pdf" -> MaterialType.PDF
        ext == "docx" || mime.contains("wordprocessingml") -> MaterialType.DOCX
        ext == "doc" || mime == "application/msword" -> MaterialType.DOC
        ext in listOf("png", "jpg", "jpeg", "webp") || mime.startsWith("image/") -> MaterialType.IMAGE
        else -> MaterialType.PPTX
    }

    private fun mimeTypeFor(ext: String, type: MaterialType): String = when {
        ext == "pptx" || type == MaterialType.PPTX ->
            "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        ext == "ppt" || type == MaterialType.PPT ->
            "application/vnd.ms-powerpoint"
        ext == "pdf" || type == MaterialType.PDF -> "application/pdf"
        ext == "docx" || type == MaterialType.DOCX ->
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        ext == "doc" || type == MaterialType.DOC -> "application/msword"
        ext in listOf("png", "jpg", "jpeg", "webp") || type == MaterialType.IMAGE -> "image/*"
        else -> "*/*"
    }

    private fun formatSize(bytes: Long): String = when {
        bytes <= 0L -> "Device File"
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
