package com.motorcycletracker.ui.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.motorcycletracker.R
import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.ui.education.EducationArticleIds
import com.motorcycletracker.ui.education.EducationArticleLink
import com.motorcycletracker.ui.common.CompareTable
import com.motorcycletracker.ui.common.CompareTableColumn
import com.motorcycletracker.ui.common.CompareTableRow
import java.util.Locale
import kotlinx.coroutines.launch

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
    var compareMode by remember { mutableStateOf(false) }
    var selectedProductIds by remember { mutableStateOf(emptyList<String>()) }
    var showComparison by remember { mutableStateOf(false) }
    var showLearnSheet by remember { mutableStateOf(false) }
    var showCustomOilDialog by remember { mutableStateOf(false) }
    var customOilName by remember { mutableStateOf("") }
    var customOilBrand by remember { mutableStateOf("") }
    var customOilSae by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val productsById = remember(baseGroups) {
        baseGroups.flatMap { it.products }.associateBy { it.id }
    }
    val selectedProducts = selectedProductIds.mapNotNull(productsById::get)

    fun toggleCompareSelection(productId: String) {
        val update = OilCatalogCompareSelection.toggle(selectedProductIds, productId)
        selectedProductIds = update.selectedProductIds
        if (update.limitReached) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    context.getString(R.string.oil_catalog_compare_limit_reached)
                )
            }
        }
    }

    if (showCustomOilDialog) {
        AlertDialog(
            onDismissRequest = { showCustomOilDialog = false },
            title = { Text(stringResource(R.string.title_add_custom_oil)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customOilName,
                        onValueChange = { customOilName = it },
                        label = { Text(stringResource(R.string.field_custom_product_name)) },
                        modifier = Modifier.testTag("input_custom_oil_name")
                    )
                    OutlinedTextField(
                        value = customOilBrand,
                        onValueChange = { customOilBrand = it },
                        label = { Text(stringResource(R.string.field_custom_product_brand)) }
                    )
                    OutlinedTextField(
                        value = customOilSae,
                        onValueChange = { customOilSae = it },
                        label = { Text(stringResource(R.string.field_custom_oil_sae)) }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.upsertCustomOil(
                            name = customOilName,
                            brand = customOilBrand,
                            sae = customOilSae,
                            api = "",
                            jaso = "",
                            description = ""
                        )
                        showCustomOilDialog = false
                    },
                    enabled = customOilName.isNotBlank(),
                    modifier = Modifier.testTag("btn_save_custom_oil")
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomOilDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
                },
                actions = {
                    TextButton(
                        onClick = {
                            customOilName = ""
                            customOilBrand = ""
                            customOilSae = ""
                            showCustomOilDialog = true
                        },
                        modifier = Modifier.testTag("btn_add_custom_oil")
                    ) {
                        Text(stringResource(R.string.action_add_custom_oil))
                    }
                    TextButton(
                        onClick = { showLearnSheet = true },
                        modifier = Modifier.testTag("btn_oil_catalog_learn")
                    ) {
                        Text(stringResource(R.string.oil_catalog_learn_action))
                    }
                    TextButton(
                        onClick = {
                            val enabled = !compareMode
                            compareMode = enabled
                            if (!enabled) selectedProductIds = emptyList()
                        },
                        modifier = Modifier.testTag("btn_oil_catalog_compare_mode")
                    ) {
                        Text(
                            stringResource(
                                if (compareMode) R.string.oil_catalog_compare_done
                                else R.string.oil_catalog_compare_mode
                            )
                        )
                    }
                    if (compareMode) {
                        TextButton(
                            onClick = { showComparison = true },
                            enabled = selectedProducts.size in 2..OilCatalogCompareSelection.MAX_SELECTION_COUNT,
                            modifier = Modifier.testTag("btn_oil_compare")
                        ) {
                            Text(
                                stringResource(
                                    R.string.oil_catalog_compare_button,
                                    selectedProducts.size
                                )
                            )
                        }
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
            if (state.customOilProducts.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.title_custom_oil_products),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.testTag("title_custom_oil_products")
                    )
                }
                items(state.customOilProducts, key = { it.id }) { product ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(product.name, style = MaterialTheme.typography.titleSmall)
                            if (product.brand.isNotBlank()) Text(product.brand)
                            if (product.sae.isNotBlank()) Text(product.sae)
                            TextButton(onClick = { viewModel.deleteCustomOil(product.id) }) {
                                Text(stringResource(R.string.action_delete))
                            }
                        }
                    }
                }
            }
            if (compareMode) {
                item {
                    Text(
                        stringResource(R.string.oil_catalog_compare_hint),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("oil_compare_hint")
                    )
                }
            }
            if (groups.isEmpty()) {
                item {
                    Text(
                        stringResource(
                            if (modelId != null &&
                                selectedType == OilCatalogTypeFilter.ALL &&
                                selectedCategory == null
                            ) {
                                R.string.label_no_compatible_oils
                            } else {
                                R.string.oil_catalog_empty_filter
                            }
                        ),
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = oilGroupLabel(group),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("oil_catalog_group_${modelTag}_${categoryTag}$saeTag")
                        )
                        IconButton(
                            onClick = {
                                onOpenEducationArticle(
                                    if (group.category == OilCategory.ENGINE) {
                                        EducationArticleIds.ENGINE_OIL
                                    } else {
                                        EducationArticleIds.FINAL_DRIVE_OIL
                                    }
                                )
                            },
                            modifier = Modifier.testTag(
                                "oil_catalog_group_info_${modelTag}_${categoryTag}$saeTag"
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = stringResource(
                                    if (group.category == OilCategory.ENGINE) {
                                        R.string.education_link_engine_oil
                                    } else {
                                        R.string.education_link_final_drive_oil
                                    }
                                )
                            )
                        }
                    }
                }
                items(group.products, key = { "oil_${it.id}" }) { oil ->
                    OilProductCard(
                        oil = oil,
                        cardTag = "oil_product_card_${oil.id}",
                        compareMode = compareMode,
                        isSelectedForComparison = oil.id in selectedProductIds,
                        onToggleCompare = { toggleCompareSelection(oil.id) }
                    )
                }
            }
        }
    }

    if (showComparison && selectedProducts.size in 2..OilCatalogCompareSelection.MAX_SELECTION_COUNT) {
        ModalBottomSheet(
            onDismissRequest = { showComparison = false },
            modifier = Modifier.testTag("oil_compare_sheet")
        ) {
            OilComparisonTable(
                products = selectedProducts,
                compatibility = state.oilCompatibility,
                models = state.motorcycleModels
            )
        }
    }

    if (showLearnSheet) {
        ModalBottomSheet(onDismissRequest = { showLearnSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(R.string.oil_catalog_learn_title),
                    style = MaterialTheme.typography.titleLarge
                )
                EducationArticleLink(
                    labelResource = R.string.education_link_engine_oil,
                    testTag = "oil_catalog_learn_engine_oil",
                    onClick = {
                        showLearnSheet = false
                        onOpenEducationArticle(EducationArticleIds.ENGINE_OIL)
                    }
                )
                EducationArticleLink(
                    labelResource = R.string.education_link_final_drive_oil,
                    testTag = "oil_catalog_learn_final_drive_oil",
                    onClick = {
                        showLearnSheet = false
                        onOpenEducationArticle(EducationArticleIds.FINAL_DRIVE_OIL)
                    }
                )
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
private fun OilProductCard(
    oil: OilProductEntity,
    cardTag: String,
    compareMode: Boolean,
    isSelectedForComparison: Boolean,
    onToggleCompare: () -> Unit
) {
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
            if (compareMode) {
                Checkbox(
                    checked = isSelectedForComparison,
                    onCheckedChange = { onToggleCompare() },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("oil_compare_checkbox_${oil.id}")
                )
            }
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
                Text(stringResource(R.string.label_oil_base, localizedOilBaseType(oil), oil.packaging))
            }
        }
    }
}

