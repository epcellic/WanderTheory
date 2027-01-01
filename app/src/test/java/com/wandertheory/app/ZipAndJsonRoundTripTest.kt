package com.wandertheory.app

import com.wandertheory.app.data.PlanJsonSerializer
import com.wandertheory.app.data.SampleDataSeeder
import com.wandertheory.app.data.ZipArchiveManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Files

class ZipAndJsonRoundTripTest {

    @Test
    fun jsonRoundTripPreservesAllPlanFields() {
        val samples = SampleDataSeeder.buildStitchSamplePlans()
        val encoded = PlanJsonSerializer.encodeArchive(samples, archiveType = "backup")
        val decoded = PlanJsonSerializer.decodeArchiveOrList(encoded)

        assertEquals(samples.size, decoded.size)
        val kyoto = decoded.first { it.id == "sample-kyoto-autumn" }
        assertEquals("京都秋日枫叶漫步", kyoto.title)
        assertEquals("日本京都", kyoto.destination)
        assertEquals(6850.0, kyoto.budget.total, 0.01)
        assertEquals(3, kyoto.structuredBlocks.size)
        assertEquals(2, kyoto.imageFiles.size)
    }

    @Test
    fun zipExportAndUnpackExtractsJsonAndImages() {
        val tempDir = Files.createTempDirectory("wt_test_imgs").toFile()
        try {
            val samplePlan = SampleDataSeeder.buildStitchSamplePlans().first()
            val imgName = samplePlan.imageFiles.first()
            val fakeImageBytes = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
            tempDir.resolve(imgName).writeBytes(fakeImageBytes)

            val baos = ByteArrayOutputStream()
            ZipArchiveManager.exportPlansToZip(
                imagesDir = tempDir,
                plans = listOf(samplePlan),
                outputStream = baos,
                archiveType = "shared_plan"
            )

            val unpacked = ZipArchiveManager.unpackZip(ByteArrayInputStream(baos.toByteArray()))
            assertEquals(1, unpacked.plans.size)
            assertEquals(samplePlan.title, unpacked.plans.first().title)
            assertTrue(unpacked.imagesByFileName.containsKey(imgName))
            assertEquals(fakeImageBytes.size, unpacked.imagesByFileName[imgName]?.size)

            val targetDir = Files.createTempDirectory("wt_test_out").toFile()
            try {
                val remapped = ZipArchiveManager.materializeImagesAndRemapPlans(
                    imagesDir = targetDir,
                    unpacked = unpacked,
                    generateNewPlanIds = true
                )
                assertEquals(1, remapped.size)
                val newFileName = remapped.first().imageFiles.first()
                assertTrue(targetDir.resolve(newFileName).exists())
            } finally {
                targetDir.deleteRecursively()
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
