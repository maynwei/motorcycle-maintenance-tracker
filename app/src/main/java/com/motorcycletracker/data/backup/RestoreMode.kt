package com.motorcycletracker.data.backup

import com.motorcycletracker.data.local.entity.MaintenanceComponentTemplateEntity

enum class RestoreMode {
    MY_DATA,
    COMPLETE
}

fun AppBackupSnapshot.withRestoreMode(
    mode: RestoreMode,
    templatesByModel: Map<String, List<MaintenanceComponentTemplateEntity>>
): AppBackupSnapshot {
    if (mode == RestoreMode.COMPLETE) return this

    val modelIdByMotorcycle = motorcycles.associate { it.id to it.modelId }
    val rulesWithLatestDefaults = maintenanceRules.map { rule ->
        if (rule.source == com.motorcycletracker.data.model.ScheduleSource.CUSTOM) {
            return@map rule
        }
        val modelId = modelIdByMotorcycle[rule.motorcycleId]
        val template = modelId
            ?.let(templatesByModel::get)
            .orEmpty()
            .firstOrNull {
                it.componentName.equals(rule.componentName, ignoreCase = true) &&
                    it.activityType == rule.activityType
            }
            ?: return@map rule

        rule.copy(
            intervalType = template.intervalType,
            intervalKm = template.intervalKm,
            intervalDays = template.intervalDays,
            source = template.source,
            sourceReference = template.sourceReference,
            isActive = true
        )
    }

    return copy(personalData = personalData.copy(maintenanceRules = rulesWithLatestDefaults))
}
