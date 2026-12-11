package com.motorcycletracker.data.seed

import com.motorcycletracker.data.preferences.GenioSeedMarker

class GenioOneTimeSeeder(
    private val marker: GenioSeedMarker
) {
    suspend fun seedIfNeeded(
        genioAlreadyExists: suspend () -> Boolean,
        seedGenio: suspend () -> Unit
    ) {
        if (marker.isGenioSeeded()) return
        if (genioAlreadyExists()) {
            marker.markGenioSeeded()
            return
        }

        seedGenio()
        marker.markGenioSeeded()
    }

    suspend fun seedAfterRestore(
        genioAlreadyExists: suspend () -> Boolean,
        seedGenio: suspend () -> Unit
    ) {
        marker.resetGenioSeeded()
        seedIfNeeded(genioAlreadyExists, seedGenio)
    }
}
