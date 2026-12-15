package com.motorcycletracker.ui.garage

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.motorcycletracker.R
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.domain.notification.RegistrationExpiryEvaluator
import com.motorcycletracker.domain.notification.RegistrationExpiryStatus
import com.motorcycletracker.domain.oil.OilChangeStatus
import com.motorcycletracker.domain.schedule.ScheduleStatus
import com.motorcycletracker.ui.theme.StatusAttentionContainer
import com.motorcycletracker.ui.theme.StatusAttentionContent
import com.motorcycletracker.ui.theme.StatusDueContainer
import com.motorcycletracker.ui.theme.StatusDueContent
import com.motorcycletracker.ui.theme.StatusOkContainer
import com.motorcycletracker.ui.theme.StatusOkContent
import com.motorcycletracker.ui.theme.StatusOverdueContainer
import com.motorcycletracker.ui.theme.StatusOverdueContent
import com.motorcycletracker.ui.theme.StatusUnknownContainer
import com.motorcycletracker.ui.theme.StatusUnknownContent
import com.motorcycletracker.ui.common.DocumentExpiryStrip
import com.motorcycletracker.ui.common.PlateExpiryDialog
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageDashboardScreen(
    viewModel: GarageDashboardViewModel,
    onAddMotorcycle: () -> Unit,
    onSelectMotorcycle: (Long) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenMore: () -> Unit,
    onRestoreBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState = viewModel.uiState.collectAsStateWithLifecycle().value
    var plateUpdateTarget by remember { mutableStateOf<MotorcycleEntity?>(null) }
    val addMotorcycleDescription = stringResource(R.string.action_add_motorcycle)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = stringResource(R.string.title_garage),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddMotorcycle,
                modifier = Modifier
                    .testTag("fab_add_motorcycle")
                    .semantics { contentDescription = addMotorcycleDescription },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null
                )
            }
        },
        bottomBar = {
            GaragePrimaryNavigationBar(
                selectedTab = GaragePrimaryTab.GARAGE,
                onSelectTab = { tab ->
                    when (tab) {
                        GaragePrimaryTab.GARAGE -> Unit
                        GaragePrimaryTab.LOG_HISTORY -> onOpenHistory()
                        GaragePrimaryTab.MORE -> onOpenMore()
                    }
                }
            )
        }
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        top = 8.dp,
                        end = 16.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        val attentionCount = uiState.items.sumOf {
                            it.overdueCount + it.dueSoonCount
                        }
                        val stnkCount = uiState.items.count { item ->
                            val evaluation = RegistrationExpiryEvaluator.evaluate(
                                item.motorcycle.registrationExpiryDate,
                                LocalDate.now(ZoneId.of("Asia/Jakarta"))
                            )
                            evaluation.status == RegistrationExpiryStatus.UPCOMING ||
                                evaluation.status == RegistrationExpiryStatus.EXPIRED
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("garage_home_summary")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    stringResource(R.string.dashboard_attention_summary, attentionCount),
                                    modifier = Modifier.testTag("garage_attention_summary")
                                )
                                Text(
                                    stringResource(R.string.dashboard_stnk_summary, stnkCount),
                                    modifier = Modifier.testTag("garage_stnk_summary")
                                )
                            }
                        }
                    }
                    items(
                        items = uiState.items,
                        key = { it.motorcycle.id }
                    ) { item ->
                        GarageMotorcycleCard(
                            item = item,
                            onClick = { onSelectMotorcycle(item.motorcycle.id) },
                            onUpdatePlate = { plateUpdateTarget = item.motorcycle }
                        )
                    }
                    if (uiState.items.isEmpty()) {
                        item(key = "empty_garage_hint") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.empty_garage_description),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onAddMotorcycle,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("empty_garage_add_motorcycle")
                                ) {
                                    Text(stringResource(R.string.action_add_motorcycle))
                                }
                                OutlinedButton(
                                    onClick = onRestoreBackup,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("empty_garage_restore_backup")
                                ) {
                                    Text(stringResource(R.string.action_restore_backup_json))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    plateUpdateTarget?.let { motorcycle ->
        PlateExpiryDialog(
            currentExpiryDate = motorcycle.plateExpiryDate,
            onDismiss = { plateUpdateTarget = null },
            onSave = { isoDate ->
                viewModel.updatePlateExpiry(motorcycle.id, isoDate)
                plateUpdateTarget = null
            }
        )
    }
}

