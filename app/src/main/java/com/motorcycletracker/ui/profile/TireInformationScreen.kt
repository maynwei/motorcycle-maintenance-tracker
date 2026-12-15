package com.motorcycletracker.ui.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material3.Card
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.motorcycletracker.R
import com.motorcycletracker.data.seed.TireCatalogConfidence
import com.motorcycletracker.data.seed.TireCatalogProduct
import com.motorcycletracker.data.seed.TireCompound
import com.motorcycletracker.domain.tire.TireRatingCodeParser
import com.motorcycletracker.ui.common.CompareTable
import com.motorcycletracker.ui.common.CompareTableColumn
import com.motorcycletracker.ui.common.CompareTableRow
import com.motorcycletracker.ui.education.EducationArticleIds
import com.motorcycletracker.ui.education.EducationArticleLink
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TireInformationScreen(
    viewModel: ProfileViewModel,
    onNavigateBack: () -> Unit,
    onOpenEducationArticle: (String) -> Unit,
    onOpenMotorcycleProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val groups = ProfileCatalogGrouping.tireGroups(
        products = state.tireCatalogProducts
    )
    val productsById = remember(groups) {
        groups.flatMap { it.products }.associateBy { it.id }
    }
    val rimSizeByProductId = remember(groups) {
        groups.flatMap { group -> group.products.map { it.id to group.rimSizeInches } }.toMap()
    }
    var compareMode by remember { mutableStateOf(false) }
    var selectedProductIds by remember { mutableStateOf(emptyList<String>()) }
    var showComparison by remember { mutableStateOf(false) }
    var showLearnSheet by remember { mutableStateOf(false) }
    var showCustomTireDialog by remember { mutableStateOf(false) }
    var customTireName by remember { mutableStateOf("") }
    var customTireBrand by remember { mutableStateOf("") }
    var customTireSize by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val selectedProducts = selectedProductIds.mapNotNull(productsById::get)

    fun toggleCompareSelection(productId: String) {
        val update = TireCatalogCompareSelection.toggle(selectedProductIds, productId)
        selectedProductIds = update.selectedProductIds
        if (update.limitReached) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    context.getString(R.string.tire_catalog_compare_limit_reached)
                )
            }
        }
    }

    if (showCustomTireDialog) {
        AlertDialog(
            onDismissRequest = { showCustomTireDialog = false },
            title = { Text(stringResource(R.string.title_add_custom_tire)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customTireName,
                        onValueChange = { customTireName = it },
                        label = { Text(stringResource(R.string.field_custom_product_name)) },
                        modifier = Modifier.testTag("input_custom_tire_name")
                    )
                    OutlinedTextField(
                        value = customTireBrand,
                        onValueChange = { customTireBrand = it },
                        label = { Text(stringResource(R.string.field_custom_product_brand)) }
                    )
                    OutlinedTextField(
                        value = customTireSize,
                        onValueChange = { customTireSize = it },
                        label = { Text(stringResource(R.string.field_custom_tire_size)) }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.upsertCustomTire(
                            name = customTireName,
                            brand = customTireBrand,
                            size = customTireSize,
                            description = ""
                        )
                        showCustomTireDialog = false
                    },
                    enabled = customTireName.isNotBlank(),
                    modifier = Modifier.testTag("btn_save_custom_tire")
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTireDialog = false }) {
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
                title = { Text(stringResource(R.string.title_tire_information)) },
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            customTireName = ""
                            customTireBrand = ""
                            customTireSize = ""
                            showCustomTireDialog = true
                        },
                        modifier = Modifier.testTag("btn_add_custom_tire")
                    ) {
                        Text(stringResource(R.string.action_add_custom_tire))
                    }
                    TextButton(
                        onClick = { showLearnSheet = true },
                        modifier = Modifier.testTag("btn_tire_catalog_learn")
                    ) {
                        Text(stringResource(R.string.tire_catalog_learn_action))
                    }
                    TextButton(
                        onClick = {
                            compareMode = !compareMode
                            if (!compareMode) selectedProductIds = emptyList()
                        },
                        modifier = Modifier.testTag("btn_tire_catalog_compare_mode")
                    ) {
                        Text(
                            stringResource(
                                if (compareMode) R.string.tire_catalog_compare_done
                                else R.string.tire_catalog_compare_mode
                            )
                        )
                    }
                    if (compareMode) {
                        TextButton(
                            onClick = { showComparison = true },
                            enabled = selectedProducts.size in 2..TireCatalogCompareSelection.MAX_SELECTION_COUNT,
                            modifier = Modifier.testTag("btn_tire_compare")
                        ) {
                            Text(
                                stringResource(
                                    R.string.tire_catalog_compare_button,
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
                .testTag("tire_information_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.customTireProducts.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.title_custom_tire_products),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.testTag("title_custom_tire_products")
                    )
                }
                items(state.customTireProducts, key = { it.id }) { product ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(product.name, style = MaterialTheme.typography.titleSmall)
                            if (product.brand.isNotBlank()) Text(product.brand)
                            if (product.size.isNotBlank()) Text(product.size)
                            TextButton(onClick = { viewModel.deleteCustomTire(product.id) }) {
                                Text(stringResource(R.string.action_delete))
                            }
                        }
                    }
                }
            }
            if (compareMode) {
                item {
                    Text(
                        stringResource(R.string.tire_catalog_compare_hint),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("tire_compare_hint")
                    )
                }
            }
            if (groups.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.tire_catalog_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            groups.forEach { group ->
                item(key = "tire_rim_${group.rimSizeInches}") {
                    Text(
                        text = stringResource(
                            R.string.label_tire_catalog_rim_size,
                            group.rimSizeInches
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.testTag("tire_catalog_rim_${group.rimSizeInches}")
                    )
                }
                items(group.products, key = { "tire_${it.id}" }) { product ->
                    TireCatalogCard(
                        product = product,
                        rimSizeInches = group.rimSizeInches,
                        compareMode = compareMode,
                        isSelectedForComparison = product.id in selectedProductIds,
                        onToggleCompare = { toggleCompareSelection(product.id) }
                    )
                }
            }
        }
    }

    if (showComparison && selectedProducts.size in 2..TireCatalogCompareSelection.MAX_SELECTION_COUNT) {
        ModalBottomSheet(
            onDismissRequest = { showComparison = false },
            modifier = Modifier.testTag("tire_compare_sheet")
        ) {
            TireComparisonTable(
                products = selectedProducts,
                rimSizeByProductId = rimSizeByProductId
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
                    stringResource(R.string.tire_catalog_learn_title),
                    style = MaterialTheme.typography.titleLarge
                )
                EducationArticleLink(
                    labelResource = R.string.education_link_tire_compound,
                    testTag = "tire_catalog_learn_compound",
                    onClick = {
                        showLearnSheet = false
                        onOpenEducationArticle(EducationArticleIds.TIRE_COMPOUND)
                    }
                )
                EducationArticleLink(
                    labelResource = R.string.education_link_tire_dot,
                    testTag = "tire_catalog_learn_dot",
                    onClick = {
                        showLearnSheet = false
                        onOpenEducationArticle(EducationArticleIds.TIRE_DOT)
                    }
                )
                EducationArticleLink(
                    labelResource = R.string.education_link_tire_ratings,
                    testTag = "tire_catalog_learn_ratings",
                    onClick = {
                        showLearnSheet = false
                        onOpenEducationArticle(EducationArticleIds.TIRE_RATINGS)
                    }
                )
                TextButton(
                    onClick = {
                        showLearnSheet = false
                        onOpenMotorcycleProfile()
                    },
                    modifier = Modifier.testTag("tire_catalog_learn_my_specs")
                ) {
                    Text(stringResource(R.string.tire_catalog_my_specs))
                }
            }
        }
    }
}

