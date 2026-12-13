package com.motorcycletracker.ui.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.motorcycletracker.R
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.ui.education.EducationArticleIds
import com.motorcycletracker.ui.education.EducationArticleLink
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OilCatalogScreen(
    viewModel: ProfileViewModel,
    onNavigateBack: () -> Unit,
    onOpenEducationArticle: (String) -> Unit,
    modelId: String? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val baseGroups = if (modelId == null) {
        ProfileCatalogGrouping.generalOilGroups(state.oilProducts)
    } else {
        ProfileCatalogGrouping.oilGroups(
            modelIds = listOf(modelId),
            models = state.motorcycleModels,
            compatibility = state.oilCompatibility,
            oils = state.oilProducts
        ).singleOrNull()?.groups.orEmpty()
    }
    var selectedType by remember { mutableStateOf(OilCatalogTypeFilter.ALL) }
    var selectedCategory by remember { mutableStateOf<OilCategory?>(null) }
    val groups = ProfileCatalogGrouping.filteredOilGroups(
        groups = baseGroups,
        typeFilter = selectedType,
        categoryFilter = selectedCategory
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.section_oil_catalog)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("oil_catalog_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OilCatalogFilters(
                    selectedType = selectedType,
                    selectedCategory = selectedCategory,
                    onTypeSelected = { selectedType = it },
                    onCategorySelected = { selectedCategory = it }
                )
            }
            item {
                Column {
                    EducationArticleLink(
                        labelResource = R.string.education_link_engine_oil,
                        testTag = "oil_catalog_education_engine_oil",
                        onClick = {
                            onOpenEducationArticle(EducationArticleIds.ENGINE_OIL)
                        }
                    )
                    EducationArticleLink(
                        labelResource = R.string.education_link_final_drive_oil,
                        testTag = "oil_catalog_education_final_drive_oil",
                        onClick = {
                            onOpenEducationArticle(EducationArticleIds.FINAL_DRIVE_OIL)
                        }
                    )
                }
            }
            if (groups.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.label_no_compatible_oils),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            groups.forEach { group ->
                val categoryTag = when (group.category) {
                    OilCategory.ENGINE -> "engine"
                    OilCategory.FINAL_DRIVE -> "final_drive"
                }
                val saeTag = group.sae
                    ?.replace("-", "")
                    ?.lowercase(Locale.ROOT)
                    ?.let { "_$it" }
                    .orEmpty()
                val modelTag = modelId ?: "all"
                item(key = "oil_group_${modelTag}_${group.category}_${group.sae}") {
                    Text(
                        text = oilGroupLabel(group),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.testTag(
                            "oil_catalog_group_${modelTag}_${categoryTag}$saeTag"
                        )
                    )
                }
                items(group.products, key = { "oil_${it.id}" }) { oil ->
                    OilProductCard(
                        oil = oil,
                        cardTag = "oil_product_card_${oil.id}"
                    )
                }
            }
        }
    }
}

@Composable
private fun OilCatalogFilters(
    selectedType: OilCatalogTypeFilter,
    selectedCategory: OilCategory?,
    onTypeSelected: (OilCatalogTypeFilter) -> Unit,
    onCategorySelected: (OilCategory?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.oil_catalog_filter_type), style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(androidx.compose.foundation.rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OilCatalogTypeFilter.entries.forEach { filter ->
                val label = when (filter) {
                    OilCatalogTypeFilter.ALL -> R.string.oil_catalog_type_all
                    OilCatalogTypeFilter.MINERAL -> R.string.oil_catalog_type_mineral
                    OilCatalogTypeFilter.SEMI_SYNTHETIC -> R.string.oil_catalog_type_semi
                    OilCatalogTypeFilter.FULL_SYNTHETIC -> R.string.oil_catalog_type_full
                }
                FilterChip(
                    selected = selectedType == filter,
                    onClick = { onTypeSelected(filter) },
                    label = { Text(stringResource(label)) },
                    modifier = Modifier.testTag("oil_catalog_filter_type_${filter.name.lowercase()}")
                )
            }
        }
        Text(
            stringResource(R.string.oil_catalog_filter_category),
            style = MaterialTheme.typography.labelMedium
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(androidx.compose.foundation.rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { onCategorySelected(null) },
                label = { Text(stringResource(R.string.oil_catalog_category_all)) },
                modifier = Modifier.testTag("oil_catalog_filter_category_all")
            )
            FilterChip(
                selected = selectedCategory == OilCategory.ENGINE,
                onClick = {
                    onCategorySelected(
                        if (selectedCategory == OilCategory.ENGINE) null else OilCategory.ENGINE
                    )
                },
                label = { Text(stringResource(R.string.oil_catalog_category_engine)) },
                modifier = Modifier.testTag("oil_catalog_filter_category_engine")
            )
            FilterChip(
                selected = selectedCategory == OilCategory.FINAL_DRIVE,
                onClick = {
                    onCategorySelected(
                        if (selectedCategory == OilCategory.FINAL_DRIVE) null
                        else OilCategory.FINAL_DRIVE
                    )
                },
                label = { Text(stringResource(R.string.oil_catalog_category_final_drive)) },
                modifier = Modifier.testTag("oil_catalog_filter_category_final_drive")
            )
        }
    }
}

@Composable
private fun OilProductCard(oil: OilProductEntity, cardTag: String) {
    val context = LocalContext.current
    val drawableId = remember(oil.imageResourceName) {
        context.resources.getIdentifier(oil.imageResourceName, "drawable", context.packageName)
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(cardTag)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (drawableId != 0) {
                Image(
                    painter = painterResource(drawableId),
                    contentDescription = "${oil.brand} ${oil.productName}",
                    modifier = Modifier.height(96.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${oil.brand} ${oil.productName}", style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(
                        if (oil.category == OilCategory.ENGINE) {
                            R.string.label_oil_category_engine
                        } else {
                            R.string.label_oil_category_final_drive
                        }
                    ),
                    style = MaterialTheme.typography.labelMedium
                )
                Text(stringResource(R.string.label_oil_spec, oil.sae, oil.api, oil.jaso))
                val baseOilLabel = when (ProfileCatalogGrouping.oilBaseType(oil.baseOil)) {
                    OilBaseType.MINERAL -> stringResource(R.string.oil_catalog_base_mineral)
                    OilBaseType.SEMI_SYNTHETIC ->
                        stringResource(R.string.oil_catalog_base_semi_synthetic)
                    OilBaseType.FULL_SYNTHETIC ->
                        stringResource(R.string.oil_catalog_base_full_synthetic)
                    OilBaseType.OTHER -> oil.baseOil
                }
                Text(stringResource(R.string.label_oil_base, baseOilLabel, oil.packaging))
            }
        }
    }
}

@Composable
private fun oilGroupLabel(group: ProfileOilProductGroup): String = when (group.category) {
    OilCategory.FINAL_DRIVE ->
        stringResource(R.string.label_oil_category_final_drive)
    OilCategory.ENGINE -> group.sae.orEmpty()
}