@Composable
private fun GarageMotorcycleCard(
    item: MotorcycleDashboardItem,
    onClick: () -> Unit,
    onUpdatePlate: () -> Unit
) {
    val bike = item.motorcycle
    val plateExpiry = RegistrationExpiryEvaluator.evaluate(
        bike.plateExpiryDate,
        LocalDate.now(ZoneId.of("Asia/Jakarta"))
    )

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bike_card_${bike.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (bike.modelId) {
                MotorcycleModelIds.YAMAHA_VIXION_3C1 -> Image(
                    painter = painterResource(R.drawable.bike_vixion_illustration),
                    contentDescription = stringResource(R.string.desc_vixion_photo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(9.dp))
                )
                MotorcycleModelIds.HONDA_GENIO_110 -> Image(
                    painter = painterResource(R.drawable.bike_genio_model),
                    contentDescription = stringResource(R.string.desc_genio_photo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(9.dp))
                )
                else -> Icon(
                    imageVector = Icons.Default.TwoWheeler,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(9.dp))
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = bike.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                bike.registrationNumber?.let { plate ->
                    Text(
                        text = plate,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                GarageStatusBadge(
                    label = stringResource(
                        R.string.garage_engine_oil_status,
                        oilStatusLabel(item.oilChange.status)
                    ),
                    status = item.oilChange.status
                )
                item.overallStatus?.let { status ->
                    GarageStatusBadge(
                        label = stringResource(
                            R.string.garage_overall_status,
                            scheduleStatusLabel(status)
                        ),
                        status = status,
                        modifier = Modifier.testTag("garage_overall_status_${bike.id}")
                    )
                }
                item.secondaryComponent?.let { component ->
                    GarageStatusBadge(
                        label = stringResource(
                            R.string.garage_component_status,
                            localizedComponentName(component.componentKey, component.componentName),
                            scheduleStatusLabel(component.status)
                        ),
                        status = component.status,
                        modifier = Modifier.testTag("garage_secondary_status_${bike.id}")
                    )
                }
                if (plateExpiry.status != RegistrationExpiryStatus.HIDDEN) {
                    DocumentExpiryStrip(
                        evaluation = plateExpiry,
                        soonMessage = R.string.plate_expiry_soon,
                        overdueMessage = R.string.plate_expiry_overdue,
                        updateAction = R.string.action_update_plate,
                        buttonTag = "btn_update_plate",
                        onUpdate = onUpdatePlate
                    )
                }
            }
        }
    }
}

@Composable
private fun GarageStatusBadge(
    label: String,
    status: OilChangeStatus
) {
    val colors = when (status) {
        OilChangeStatus.GOOD -> StatusOkContainer to StatusOkContent
        OilChangeStatus.NEED_CHANGE -> StatusDueContainer to StatusDueContent
        OilChangeStatus.NEED_ATTENTION -> StatusAttentionContainer to StatusAttentionContent
        OilChangeStatus.OVERDUE -> StatusOverdueContainer to StatusOverdueContent
        OilChangeStatus.UNKNOWN_BASELINE -> StatusUnknownContainer to StatusUnknownContent
    }
    GarageStatusBadgeSurface(label, colors.first, colors.second)
}

@Composable
private fun GarageStatusBadge(
    label: String,
    status: ScheduleStatus,
    modifier: Modifier = Modifier
) {
    val colors = when (status) {
        ScheduleStatus.OK -> StatusOkContainer to StatusOkContent
        ScheduleStatus.NEED_ATTENTION -> StatusAttentionContainer to StatusAttentionContent
        ScheduleStatus.DUE_SOON -> StatusDueContainer to StatusDueContent
        ScheduleStatus.OVERDUE -> StatusOverdueContainer to StatusOverdueContent
        ScheduleStatus.UNKNOWN_BASELINE -> StatusUnknownContainer to StatusUnknownContent
    }
    GarageStatusBadgeSurface(label, colors.first, colors.second, modifier)
}

@Composable
private fun GarageStatusBadgeSurface(
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    androidx.compose.material3.Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = CircleShape
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .then(modifier)
        )
    }
}

@Composable
private fun oilStatusLabel(status: OilChangeStatus): String = when (status) {
    OilChangeStatus.GOOD -> stringResource(R.string.oil_status_good)
    OilChangeStatus.NEED_CHANGE -> stringResource(R.string.oil_status_need_change)
    OilChangeStatus.NEED_ATTENTION -> stringResource(R.string.oil_status_need_attention)
    OilChangeStatus.OVERDUE -> stringResource(R.string.oil_status_overdue)
    OilChangeStatus.UNKNOWN_BASELINE -> stringResource(R.string.oil_status_unknown)
}

@Composable
private fun scheduleStatusLabel(status: ScheduleStatus): String = when (status) {
    ScheduleStatus.OK -> stringResource(R.string.status_ok)
    ScheduleStatus.NEED_ATTENTION -> stringResource(R.string.oil_status_need_attention)
    ScheduleStatus.DUE_SOON -> stringResource(R.string.status_due_soon)
    ScheduleStatus.OVERDUE -> stringResource(R.string.status_overdue)
    ScheduleStatus.UNKNOWN_BASELINE -> stringResource(R.string.status_unknown_baseline)
}
