package com.motorcycletracker.ui.profile

import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.seed.TireCatalogProduct

data class ProfileOilModelGroup(
    val model: MotorcycleModelEntity,
    val groups: List<ProfileOilProductGroup>
)

data class ProfileOilProductGroup(
    val category: OilCategory,
    val sae: String?,
    val products: List<OilProductEntity>
)

data class ProfileTireGroup(
    val rimSizeInches: Int,
    val products: List<TireCatalogProduct>
)

data class MotorcycleTireSizes(
    val front: String?,
    val rear: String?
)

object ProfileCatalogGrouping {
    fun generalOilGroups(oils: List<OilProductEntity>): List<ProfileOilProductGroup> =
        oils.groupBy { product ->
            product.category to if (product.category == OilCategory.ENGINE) {
                product.sae
            } else {
                null
            }
        }
            .map { (key, products) ->
                ProfileOilProductGroup(
                    category = key.first,
                    sae = key.second,
                    products = products
                )
            }
            .sortedWith(
                compareBy<ProfileOilProductGroup> { it.category != OilCategory.ENGINE }
                    .thenBy { it.sae.orEmpty() }
            )

    fun oilGroups(
        modelIds: List<String?>,
        models: List<MotorcycleModelEntity>,
        compatibility: List<MotorcycleModelOilCompatibilityEntity>,
        oils: List<OilProductEntity>
    ): List<ProfileOilModelGroup> {
        val modelsById = models.associateBy { it.id }
        val oilsById = oils.associateBy { it.id }

        return modelIds.filterNotNull().distinct().mapNotNull { modelId ->
            val model = modelsById[modelId] ?: return@mapNotNull null
            val compatibleProducts = compatibility.asSequence()
                .filter { it.modelId == modelId }
                .mapNotNull { row ->
                    oilsById[row.oilProductId]
                        ?.takeIf { it.category == row.category }
                }
                .toList()
            val productGroups = compatibleProducts
                .groupBy { product ->
                    product.category to if (product.category == OilCategory.ENGINE) {
                        product.sae
                    } else {
                        null
                    }
                }
                .map { (key, products) ->
                    ProfileOilProductGroup(
                        category = key.first,
                        sae = key.second,
                        products = products
                    )
                }
                .sortedWith(
                    compareBy<ProfileOilProductGroup> { it.category != OilCategory.ENGINE }
                        .thenBy { it.sae.orEmpty() }
                )

            productGroups.takeIf { it.isNotEmpty() }?.let {
                ProfileOilModelGroup(model = model, groups = it)
            }
        }
    }

    fun tireGroups(
        products: List<TireCatalogProduct>,
        availableModelIds: Set<String>,
        models: List<MotorcycleModelEntity>
    ): List<ProfileTireGroup> =
        products.asSequence()
            .filter { it.modelId in availableModelIds }
            .mapNotNull { product ->
                val model = models.firstOrNull { it.id == product.modelId }
                    ?: return@mapNotNull null
                val frontRim = rimSizeInches(model.frontTireSize)
                val rearRim = rimSizeInches(model.rearTireSize)
                val rimSize = when {
                    frontRim != null && rearRim != null && frontRim != rearRim -> null
                    else -> frontRim ?: rearRim
                } ?: return@mapNotNull null
                rimSize to product
            }
            .groupBy({ it.first }, { it.second })
            .toSortedMap()
            .map { (rimSize, matchingProducts) ->
                ProfileTireGroup(rimSize, matchingProducts)
            }

    fun tireSizesForMotorcycle(
        motorcycle: MotorcycleEntity,
        tires: List<MotorcycleTireEntity>,
        models: List<MotorcycleModelEntity>
    ): MotorcycleTireSizes {
        val model = models.firstOrNull { it.id == motorcycle.modelId }
        val front = tires.firstOrNull { it.position == TirePosition.FRONT }?.tireSize
            ?.takeIf(String::isNotBlank)
            ?: motorcycle.frontTireSize?.takeIf(String::isNotBlank)
            ?: model?.frontTireSize
        val rear = tires.firstOrNull { it.position == TirePosition.REAR }?.tireSize
            ?.takeIf(String::isNotBlank)
            ?: motorcycle.rearTireSize?.takeIf(String::isNotBlank)
            ?: model?.rearTireSize
        return MotorcycleTireSizes(front, rear)
    }

    private fun rimSizeInches(tireSize: String?): Int? =
        tireSize
            ?.let { Regex("""-(\d+)(?=\s|$)""").find(it)?.groupValues?.get(1) }
            ?.toIntOrNull()
}
