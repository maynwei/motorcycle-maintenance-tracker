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
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.OilCategory
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OilCatalogScreen(
    viewModel: ProfileViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val groups = ProfileCatalogGrouping.oilGroups(
        modelIds = state.motorcycles.map { it.modelId },
        models = state.motorcycleModels,
        compatibility = state.oilCompatibility,
        oils = state.oilProducts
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
            if (groups.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.label_no_compatible_oils),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            groups.forEach { modelGroup ->
                item(key = "oil_model_${modelGroup.model.id}") {
                    Text(
                        text = "${modelGroup.model.manufacturer} ${modelGroup.model.modelName}",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                modelGroup.groups.forEach { group ->
                    val categoryTag = when (group.category) {
                        OilCategory.ENGINE -> "engine"
                        OilCategory.FINAL_DRIVE -> "final_drive"
                    }
                    val saeTag = group.sae
                        ?.replace("-", "")
                        ?.lowercase(Locale.ROOT)
                        ?.let { "_$it" }
                        .orEmpty()
                    item(key = "oil_group_${modelGroup.model.id}_${group.category}_${group.sae}") {
                        Text(
                            text = oilGroupLabel(
                                vehicleType = modelGroup.model.vehicleType,
                                modelEngineOilJaso = modelGroup.model.engineOilJaso,
                                group = group
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.testTag(
                                "oil_catalog_group_${modelGroup.model.id}_${categoryTag}$saeTag"
                            )
                        )
                    }
                    items(group.products, key = { "oil_${it.id}" }) { oil ->
                        OilProductCard(oil)
                    }
                }
            }
        }
    }
}

@Composable
private fun OilProductCard(oil: OilProductEntity) {
    val context = LocalContext.current
    val drawableId = remember(oil.imageResourceName) {
        context.resources.getIdentifier(oil.imageResourceName, "drawable", context.packageName)
    }
    Card(modifier = Modifier.fillMaxWidth()) {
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
                Text(stringResource(R.string.label_oil_base, oil.baseOil, oil.packaging))
            }
        }
    }
}

@Composable
private fun oilGroupLabel(
    vehicleType: String,
    modelEngineOilJaso: String?,
    group: ProfileOilProductGroup
): String = when (group.category) {
    OilCategory.FINAL_DRIVE ->
        stringResource(R.string.label_oil_category_final_drive)
    OilCategory.ENGINE -> {
        val jaso = modelEngineOilJaso
            ?.removeSuffix(" compatible")
            ?.takeIf { it.isNotBlank() }
            ?: group.products.map { it.jaso }.distinct().sorted().joinToString("/")
        stringResource(
            if (vehicleType.equals("SCOOTER", ignoreCase = true)) {
                R.string.label_oil_catalog_engine_group_matic
            } else {
                R.string.label_oil_catalog_engine_group
            },
            group.sae.orEmpty(),
            jaso
        )
    }
}
