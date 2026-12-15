package com.motorcycletracker.ui.garage

import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.motorcycletracker.R
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.ui.AppLanguage
import com.motorcycletracker.ui.AppLanguageManager

enum class GaragePrimaryTab {
    GARAGE,
    LOG_HISTORY,
    MORE
}

@Composable
fun GaragePrimaryNavigationBar(
    selectedTab: GaragePrimaryTab,
    onSelectTab: (GaragePrimaryTab) -> Unit
) {
    NavigationBar {
        NavigationBarItem(
            selected = selectedTab == GaragePrimaryTab.GARAGE,
            onClick = { onSelectTab(GaragePrimaryTab.GARAGE) },
            icon = { androidx.compose.material3.Icon(Icons.Default.Home, contentDescription = null) },
            label = { Text(stringResource(R.string.tab_garage)) },
            modifier = Modifier.testTag("tab_garage")
        )
        NavigationBarItem(
            selected = selectedTab == GaragePrimaryTab.LOG_HISTORY,
            onClick = { onSelectTab(GaragePrimaryTab.LOG_HISTORY) },
            icon = { androidx.compose.material3.Icon(Icons.Default.History, contentDescription = null) },
            label = { Text(stringResource(R.string.tab_log_history)) },
            modifier = Modifier.testTag("tab_log_history")
        )
        NavigationBarItem(
            selected = selectedTab == GaragePrimaryTab.MORE,
            onClick = { onSelectTab(GaragePrimaryTab.MORE) },
            icon = { androidx.compose.material3.Icon(Icons.Default.MoreVert, contentDescription = null) },
            label = { Text(stringResource(R.string.tab_more)) },
            modifier = Modifier.testTag("tab_more")
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageLogHistoryScreen(
    isLoading: Boolean,
    motorcycles: List<MotorcycleDashboardItem>,
    onOpenMotorcycleHistory: (Long) -> Unit,
    onSelectTab: (GaragePrimaryTab) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.title_log_history),
                        modifier = Modifier.testTag("title_log_history")
                    )
                }
            )
        },
        bottomBar = {
            GaragePrimaryNavigationBar(
                selectedTab = GaragePrimaryTab.LOG_HISTORY,
                onSelectTab = onSelectTab
            )
        }
    ) { innerPadding ->
        when {
            isLoading -> androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.CircularProgressIndicator()
            }

            motorcycles.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.empty_history),
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        text = stringResource(R.string.history_choose_motorcycle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                items(motorcycles, key = { "history-bike-${it.motorcycle.id}" }) { item ->
                    PrimaryActionRow(
                        title = item.motorcycle.name,
                        subtitle = item.motorcycle.registrationNumber
                            ?: stringResource(R.string.garage_registration_unavailable),
                        testTag = "history_bike_${item.motorcycle.id}",
                        onClick = { onOpenMotorcycleHistory(item.motorcycle.id) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageMoreScreen(
    motorcycles: List<MotorcycleDashboardItem>,
    onOpenEducation: () -> Unit,
    onOpenOilCatalog: () -> Unit,
    onOpenTireInfo: () -> Unit,
    onOpenExpenses: (Long) -> Unit,
    onOpenBackupExport: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenProfile: () -> Unit,
    onSelectTab: (GaragePrimaryTab) -> Unit,
    onLanguagePreferenceChanged: (AppLanguage) -> Unit
) {
    var activeLanguage by remember { mutableStateOf(AppLanguageManager.currentLanguage()) }
    var showExpensesMotorcyclePicker by remember { mutableStateOf(false) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.title_more)) })
        },
        bottomBar = {
            GaragePrimaryNavigationBar(
                selectedTab = GaragePrimaryTab.MORE,
                onSelectTab = onSelectTab
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeLanguage == AppLanguage.ENGLISH,
                        onClick = {
                            activeLanguage = AppLanguage.ENGLISH
                            AppLanguageManager.setLanguage(AppLanguage.ENGLISH)
                            onLanguagePreferenceChanged(AppLanguage.ENGLISH)
                        },
                        label = { Text(stringResource(R.string.language_english_short)) },
                        modifier = Modifier.testTag("language_english")
                    )
                    FilterChip(
                        selected = activeLanguage == AppLanguage.INDONESIAN,
                        onClick = {
                            activeLanguage = AppLanguage.INDONESIAN
                            AppLanguageManager.setLanguage(AppLanguage.INDONESIAN)
                            onLanguagePreferenceChanged(AppLanguage.INDONESIAN)
                        },
                        label = { Text(stringResource(R.string.language_indonesian_short)) },
                        modifier = Modifier.testTag("language_indonesian")
                    )
                }
            }
            item {
                PrimaryActionRow(
                    title = stringResource(R.string.more_guide),
                    testTag = "more_guide",
                    onClick = onOpenEducation
                )
            }
            item {
                PrimaryActionRow(
                    title = stringResource(R.string.more_documents),
                    testTag = "more_documents",
                    onClick = onOpenDocuments
                )
            }
            item {
                PrimaryActionRow(
                    title = stringResource(R.string.more_oil_catalog),
                    testTag = "more_oil_catalog",
                    onClick = onOpenOilCatalog
                )
            }
            item {
                PrimaryActionRow(
                    title = stringResource(R.string.more_tire_info),
                    testTag = "more_tire_info",
                    onClick = onOpenTireInfo
                )
            }
            if (motorcycles.isNotEmpty()) {
                item {
                    PrimaryActionRow(
                        title = stringResource(R.string.more_expenses),
                        testTag = "more_expenses",
                        onClick = {
                            when (motorcycles.size) {
                                1 -> onOpenExpenses(motorcycles.single().motorcycle.id)
                                else -> showExpensesMotorcyclePicker = true
                            }
                        }
                    )
                }
            }
            item {
                PrimaryActionRow(
                    title = stringResource(R.string.title_backup_export),
                    testTag = "more_backup_export",
                    onClick = onOpenBackupExport
                )
            }
            item {
                PrimaryActionRow(
                    title = stringResource(R.string.title_reminder_settings),
                    testTag = "more_reminders",
                    onClick = onOpenReminders
                )
            }
            item {
                PrimaryActionRow(
                    title = stringResource(R.string.more_motorcycle_profile),
                    testTag = "more_motorcycle_profile",
                    onClick = onOpenProfile
                )
            }
            item {
                PrimaryActionRow(
                    title = stringResource(R.string.more_privacy_policy),
                    testTag = "more_privacy_policy",
                    onClick = { showPrivacyPolicy = true }
                )
            }
        }
    }
    if (showExpensesMotorcyclePicker) {
        AlertDialog(
            onDismissRequest = { showExpensesMotorcyclePicker = false },
            title = { Text(stringResource(R.string.expenses_choose_motorcycle)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    motorcycles.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showExpensesMotorcyclePicker = false
                                    onOpenExpenses(item.motorcycle.id)
                                }
                                .testTag("expenses_motorcycle_${item.motorcycle.id}")
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MotorcyclePickerPhoto(
                                modelId = item.motorcycle.modelId,
                                testTag = "expenses_motorcycle_photo_${item.motorcycle.id}"
                            )
                            Text(
                                text = item.motorcycle.name,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        if (showPrivacyPolicy) {
                            AlertDialog(
                                onDismissRequest = { showPrivacyPolicy = false },
                                title = { Text(stringResource(R.string.more_privacy_policy)) },
                                text = { Text(stringResource(R.string.privacy_policy_placeholder_url)) },
                                confirmButton = {
                                    TextButton(onClick = { showPrivacyPolicy = false }) {
                                        Text(stringResource(R.string.action_ok))
                                    }
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExpensesMotorcyclePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun MotorcyclePickerPhoto(modelId: String?, testTag: String) {
    when (modelId) {
        MotorcycleModelIds.YAMAHA_VIXION_3C1 -> Image(
            painter = painterResource(R.drawable.bike_vixion_illustration),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(8.dp))
                .testTag(testTag)
        )
        MotorcycleModelIds.HONDA_GENIO_110 -> Image(
            painter = painterResource(R.drawable.bike_genio_model),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(8.dp))
                .testTag(testTag)
        )
        else -> Icon(
            imageVector = Icons.Default.TwoWheeler,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp).testTag(testTag)
        )
    }
}

@Composable
private fun PrimaryActionRow(
    title: String,
    testTag: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(vertical = 14.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = "›",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