@Composable
private fun TireCatalogCard(
    product: TireCatalogProduct,
    rimSizeInches: Int,
    compareMode: Boolean,
    isSelectedForComparison: Boolean,
    onToggleCompare: () -> Unit
) {
    val context = LocalContext.current
    val drawableId = remember(product.imageResourceName) {
        context.resources.getIdentifier(product.imageResourceName, "drawable", context.packageName)
    }
    val origin = stringResource(
        when (product.confidence) {
            TireCatalogConfidence.OWNER_RECORDED -> R.string.label_tire_catalog_unverified
            TireCatalogConfidence.OEM_CONFIRMED -> R.string.label_tire_oem_confirmed
            TireCatalogConfidence.SUSPECTED_UNCONFIRMED -> R.string.label_tire_suspected
        }
    )
    val compound = stringResource(tireCompoundStringId(product.compound))
    val description = tireCatalogString(product.descriptionResourceName)
    val fitmentNote = tireCatalogString(product.fitmentNoteResourceName)
    val ratings = product.fitments.mapNotNull { fitment ->
        TireRatingCodeParser.fromTireSize(fitment.sizeWithRating)
    }.distinctBy { it.code }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tire_catalog_${product.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (compareMode) {
                Checkbox(
                    checked = isSelectedForComparison,
                    onCheckedChange = { onToggleCompare() },
                    modifier = Modifier.testTag("tire_compare_checkbox_${product.id}")
                )
            }
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .testTag("tire_catalog_image_${product.id}"),
                contentAlignment = Alignment.Center
            ) {
                if (drawableId != 0) {
                    Image(
                        painter = painterResource(drawableId),
                        contentDescription = "${product.brand} ${product.model}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Circle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "${product.brand} ${product.model}".ifBlank { "-" },
                    style = MaterialTheme.typography.titleSmall
                )
                Text(stringResource(R.string.label_tire_catalog_rim_size, rimSizeInches))
                Text(
                    stringResource(R.string.label_tire_catalog_type, origin),
                    modifier = Modifier.testTag("tire_catalog_origin_${product.id}")
                )
                Text(
                    stringResource(R.string.label_tire_compound, compound),
                    modifier = Modifier.testTag("tire_catalog_compound_${product.id}")
                )
                if (ratings.isEmpty()) {
                    Text(
                        stringResource(R.string.label_tire_speed_rating_unknown),
                        modifier = Modifier.testTag("tire_catalog_speed_rating_${product.id}")
                    )
                } else {
                    ratings.forEachIndexed { index, rating ->
                        Text(
                            stringResource(
                                R.string.label_tire_speed_rating,
                                rating.code,
                                rating.maxSpeedKmh
                            ),
                            modifier = Modifier.testTag(
                                "tire_catalog_speed_rating_${product.id}_$index"
                            )
                        )
                    }
                }
                Text(
                    stringResource(R.string.label_tire_catalog_description, description),
                    style = MaterialTheme.typography.bodySmall
                )
                if (fitmentNote != "-") {
                    Text(
                        stringResource(R.string.label_tire_catalog_fitment_note, fitmentNote),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text(
                    stringResource(
                        R.string.label_tire_catalog_source,
                        product.sourceReference.takeIf(String::isNotBlank) ?: "-"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("tire_catalog_source_${product.id}")
                )
            }
        }
    }
}

@Composable
private fun TireComparisonTable(
    products: List<TireCatalogProduct>,
    rimSizeByProductId: Map<String, Int>
) {
    val columns = products.map { product ->
        CompareTableColumn(product.id, "${product.brand} ${product.model}".ifBlank { "-" })
    }
    val rows = listOf(
        TireCompareRow("brand_model", stringResource(R.string.tire_catalog_compare_brand_model)),
        TireCompareRow("rim", stringResource(R.string.tire_catalog_compare_rim)),
        TireCompareRow("compound", stringResource(R.string.tire_catalog_compare_compound)),
        TireCompareRow("limit", stringResource(R.string.tire_catalog_compare_compound_limit)),
        TireCompareRow("speed", stringResource(R.string.tire_catalog_compare_speed)),
        TireCompareRow("origin", stringResource(R.string.tire_catalog_compare_origin)),
        TireCompareRow("source", stringResource(R.string.tire_catalog_compare_source))
    )
    CompareTable(
        columns = columns,
        rows = rows.map { row ->
            CompareTableRow(
                id = row.id,
                label = row.label,
                values = products.map { product ->
                    when (row.id) {
                        "brand_model" -> "${product.brand} ${product.model}".ifBlank { "-" }
                        "rim" -> rimSizeByProductId[product.id]?.let {
                            stringResource(R.string.label_tire_catalog_rim_size, it)
                        } ?: "-"
                        "compound" -> stringResource(tireCompoundStringId(product.compound))
                        "limit" -> product.compound.defaultIntervalKm?.let {
                            stringResource(R.string.tire_catalog_compound_limit_value, it)
                        } ?: "-"
                        "speed" -> tireSpeedRatingSummary(product)
                        "origin" -> stringResource(
                            when (product.confidence) {
                                TireCatalogConfidence.OWNER_RECORDED -> R.string.label_tire_catalog_unverified
                                TireCatalogConfidence.OEM_CONFIRMED -> R.string.label_tire_oem_confirmed
                                TireCatalogConfidence.SUSPECTED_UNCONFIRMED -> R.string.label_tire_suspected
                            }
                        )
                        "source" -> product.sourceReference
                            .takeIf(String::isNotBlank) ?: "-"
                        else -> "-"
                    }
                }
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        testTag = "tire_compare_table"
    )
}

@Composable
private fun tireSpeedRatingSummary(product: TireCatalogProduct): String =
    product.fitments.mapNotNull { fitment ->
        TireRatingCodeParser.fromTireSize(fitment.sizeWithRating)?.let { rating ->
            stringResource(
                R.string.tire_catalog_compare_speed_value,
                rating.code,
                rating.maxSpeedKmh
            )
        }
    }.distinct().joinToString().ifBlank { "-" }

private data class TireCompareRow(
    val id: String,
    val label: String
)

@Composable
private fun tireCatalogString(resourceName: String): String =
    when (resourceName) {
        "tire_catalog_pirelli_description" -> stringResource(R.string.tire_catalog_pirelli_description)
        "tire_catalog_pirelli_fitment" -> stringResource(R.string.tire_catalog_pirelli_fitment)
        "tire_catalog_federal_description" -> stringResource(R.string.tire_catalog_federal_description)
        "tire_catalog_federal_fitment" -> stringResource(R.string.tire_catalog_federal_fitment)
        else -> "-"
    }

private fun tireCompoundStringId(compound: TireCompound): Int = when (compound) {
    TireCompound.SOFT -> R.string.tire_compound_soft
    TireCompound.MEDIUM -> R.string.tire_compound_medium
    TireCompound.HARD -> R.string.tire_compound_hard
    TireCompound.UNKNOWN -> R.string.tire_compound_unknown
}
