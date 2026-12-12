package com.motorcycletracker.ui.profile

import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.OilCategory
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

object ProfileCatalogGrouping {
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
        availableModelIds: Set<String>
    ): List<ProfileTireGroup> =
        products.asSequence()
            .filter { it.modelId in availableModelIds }
            .mapNotNull { product ->
                val frontRim = rimSizeInches(product.frontTireSize)
                val rearRim = rimSizeInches(product.rearTireSize)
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

    private fun rimSizeInches(tireSize: String?): Int? =
        tireSize
            ?.let { Regex("""-(\d+)(?=\s|$)""").find(it)?.groupValues?.get(1) }
            ?.toIntOrNull()
}
