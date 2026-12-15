package com.motorcycletracker.data.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupBundleImage(val mediaRef: String, val bytes: ByteArray)

object BackupBundleCodec {
    const val BACKUP_JSON_ENTRY = "backup.json"
    const val MAX_BUNDLE_BYTES = 128 * 1024 * 1024
    const val MAX_IMAGE_BYTES = 8 * 1024 * 1024

    fun encode(
        backupJson: String,
        images: List<BackupBundleImage>
    ): ByteArray {
        require(backupJson.toByteArray(Charsets.UTF_8).size <= MAX_BUNDLE_BYTES)
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry(BACKUP_JSON_ENTRY))
            zip.write(backupJson.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            val seen = mutableSetOf<String>()
            images.forEach { image ->
                val ref = safeMediaRef(image.mediaRef) ?: error("Unsafe media reference")
                require(seen.add(ref)) { "Duplicate media reference" }
                require(image.bytes.size <= MAX_IMAGE_BYTES) { "Image exceeds limit" }
                zip.putNextEntry(ZipEntry("images/$ref"))
                zip.write(image.bytes)
                zip.closeEntry()
            }
        }
        val bytes = output.toByteArray()
        require(bytes.size <= MAX_BUNDLE_BYTES)
        return bytes
    }

    fun decode(bundle: ByteArray): BackupBundleContents {
        require(bundle.size <= MAX_BUNDLE_BYTES) { "Bundle exceeds size limit" }
        var backupJson: String? = null
        val images = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bundle)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val name = entry.name
                require(!entry.isDirectory) { "Directory entries are not required" }
                require(!name.startsWith("/") && name.indexOf("../") < 0 && !name.contains('\\')) {
                    "Unsafe ZIP path"
                }
                val data = zip.readBytes()
                if (name == BACKUP_JSON_ENTRY) {
                    require(backupJson == null) { "Duplicate backup.json" }
                    backupJson = data.toString(Charsets.UTF_8)
                } else if (name.startsWith("images/")) {
                    val ref = name.substringAfter("images/")
                    val safeRef = safeMediaRef(ref)
                    require(safeRef != null) { "Unsafe image path" }
                    require(!images.containsKey(safeRef)) { "Duplicate image entry" }
                    require(data.size <= MAX_IMAGE_BYTES) { "Image exceeds limit" }
                    images[safeRef] = data
                } else {
                    error("Unexpected ZIP entry")
                }
            }
        }
        return BackupBundleContents(
            backupJson = requireNotNull(backupJson) { "Missing backup.json" },
            images = images
        )
    }

    fun safeMediaRef(ref: String): String? {
        val value = ref.trim()
        if (value.isBlank() || value.length > 128) return null
        if (value.contains('/') || value.contains('\\') || value.contains("..")) return null
        if (!value.matches(Regex("[A-Za-z0-9._-]+"))) return null
        return value
    }

    fun extractImages(contents: BackupBundleContents, mediaDirectory: File) {
        require(mediaDirectory.isDirectory || mediaDirectory.mkdirs())
        contents.images.forEach { (ref, bytes) ->
            val target = File(mediaDirectory, safeMediaRef(ref) ?: return@forEach)
            target.writeBytes(bytes)
        }
    }
}

data class BackupBundleContents(
    val backupJson: String,
    val images: Map<String, ByteArray>
)
