package com.motorcycletracker.ui.garage

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.motorcycletracker.R
import com.motorcycletracker.ui.AppLanguage
import com.motorcycletracker.ui.AppLanguageManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageDashboardScreen(
    viewModel: GarageDashboardViewModel,
    onAddMotorcycle: () -> Unit,
    onSelectMotorcycle: (Long) -> Unit,
    onOpenReminders: () -> Unit = {},
    onOpenBackupExport: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var activeLanguage by remember { mutableStateOf(AppLanguageManager.currentLanguage()) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.mvp_subtitle),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenBackupExport,
                        modifier = Modifier.testTag("btn_open_backup_export")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = stringResource(R.string.title_backup_export)
                        )
                    }
                    IconButton(
                        onClick = onOpenReminders,
                        modifier = Modifier.testTag("btn_open_reminders")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = stringResource(R.string.title_reminder_settings)
                        )
                    }
                    val toggleCd = stringResource(R.string.language_toggle_cd)
                    Row(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .semantics { contentDescription = toggleCd },
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = activeLanguage == AppLanguage.ENGLISH,
                            onClick = {
                                activeLanguage = AppLanguage.ENGLISH
                                AppLanguageManager.setLanguage(AppLanguage.ENGLISH)
                            },
                            label = { Text(stringResource(R.string.language_english_short)) }
                        )
                        FilterChip(
                            selected = activeLanguage == AppLanguage.INDONESIAN,
                            onClick = {
                                activeLanguage = AppLanguage.INDONESIAN
                                AppLanguageManager.setLanguage(AppLanguage.INDONESIAN)
                            },
                            label = { Text(stringResource(R.string.language_indonesian_short)) }
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddMotorcycle,
                modifier = Modifier.testTag("fab_add_motorcycle"),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.action_add_motorcycle)) }
            )
        }
    ) { innerPadding ->
        if (!uiState.isLoading && uiState.items.isEmpty()) {
            EmptyGarageContent(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = uiState.items,
                    key = { it.motorcycle.id }
                ) { item ->
                    MotorcycleDashboardCard(
                        item = item,
                        onClick = { onSelectMotorcycle(item.motorcycle.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyGarageContent(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.empty_garage_title),
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.empty_garage_description),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Text(
                text = stringResource(R.string.mvp_scope_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MotorcycleDashboardCard(
    item: MotorcycleDashboardItem,
    onClick: () -> Unit
) {
    val bike = item.motorcycle
    val subtitleParts = buildList {
        add(bike.brand)
        add(bike.model)
        bike.year?.let { add(it.toString()) }
        bike.variant?.let { add(it) }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bike_card_${bike.id}")
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bike.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = subtitleParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = stringResource(R.string.label_odometer_km, bike.currentOdometerKm),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!bike.isVariantConfirmed) {
                    StatusBadge(
                        text = stringResource(R.string.badge_variant_unconfirmed),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                if (bike.hasUnknownServiceHistory) {
                    StatusBadge(
                        text = stringResource(R.string.badge_unknown_history),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (item.totalRules == 0) {
                    StatusBadge(
                        text = stringResource(R.string.label_no_rules),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    if (item.overdueCount > 0) {
                        StatusBadge(
                            text = stringResource(R.string.summary_overdue, item.overdueCount),
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    if (item.dueSoonCount > 0) {
                        StatusBadge(
                            text = stringResource(R.string.summary_due_soon, item.dueSoonCount),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    if (item.unknownBaselineCount > 0) {
                        StatusBadge(
                            text = stringResource(R.string.summary_unknown_baseline, item.unknownBaselineCount),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (item.okCount > 0) {
                        StatusBadge(
                            text = stringResource(R.string.summary_ok, item.okCount),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                if (item.totalExpensesIdr > 0L) {
                    StatusBadge(
                        text = formatIdr(item.totalExpensesIdr),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }
    }
}
