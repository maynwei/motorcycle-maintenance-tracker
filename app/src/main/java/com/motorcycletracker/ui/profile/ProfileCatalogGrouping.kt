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

enum class OilBaseType {
    MINERAL,
    SEMI_SYNTHETIC,
    FULL_SYNTHETIC,
    OTHER
}

enum class OilCatalogTypeFilter {
    ALL,
    MINERAL,
    SEMI_SYNTHETIC,
    FULL_SYNTHETIC
}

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
        oilProductGroups(oils)

    fun filteredOilGroups(
        groups: List<ProfileOilProductGroup>,
        typeFilter: OilCatalogTypeFilter,
        categoryFilter: OilCategory?
    ): List<ProfileOilProductGroup> = groups.asSequence()
        .filter { categoryFilter == null || it.category == categoryFilter }
        .mapNotNull { group ->
            val products = group.products
                .filter { matchesTypeFilter(it, typeFilter) }
                .sortedWith(oilProductOrder)
            products.takeIf { it.isNotEmpty() }?.let { group.copy(products = it) }
        }
        .toList()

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
            val productGroups = oilProductGroups(compatibleProducts)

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

    fun oilBaseType(baseOil: String): OilBaseType = when {
        baseOil.contains("mineral", ignoreCase = true) -> OilBaseType.MINERAL
        baseOil.contains("semi", ignoreCase = true) -> OilBaseType.SEMI_SYNTHETIC
        baseOil.contains("full", ignoreCase = true) -> OilBaseType.FULL_SYNTHETIC
        else -> OilBaseType.OTHER
    }

    private fun oilProductGroups(oils: List<OilProductEntity>): List<ProfileOilProductGroup> =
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
                    products = products.sortedWith(oilProductOrder)
                )
            }
            .sortedWith { first, second ->
                val categoryOrder = categoryOrder(first.category)
                    .compareTo(categoryOrder(second.category))
                if (categoryOrder != 0) categoryOrder else compareSae(first.sae, second.sae)
            }

    private fun matchesTypeFilter(
        product: OilProductEntity,
        filter: OilCatalogTypeFilter
    ): Boolean = when (filter) {
        OilCatalogTypeFilter.ALL -> true
        OilCatalogTypeFilter.MINERAL -> oilBaseType(product.baseOil) == OilBaseType.MINERAL
        OilCatalogTypeFilter.SEMI_SYNTHETIC ->
            oilBaseType(product.baseOil) == OilBaseType.SEMI_SYNTHETIC
        OilCatalogTypeFilter.FULL_SYNTHETIC ->
            oilBaseType(product.baseOil) == OilBaseType.FULL_SYNTHETIC
    }

    private val oilProductOrder = compareBy<OilProductEntity> { oilBaseType(it.baseOil).ordinal }
        .thenBy { it.brand.lowercase() }
        .thenBy { it.productName.lowercase() }

    private fun categoryOrder(category: OilCategory): Int =
        if (category == OilCategory.ENGINE) 0 else 1

    private val saePattern = Regex("""^\s*(\d+)\s*W\s*-\s*(\d+)\s*$""", RegexOption.IGNORE_CASE)

    private fun compareSae(left: String?, right: String?): Int {
        if (left == null || right == null) {
            return when {
                left == right -> 0
                left == null -> 1
                else -> -1
            }
        }
        val leftNumbers = saePattern.matchEntire(left)?.groupValues?.drop(1)?.map(String::toInt)
        val rightNumbers = saePattern.matchEntire(right)?.groupValues?.drop(1)?.map(String::toInt)
        if (leftNumbers != null && rightNumbers != null) {
            return compareValuesBy(leftNumbers, rightNumbers) { it[0] }
                .takeIf { it != 0 }
                ?: leftNumbers[1].compareTo(rightNumbers[1]).takeIf { it != 0 }
                ?: left.compareTo(right, ignoreCase = true)
        }
        if (leftNumbers != null) return -1
        if (rightNumbers != null) return 1
        return left.compareTo(right, ignoreCase = true)
    }
}