@Composable
private fun OilComparisonTable(
    products: List<OilProductEntity>,
    compatibility: List<MotorcycleModelOilCompatibilityEntity>,
    models: List<MotorcycleModelEntity>
) {
    val columns = products.map { oil ->
        CompareTableColumn(
            id = oil.id,
            title = "${oil.brand} ${oil.productName}"
        )
    }
    val rows = listOf(
        OilComparisonRow("brand_product", stringResource(R.string.oil_catalog_compare_brand_product)),
        OilComparisonRow("sae", stringResource(R.string.oil_catalog_compare_sae)),
        OilComparisonRow("type", stringResource(R.string.oil_catalog_compare_type)),
        OilComparisonRow("jaso", stringResource(R.string.oil_catalog_compare_jaso)),
        OilComparisonRow("category", stringResource(R.string.oil_catalog_compare_category)),
        OilComparisonRow("limit", stringResource(R.string.oil_catalog_compare_oil_limit)),
        OilComparisonRow("packaging", stringResource(R.string.oil_catalog_compare_packaging)),
        OilComparisonRow("wet_clutch", stringResource(R.string.oil_catalog_compare_wet_clutch)),
        OilComparisonRow("models", stringResource(R.string.oil_catalog_compare_models))
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
            .testTag("oil_compare_table"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(R.string.oil_catalog_compare_title),
            style = MaterialTheme.typography.titleLarge
        )
        CompareTable(
            columns = columns,
            rows = rows.map { row ->
                CompareTableRow(
                    id = row.key,
                    label = row.label,
                    values = products.map { oil ->
                        when (row.key) {
                            "brand_product" -> "${oil.brand} ${oil.productName}"
                            "sae" -> compareValue(oil.sae)
                            "type" -> compareValue(localizedOilBaseType(oil))
                            "jaso" -> compareValue(oil.jaso)
                            "category" -> stringResource(
                                if (oil.category == OilCategory.ENGINE) {
                                    R.string.label_oil_category_engine
                                } else {
                                    R.string.label_oil_category_final_drive
                                }
                            )
                            "limit" -> oil.oilMaxKm?.let {
                                stringResource(R.string.oil_catalog_compare_limit_value, it)
                            } ?: "-"
                            "packaging" -> compareValue(oil.packaging)
                            "wet_clutch" -> stringResource(
                                if (oil.wetClutchCompatible) R.string.oil_catalog_compare_yes
                                else R.string.oil_catalog_compare_no
                            )
                            "models" -> compatibility.asSequence()
                                .filter {
                                    it.oilProductId == oil.id && it.category == oil.category
                                }
                                .mapNotNull { row ->
                                    models.firstOrNull { it.id == row.modelId }?.modelName
                                }
                                .distinct()
                                .sorted()
                                .joinToString()
                                .ifBlank { "-" }
                            else -> "-"
                        }
                    }
                )
            },
            testTag = "oil_compare"
        )
    }
}

private data class OilComparisonRow(
    val key: String,
    val label: String
)

@Composable
private fun localizedOilBaseType(oil: OilProductEntity): String =
    when (ProfileCatalogGrouping.oilBaseType(oil.baseOil)) {
        OilBaseType.MINERAL -> stringResource(R.string.oil_catalog_base_mineral)
        OilBaseType.SEMI_SYNTHETIC -> stringResource(R.string.oil_catalog_base_semi_synthetic)
        OilBaseType.FULL_SYNTHETIC -> stringResource(R.string.oil_catalog_base_full_synthetic)
        OilBaseType.OTHER -> oil.baseOil
    }

private fun compareValue(value: String): String =
    value.takeIf { it.isNotBlank() && !it.equals("Not specified", ignoreCase = true) } ?: "-"

@Composable
private fun oilGroupLabel(group: ProfileOilProductGroup): String = when (group.category) {
    OilCategory.FINAL_DRIVE ->
        stringResource(R.string.label_oil_category_final_drive)
    OilCategory.ENGINE -> group.sae.orEmpty()
}
