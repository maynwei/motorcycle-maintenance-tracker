package com.motorcycletracker.ui.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.motorcycletracker.R
import com.motorcycletracker.data.seed.TireCatalog
import com.motorcycletracker.data.seed.TireCatalogConfidence
import com.motorcycletracker.data.seed.TireCatalogProduct
import com.motorcycletracker.data.seed.TireCompound
import com.motorcycletracker.data.seed.TireFitmentRatingSource
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.domain.tire.TireFitmentRatingMatch
import com.motorcycletracker.domain.tire.TireFitmentRatingMatcher
import com.motorcycletracker.domain.tire.TireRatingCodeParser
import com.motorcycletracker.ui.education.EducationArticleIds
import com.motorcycletracker.ui.education.EducationArticleLink

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TireInformationScreen(
    viewModel: ProfileViewModel,
    onNavigateBack: () -> Unit,
    onOpenEducationArticle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val availableModelIds = state.motorcycles.mapNotNull { it.modelId }.toSet()
    val groups = ProfileCatalogGrouping.tireGroups(
        products = TireCatalog.products,
        availableModelIds = availableModelIds,
        models = state.motorcycleModels
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_tire_information)) },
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
                .testTag("tire_information_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    EducationArticleLink(
                        labelResource = R.string.education_link_tire_compound,
                        testTag = "tire_information_education_compound",
                        onClick = {
                            onOpenEducationArticle(EducationArticleIds.TIRE_COMPOUND)
                        }
                    )
                    EducationArticleLink(
                        labelResource = R.string.education_link_tire_dot,
                        testTag = "tire_information_education_dot",
                        onClick = {
                            onOpenEducationArticle(EducationArticleIds.TIRE_DOT)
                        }
                    )
                }
            }
            items(state.motorcycles, key = { "tire_info_bike_${it.id}" }) { bike ->
                val sizes = ProfileCatalogGrouping.tireSizesForMotorcycle(
                    motorcycle = bike,
                    tires = state.motorcycleTires.filter { it.motorcycleId == bike.id },
                    models = state.motorcycleModels
                )
                val installedTires =
                    state.motorcycleTires.filter { it.motorcycleId == bike.id }
                val frontRating = TireFitmentRatingMatcher.match(
                    bike,
                    TirePosition.FRONT,
                    installedTires
                )
                val rearRating = TireFitmentRatingMatcher.match(
                    bike,
                    TirePosition.REAR,
                    installedTires
                )
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tire_info_bike_${bike.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(bike.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(
                                R.string.label_front_tire_size,
                                sizes.front ?: stringResource(R.string.label_unknown)
                            ),
                            modifier = Modifier.testTag("tire_info_front_size_${bike.id}")
                        )
                        frontRating?.let { match ->
                            TireFitmentRatingDetails(
                                match = match,
                                modifier = Modifier.testTag("tire_info_front_rating_${bike.id}")
                            )
                        }
                        Text(
                            stringResource(
                                R.string.label_rear_tire_size,
                                sizes.rear ?: stringResource(R.string.label_unknown)
                            ),
                            modifier = Modifier.testTag("tire_info_rear_size_${bike.id}")
                        )
                        rearRating?.let { match ->
                            TireFitmentRatingDetails(
                                match = match,
                                modifier = Modifier.testTag("tire_info_rear_rating_${bike.id}")
                            )
                        }
                        val specificationReference = state.motorcycleModels
                            .firstOrNull { it.id == bike.modelId }
                            ?.specificationReference
                        if (!specificationReference.isNullOrBlank()) {
                            Text(
                                stringResource(R.string.label_source, specificationReference),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            if (groups.isNotEmpty()) {
                item {
                    Text(
                        stringResource(R.string.section_tire_catalog),
                        style = MaterialTheme.typography.titleLarge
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
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.testTag("tire_catalog_rim_${group.rimSizeInches}")
                    )
                }
                items(group.products, key = { "tire_${it.id}" }) { product ->
                    TireCatalogCard(product, group.rimSizeInches)
                }
            }
        }
    }
}

@Composable
private fun TireFitmentRatingDetails(
    match: TireFitmentRatingMatch,
    modifier: Modifier = Modifier
) {
    val source = stringResource(
        when (match.fitment.ratingSource) {
            TireFitmentRatingSource.OWNER_CONFIRMED ->
                R.string.label_tire_fitment_source_owner_confirmed
            TireFitmentRatingSource.PRODUCT_LISTING ->
                R.string.label_tire_fitment_source_product_listing
            TireFitmentRatingSource.OWNER_MANUAL ->
                R.string.label_tire_fitment_source_owner_manual
        }
    )
    Text(
        stringResource(
            R.string.label_tire_rating_details,
            match.rating.code,
            match.rating.maxLoadKg,
            match.rating.maxSpeedKmh,
            source
        ),
        modifier = modifier
    )
    match.fitment.noteResourceName?.let { note ->
        Text(
            stringResource(tireFitmentNoteStringId(note)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun tireFitmentNoteStringId(resourceName: String): Int = when (resourceName) {
    "tire_fitment_check_sidewall" -> R.string.tire_fitment_check_sidewall
    else -> R.string.label_unknown
}

@Composable
private fun TireCatalogCard(product: TireCatalogProduct, rimSizeInches: Int) {
    val context = LocalContext.current
    val drawableId = remember(product.imageResourceName) {
        context.resources.getIdentifier(product.imageResourceName, "drawable", context.packageName)
    }
    val confidenceText = stringResource(
        when (product.confidence) {
            TireCatalogConfidence.OWNER_RECORDED -> R.string.label_tire_owner_recorded
            TireCatalogConfidence.OEM_CONFIRMED -> R.string.label_tire_oem_confirmed
            TireCatalogConfidence.SUSPECTED_UNCONFIRMED -> R.string.label_tire_suspected
        }
    )
    val sourceText = stringResource(
        when (product.confidence) {
            TireCatalogConfidence.OWNER_RECORDED -> R.string.source_pirelli_listing
            TireCatalogConfidence.OEM_CONFIRMED -> R.string.source_owner_manual_genio
            TireCatalogConfidence.SUSPECTED_UNCONFIRMED -> R.string.label_tire_suspected
        }
    )
    val compoundText = stringResource(tireCompoundStringId(product.compound))
    val speedRatings = product.fitments.mapNotNull {
        TireRatingCodeParser.fromTireSize(it.sizeWithRating)
    }.distinctBy { it.code.last() }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tire_catalog_${product.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (drawableId != 0) {
                Image(
                    painter = painterResource(drawableId),
                    contentDescription = "${product.brand} ${product.model}",
                    modifier = Modifier.height(96.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${product.brand} ${product.model}", style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.label_tire_catalog_rim_size, rimSizeInches),
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    stringResource(R.string.label_tire_catalog_type, confidenceText),
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    stringResource(R.string.label_tire_compound, compoundText),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.testTag("tire_catalog_compound_${product.id}")
                )
                speedRatings.forEach { rating ->
                    Text(
                        stringResource(
                            R.string.label_tire_speed_rating,
                            rating.code.last().toString(),
                            rating.maxSpeedKmh
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.testTag("tire_catalog_speed_rating_${product.id}")
                    )
                }
                Text(
                    stringResource(tireCatalogStringId(product.descriptionResourceName)),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    stringResource(tireCatalogStringId(product.fitmentNoteResourceName)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    stringResource(R.string.label_source, sourceText),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

private fun tireCatalogStringId(resourceName: String): Int = when (resourceName) {
    "tire_catalog_pirelli_description" -> R.string.tire_catalog_pirelli_description
    "tire_catalog_pirelli_fitment" -> R.string.tire_catalog_pirelli_fitment
    "tire_catalog_federal_description" -> R.string.tire_catalog_federal_description
    "tire_catalog_federal_fitment" -> R.string.tire_catalog_federal_fitment
    else -> R.string.label_unknown
}

private fun tireCompoundStringId(compound: TireCompound): Int = when (compound) {
    TireCompound.SOFT -> R.string.tire_compound_soft
    TireCompound.MEDIUM -> R.string.tire_compound_medium
    TireCompound.HARD -> R.string.tire_compound_hard
    TireCompound.UNKNOWN -> R.string.tire_compound_unknown
}
