package com.motorcycletracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.motorcycletracker.di.AppContainer
import com.motorcycletracker.ui.backup.BackupAndExportScreen
import com.motorcycletracker.ui.backup.BackupAndExportViewModel
import com.motorcycletracker.ui.garage.AddEditMotorcycleScreen
import com.motorcycletracker.ui.garage.AddEditMotorcycleViewModel
import com.motorcycletracker.ui.garage.GarageDashboardScreen
import com.motorcycletracker.ui.garage.GarageDashboardViewModel
import com.motorcycletracker.ui.garage.MotorcycleDetailScreen
import com.motorcycletracker.ui.garage.MotorcycleDetailViewModel
import com.motorcycletracker.ui.settings.ReminderSettingsScreen
import com.motorcycletracker.ui.settings.ReminderSettingsViewModel
import com.motorcycletracker.ui.profile.ProfileScreen
import com.motorcycletracker.ui.profile.ProfileViewModel
import com.motorcycletracker.ui.garage.DetailTab

private object Routes {
    const val DASHBOARD = "dashboard"
    const val ADD_MOTORCYCLE = "add_motorcycle"
    const val EDIT_MOTORCYCLE = "edit_motorcycle/{motorcycleId}"
    const val MOTORCYCLE_DETAIL = "motorcycle_detail/{motorcycleId}?tab={tab}"
    const val REMINDERS = "reminders"
    const val BACKUP_EXPORT = "backup_export"

    fun editMotorcycle(id: Long) = "edit_motorcycle/$id"
    fun motorcycleDetail(id: Long, tab: DetailTab = DetailTab.SCHEDULES) =
        "motorcycle_detail/$id?tab=${tab.name}"
    const val PROFILE = "profile"
}

@Composable
fun AppNavGraph(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.DASHBOARD
    ) {
        composable(Routes.DASHBOARD) {
            val viewModel: GarageDashboardViewModel = viewModel(
                factory = simpleFactory {
                    GarageDashboardViewModel(
                        garageRepository = container.garageRepository,
                        maintenanceRepository = container.maintenanceRepository,
                        oilProductsFlow = container.database.oilProductDao().observeAll()
                    )
                }
            )
            GarageDashboardScreen(
                viewModel = viewModel,
                onAddMotorcycle = { navController.navigate(Routes.ADD_MOTORCYCLE) },
                onSelectMotorcycle = { id ->
                    navController.navigate(Routes.motorcycleDetail(id))
                },
                onOpenReminders = {
                    navController.navigate(Routes.REMINDERS)
                },
                onOpenBackupExport = {
                    navController.navigate(Routes.BACKUP_EXPORT)
                },
                onOpenExpenses = {
                    viewModel.uiState.value.items.firstOrNull()?.let { item ->
                        navController.navigate(Routes.motorcycleDetail(item.motorcycle.id, DetailTab.EXPENSES))
                    }
                },
                onOpenServices = {
                    viewModel.uiState.value.items.firstOrNull()?.let { item ->
                        navController.navigate(Routes.motorcycleDetail(item.motorcycle.id, DetailTab.HISTORY))
                    }
                },
                onOpenProfile = { navController.navigate(Routes.PROFILE) }
            )
        }

        composable(Routes.ADD_MOTORCYCLE) {
            val viewModel: AddEditMotorcycleViewModel = viewModel(
                factory = simpleFactory {
                    AddEditMotorcycleViewModel(
                        motorcycleId = null,
                        garageRepository = container.garageRepository
                    )
                }
            )
            AddEditMotorcycleScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onSaved = { createdId ->
                    navController.navigate(Routes.motorcycleDetail(createdId)) {
                        popUpTo(Routes.DASHBOARD)
                    }
                }
            )
        }

        composable(
            route = Routes.EDIT_MOTORCYCLE,
            arguments = listOf(navArgument("motorcycleId") { type = NavType.LongType })
        ) { backStackEntry ->
            val motorcycleId = backStackEntry.arguments?.getLong("motorcycleId") ?: 0L
            val viewModel: AddEditMotorcycleViewModel = viewModel(
                factory = simpleFactory {
                    AddEditMotorcycleViewModel(
                        motorcycleId = motorcycleId,
                        garageRepository = container.garageRepository
                    )
                }
            )
            AddEditMotorcycleScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.MOTORCYCLE_DETAIL,
            arguments = listOf(
                navArgument("motorcycleId") { type = NavType.LongType },
                navArgument("tab") {
                    type = NavType.StringType
                    defaultValue = DetailTab.SCHEDULES.name
                }
            )
        ) { backStackEntry ->
            val motorcycleId = backStackEntry.arguments?.getLong("motorcycleId") ?: 0L
            val initialTab = backStackEntry.arguments?.getString("tab")
                ?.let { value -> DetailTab.entries.firstOrNull { it.name == value } }
                ?: DetailTab.SCHEDULES
            val viewModel: MotorcycleDetailViewModel = viewModel(
                factory = simpleFactory {
                    MotorcycleDetailViewModel(
                        motorcycleId = motorcycleId,
                        garageRepository = container.garageRepository,
                        maintenanceRepository = container.maintenanceRepository,
                        initialTab = initialTab
                    )
                }
            )
            MotorcycleDetailScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onEditMotorcycle = { id ->
                    navController.navigate(Routes.editMotorcycle(id))
                }
            )
        }

        composable(Routes.REMINDERS) {
            val viewModel: ReminderSettingsViewModel = viewModel(
                factory = simpleFactory {
                    ReminderSettingsViewModel(
                        settingsSource = container.reminderPreferences,
                        checkRunner = container.reminderCheckRunner,
                        scheduler = container.reminderScheduler
                    )
                }
            )
            ReminderSettingsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Routes.BACKUP_EXPORT) {
            val viewModel: BackupAndExportViewModel = viewModel(
                factory = simpleFactory {
                    BackupAndExportViewModel(
                        backupRepository = container.backupRepository
                    )
                }
            )
            BackupAndExportScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Routes.PROFILE) {
            val viewModel: ProfileViewModel = viewModel(
                factory = simpleFactory {
                    ProfileViewModel(
                        garageRepository = container.garageRepository,
                        oilProductDao = container.database.oilProductDao(),
                        resetProfile = { id -> container.resetVixionProfile(id) }
                    )
                }
            )
            ProfileScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onEditMotorcycle = { id -> navController.navigate(Routes.editMotorcycle(id)) },
                onAddMotorcycle = { navController.navigate(Routes.ADD_MOTORCYCLE) },
                onOpenBackup = { navController.navigate(Routes.BACKUP_EXPORT) },
                onOpenReminders = { navController.navigate(Routes.REMINDERS) }
            )
        }
    }
}

private inline fun <reified T : ViewModel> simpleFactory(
    crossinline creator: () -> T
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = creator() as VM
}
