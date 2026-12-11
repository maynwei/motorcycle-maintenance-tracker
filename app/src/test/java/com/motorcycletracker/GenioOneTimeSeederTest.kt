package com.motorcycletracker

import com.motorcycletracker.data.preferences.GenioSeedMarker
import com.motorcycletracker.data.seed.GenioOneTimeSeeder
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GenioOneTimeSeederTest {
    @Test
    fun seedIfNeeded_insertsOnlyOnceAcrossRepeatedInitialization() = runTest {
        val marker = TestGenioSeedMarker()
        val bikes = mutableListOf("Vixion")
        val seeder = GenioOneTimeSeeder(marker)
        var seedCalls = 0

        repeat(2) {
            seeder.seedIfNeeded(
                genioAlreadyExists = { bikes.any { bike -> bike.startsWith("Genio") } },
                seedGenio = {
                    seedCalls++
                    bikes += "Genio"
                }
            )
        }

        assertEquals(1, seedCalls)
        assertEquals(1, bikes.count { it == "Genio" })
        assertTrue(marker.isGenioSeeded())
    }

    @Test
    fun seedIfNeeded_marksAnExistingGenioWithoutOverwritingIt() = runTest {
        val marker = TestGenioSeedMarker()
        val bikes = mutableListOf("Genio customized by owner")
        var seedCalls = 0

        GenioOneTimeSeeder(marker).seedIfNeeded(
            genioAlreadyExists = { bikes.any { it.startsWith("Genio") } },
            seedGenio = {
                seedCalls++
                bikes[0] = "Seeded Genio"
            }
        )

        assertEquals(0, seedCalls)
        assertEquals(listOf("Genio customized by owner"), bikes)
        assertTrue(marker.isGenioSeeded())
    }

    @Test
    fun seedIfNeeded_doesNotReseedAfterSeededGenioWasDeleted() = runTest {
        val marker = TestGenioSeedMarker()
        val bikes = mutableListOf<String>()
        val seeder = GenioOneTimeSeeder(marker)
        var seedCalls = 0
        val seed = {
            seedCalls++
            bikes += "Genio"
        }
        val exists = { bikes.any { it == "Genio" } }

        seeder.seedIfNeeded(exists, seed)
        bikes.clear()
        seeder.seedIfNeeded(exists, seed)

        assertTrue(marker.isGenioSeeded())
        assertTrue(bikes.isEmpty())
        assertEquals(1, seedCalls)
    }

    @Test
    fun seedIfNeeded_doesNothingWhenMarkerWasAlreadySet() = runTest {
        val marker = TestGenioSeedMarker(seeded = true)
        var existenceChecks = 0
        var seedCalls = 0

        GenioOneTimeSeeder(marker).seedIfNeeded(
            genioAlreadyExists = {
                existenceChecks++
                false
            },
            seedGenio = { seedCalls++ }
        )

        assertEquals(0, existenceChecks)
        assertEquals(0, seedCalls)
        assertTrue(marker.isGenioSeeded())
    }

    @Test
    fun seedAfterRestore_reseedsWhenRestoredBackupHasNoGenio() = runTest {
        val marker = TestGenioSeedMarker(seeded = true)
        val bikes = mutableListOf("Vixion")
        var seedCalls = 0

        GenioOneTimeSeeder(marker).seedAfterRestore(
            genioAlreadyExists = { bikes.any { it.startsWith("Genio") } },
            seedGenio = {
                seedCalls++
                bikes += "Genio"
            }
        )

        assertEquals(1, seedCalls)
        assertEquals(1, bikes.count { it == "Genio" })
        assertTrue(marker.isGenioSeeded())
    }

    @Test
    fun seedAfterRestore_doesNotDuplicateGenioAlreadyInBackup() = runTest {
        val marker = TestGenioSeedMarker(seeded = true)
        val bikes = mutableListOf("Vixion", "Genio customized in backup")
        var seedCalls = 0

        GenioOneTimeSeeder(marker).seedAfterRestore(
            genioAlreadyExists = { bikes.any { it.startsWith("Genio") } },
            seedGenio = {
                seedCalls++
                bikes += "Genio"
            }
        )

        assertEquals(0, seedCalls)
        assertEquals(1, bikes.count { it.startsWith("Genio") })
        assertTrue(marker.isGenioSeeded())
    }

    @Test
    fun seedAfterRestore_doesNotReseedAfterManualDeletion() = runTest {
        val marker = TestGenioSeedMarker(seeded = true)
        val bikes = mutableListOf("Vixion")
        var seedCalls = 0
        val seeder = GenioOneTimeSeeder(marker)

        seeder.seedAfterRestore(
            genioAlreadyExists = { bikes.any { it.startsWith("Genio") } },
            seedGenio = {
                seedCalls++
                bikes += "Genio"
            }
        )
        bikes.removeAll { it.startsWith("Genio") }
        seeder.seedIfNeeded(
            genioAlreadyExists = { bikes.any { it.startsWith("Genio") } },
            seedGenio = {
                seedCalls++
                bikes += "Genio"
            }
        )

        assertEquals(1, seedCalls)
        assertTrue(bikes.none { it.startsWith("Genio") })
        assertTrue(marker.isGenioSeeded())
    }

    private class TestGenioSeedMarker(
        private var seeded: Boolean = false
    ) : GenioSeedMarker {
        override fun isGenioSeeded(): Boolean = seeded

        override fun markGenioSeeded() {
            seeded = true
        }

        override fun resetGenioSeeded() {
            seeded = false
        }
    }
}
