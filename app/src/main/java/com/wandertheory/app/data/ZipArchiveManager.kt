package com.wandertheory.app.data

import com.wandertheory.app.model.TravelPlan
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class UnpackedZipPackage(
    val jsonText: String,
    val plans: List<TravelPlan>,
    val imagesByFileName: Map<String, ByteArray>
)

object ZipArchiveManager {

    fun exportPlansToZip(
        imagesDir: File,
        plans: List<TravelPlan>,
        outputStream: OutputStream,
        archiveType: String = "backup"
    ) {
        val jsonName = if (archiveType == "shared_plan") "plan.json" else "plans.json"
        val jsonText = PlanJsonSerializer.encodeArchive(plans, archiveType)

        ZipOutputStream(outputStream).use { zos ->
            // 1. Write structured JSON file
            zos.putNextEntry(ZipEntry(jsonName))
            zos.write(jsonText.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            // 2. Write all referenced images under images/
            val writtenNames = HashSet<String>()
            plans.forEach { plan ->
                plan.imageFiles.forEach { imgName ->
                    val safeName = imgName.substringAfterLast('/').substringAfterLast('\\')
                    if (safeName.isNotBlank() && writtenNames.add(safeName)) {
                        val file = File(imagesDir, safeName)
                        if (file.exists() && file.isFile) {
                            zos.putNextEntry(ZipEntry("images/$safeName"))
                            file.inputStream().use { input -> input.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }
            }
        }
    }

    fun unpackZip(inputStream: InputStream): UnpackedZipPackage {
        var jsonText = ""
        val images = LinkedHashMap<String, ByteArray>()

        ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                val rawName = entry.name
                if (!entry.isDirectory && !rawName.contains("..")) {
                    val lower = rawName.lowercase()
                    when {
                        lower.endsWith(".json") && (jsonText.isEmpty() || lower.endsWith("plan.json") || lower.endsWith("plans.json")) -> {
                            jsonText = readBytes(zis).toString(Charsets.UTF_8)
                        }
                        lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp") -> {
                            val leaf = rawName.substringAfterLast('/').substringAfterLast('\\')
                            if (leaf.isNotBlank()) {
                                images[leaf] = readBytes(zis)
                            }
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        if (jsonText.isBlank()) {
            throw IllegalArgumentException("No JSON data found in zip archive")
        }

        val plans = PlanJsonSerializer.decodeArchiveOrList(jsonText)
        if (plans.isEmpty()) {
            throw IllegalArgumentException("No travel plans found in zip archive")
        }

        return UnpackedZipPackage(
            jsonText = jsonText,
            plans = plans,
            imagesByFileName = images
        )
    }

    fun materializeImagesAndRemapPlans(
        imagesDir: File,
        unpacked: UnpackedZipPackage,
        generateNewPlanIds: Boolean
    ): List<TravelPlan> {
        if (!imagesDir.exists()) imagesDir.mkdirs()

        val nameMapping = HashMap<String, String>()
        unpacked.imagesByFileName.forEach { (origName, bytes) ->
            val ext = origName.substringAfterLast('.', "jpg").lowercase().take(5)
            val newName = "imp_${UUID.randomUUID().toString().take(8)}_${System.currentTimeMillis() % 100000}.$ext"
            File(imagesDir, newName).writeBytes(bytes)
            nameMapping[origName] = newName
        }

        return unpacked.plans.map { plan ->
            val remappedImages = plan.imageFiles.mapNotNull { orig ->
                val leaf = orig.substringAfterLast('/').substringAfterLast('\\')
                nameMapping[leaf] ?: leaf.takeIf { File(imagesDir, it).exists() }
            }
            val now = System.currentTimeMillis()
            plan.copy(
                id = if (generateNewPlanIds) UUID.randomUUID().toString() else plan.id,
                imageFiles = remappedImages,
                updatedAt = now
            )
        }
    }

    private fun readBytes(input: InputStream): ByteArray {
        val baos = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count <= 0) break
            baos.write(buffer, 0, count)
        }
        return baos.toByteArray()
    }
}
