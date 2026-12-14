package com.motorcycletracker

import com.motorcycletracker.data.repository.NewMotorcycleInput
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.domain.template.MotorcycleTemplatePreset

internal suspend fun createTestMotorcycle(
    app: MotorcycleTrackerApp,
    modelId: String,
    name: String = "Test Motorcycle"
): Long {
    app.container.initializeM8Data()
    val model = requireNotNull(app.container.database.motorcycleModelDao().getById(modelId)) {
        "Test model is not seeded: $modelId"
    }
    return app.container.garageRepository.addMotorcycleWithPreset(
        input = NewMotorcycleInput(
            name = name,
            brand = model.manufacturer,
            model = model.modelName,
            modelId = model.id,
            initialOdometerKm = 0
        ),
        preset = MotorcycleTemplatePreset.CUSTOM_EMPTY,
        recordedAtEpochMillis = 1L
    )
}

internal suspend fun createTestVixion(
    app: MotorcycleTrackerApp,
    name: String = "Test Vixion"
): Long = createTestMotorcycle(
    app,
    MotorcycleModelIds.YAMAHA_VIXION_3C1,
    name
)
