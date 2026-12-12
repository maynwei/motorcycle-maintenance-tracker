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
    val selectedModel = modelId?.let { id ->
        state.motorcycleModels.firstOrNull { it.id == id }
    }
    val groups = if (modelId == null) {
        ProfileCatalogGrouping.generalOilGroups(state.oilProducts)
    } else {
        ProfileCatalogGrouping.oilGroups(
            modelIds = listOf(modelId),
            models = state.motorcycleModels,
            compatibility = state.oilCompatibility,
            oils = state.oilProducts
        ).singleOrNull()?.groups.orEmpty()
    }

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
                        text = oilGroupLabel(
                            vehicleType = selectedModel?.vehicleType.orEmpty(),
                            modelEngineOilJaso = selectedModel?.engineOilJaso,
                            group = group
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.testTag(
                            "oil_catalog_group_${modelTag}_${categoryTag}$saeTag"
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
            ?: group.products.map { it.jaso.substringBefore(" (") }
                .distinct()
                .sorted()
                .joinToString("/")
        stringResource(
            if (
                vehicleType.equals("SCOOTER", ignoreCase = true) ||
                jaso.split("/").any { it == "MB" }
            ) {
                R.string.label_oil_catalog_engine_group_matic
            } else {
                R.string.label_oil_catalog_engine_group
            },
            group.sae.orEmpty(),
            jaso
        )
    }
}
