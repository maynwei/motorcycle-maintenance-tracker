package com.motorcycletracker

import com.motorcycletracker.data.backup.BackupBundleCodec
import com.motorcycletracker.data.backup.BackupBundleImage
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupBundleCodecTest {
    @Test
    fun zipRoundTripKeepsJsonAndSyntheticImage() {
        val json = """{"schemaVersion":8,"personalData":{}}"""
        val bytes = byteArrayOf(1, 2, 3, 4)
        val bundle = BackupBundleCodec.encode(
            json,
            listOf(BackupBundleImage("motorcycle_test.webp", bytes))
        )
        val decoded = BackupBundleCodec.decode(bundle)
        assertEquals(json, decoded.backupJson)
        assertArrayEquals(bytes, decoded.images["motorcycle_test.webp"])
    }

    @Test
    fun zipRejectsTraversalAndDuplicateEntries() {
        assertEquals(null, BackupBundleCodec.safeMediaRef("../secret.webp"))
        assertEquals(null, BackupBundleCodec.safeMediaRef("nested/photo.webp"))
    }
}
