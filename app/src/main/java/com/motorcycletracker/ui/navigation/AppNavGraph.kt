package com.motorcycletracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.motorcycletracker.ui.garage.GarageLogHistoryScreen
import com.motorcycletracker.ui.garage.GarageMoreScreen
import com.motorcycletracker.ui.garage.GaragePrimaryTab
import com.motorcycletracker.ui.garage.MotorcycleDetailScreen
import com.motorcycletracker.ui.garage.MotorcycleDetailViewModel
import com.motorcycletracker.ui.settings.ReminderSettingsScreen
import com.motorcycletracker.ui.settings.ReminderSettingsViewModel
import com.motorcycletracker.ui.profile.ProfileScreen
import com.motorcycletracker.ui.profile.ProfileViewModel
import com.motorcycletracker.ui.profile.OilCatalogScreen
import com.motorcycletracker.ui.profile.TireInformationScreen
import com.motorcycletracker.ui.garage.DetailTab
import com.motorcycletracker.ui.education.EducationArticleScreen
import com.motorcycletracker.ui.education.EducationRelatedScreen
import com.motorcycletracker.ui.education.EducationScreen
import com.motorcycletracker.ui.documents.LicenseDocumentsScreen
import com.motorcycletracker.ui.documents.LicenseDocumentsViewModel

private object Routes {
    const val DASHBOARD = "dashboard"
    const val LOG_HISTORY = "log_history"
    const val MORE = "more"
    const val ADD_MOTORCYCLE = "add_motorcycle"
    const val EDIT_MOTORCYCLE = "edit_motorcycle/{motorcycleId}"
    const val MOTORCYCLE_DETAIL =
        "motorcycle_detail/{motorcycleId}?tab={tab}&logTireChange={logTireChange}"
    const val REMINDERS = "reminders"
    const val BACKUP_EXPORT = "backup_export"
    const val OIL_CATALOG = "oil_catalog"
    const val OIL_CATALOG_FOR_MODEL = "oil_catalog/model/{modelId}"
    const val TIRE_INFORMATION = "tire_information"
    const val EDUCATION = "education"
    const val EDUCATION_ARTICLE = "education/article/{articleId}"
    const val DOCUMENTS = "documents"

    fun editMotorcycle(id: Long) = "edit_motorcycle/$id"
    fun oilCatalogForModel(modelId: String) = "oil_catalog/model/$modelId"
    fun educationArticle(articleId: String) = "education/article/$articleId"
    fun motorcycleDetail(
        id: Long,
        tab: DetailTab = DetailTab.SCHEDULES,
        logTireChange: Boolean = false
    ) = "motorcycle_detail/$id?tab=${tab.name}&logTireChange=$logTireChange"
    const val PROFILE = "profile"
}

@Composable
fun AppNavGraph(container: AppContainer) {
    val navController = rememberNavController()
    val openPrimaryTab: (GaragePrimaryTab) -> Unit = { tab ->
        val route = when (tab) {
            GaragePrimaryTab.GARAGE -> Routes.DASHBOARD
            GaragePrimaryTab.LOG_HISTORY -> Routes.LOG_HISTORY
            GaragePrimaryTab.MORE -> Routes.MORE
        }
        navController.navigate(route) {
            popUpTo(Routes.DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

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
                        oilProductsFlow = container.database.oilProductDao().observeAll(),
                        motorcycleModelsFlow = container.database.motorcycleModelDao().observeAll(),
                        motorcyclePreferencesFlow =
                            container.database.personalPreferencesDao()
                                .observeMotorcyclePreferences(),
                        tireRepository = container.tireRepository
                    )
                }
            )
            GarageDashboardScreen(
                viewModel = viewModel,
                onAddMotorcycle = { navController.navigate(Routes.ADD_MOTORCYCLE) },
                onSelectMotorcycle = { id ->
                    navController.navigate(Routes.motorcycleDetail(id))
                },
                onOpenHistory = {
                    openPrimaryTab(GaragePrimaryTab.LOG_HISTORY)
                },
                onOpenMore = {
                    openPrimaryTab(GaragePrimaryTab.MORE)
                },
                onRestoreBackup = {
                    navController.navigate(Routes.BACKUP_EXPORT)
                }
            )
        }

        composable(Routes.LOG_HISTORY) {
            val viewModel: GarageDashboardViewModel = viewModel(
                factory = simpleFactory {
                    GarageDashboardViewModel(
                        garageRepository = container.garageRepository,
                        maintenanceRepository = container.maintenanceRepository,
                        oilProductsFlow = container.database.oilProductDao().observeAll(),
                        motorcycleModelsFlow = container.database.motorcycleModelDao().observeAll(),
                        motorcyclePreferencesFlow =
                            container.database.personalPreferencesDao()
                                .observeMotorcyclePreferences(),
                        tireRepository = container.tireRepository
                    )
                }
            )
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            GarageLogHistoryScreen(
                isLoading = state.isLoading,
                motorcycles = state.items,
                onOpenMotorcycleHistory = { id ->
                    navController.navigate(
                        Routes.motorcycleDetail(id, DetailTab.HISTORY)
                    )
                },
                onSelectTab = openPrimaryTab
            )
        }

        composable(Routes.MORE) {
            val viewModel: GarageDashboardViewModel = viewModel(
                factory = simpleFactory {
                    GarageDashboardViewModel(
                        garageRepository = container.garageRepository,
                        maintenanceRepository = container.maintenanceRepository,
                        oilProductsFlow = container.database.oilProductDao().observeAll(),
                        motorcycleModelsFlow = container.database.motorcycleModelDao().observeAll(),
                        motorcyclePreferencesFlow =
                            container.database.personalPreferencesDao()
                                .observeMotorcyclePreferences(),
                        tireRepository = container.tireRepository
                    )
                }
            )
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            GarageMoreScreen(
                motorcycles = state.items,
                onOpenEducation = { navController.navigate(Routes.EDUCATION) },
                onOpenOilCatalog = { navController.navigate(Routes.OIL_CATALOG) },
                onOpenTireInfo = { navController.navigate(Routes.TIRE_INFORMATION) },
                onOpenExpenses = { motorcycleId ->
                    navController.navigate(
                        Routes.motorcycleDetail(motorcycleId, DetailTab.EXPENSES)
                    )
                },
                onOpenBackupExport = { navController.navigate(Routes.BACKUP_EXPORT) },
                onOpenReminders = { navController.navigate(Routes.REMINDERS) },
                onOpenDocuments = { navController.navigate(Routes.DOCUMENTS) },
                onOpenProfile = { navController.navigate(Routes.PROFILE) },
                onSelectTab = openPrimaryTab,
                onLanguagePreferenceChanged = { language ->
                    container.reminderPreferences.setLanguage(language.tag)
                }
            )
        }

        composable(Routes.ADD_MOTORCYCLE) {
            val viewModel: AddEditMotorcycleViewModel = viewModel(
                factory = simpleFactory {
                    AddEditMotorcycleViewModel(
                        motorcycleId = null,
                        garageRepository = container.garageRepository,
                        motorcycleModelsFlow = container.database.motorcycleModelDao().observeAll(),
                        oilProductsFlow = container.database.oilProductDao().observeAll(),
                        oilCompatibilityFlow = container.database.motorcycleModelDao()
                            .observeAllOilCompatibility(),
                        tireRepository = container.tireRepository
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
                        garageRepository = container.garageRepository,
                        motorcycleModelsFlow = container.database.motorcycleModelDao().observeAll(),
                        oilProductsFlow = container.database.oilProductDao().observeAll(),
                        oilCompatibilityFlow = container.database.motorcycleModelDao()
                            .observeAllOilCompatibility(),
                        tireRepository = container.tireRepository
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
                },
                navArgument("logTireChange") {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { backStackEntry ->
            val motorcycleId = backStackEntry.arguments?.getLong("motorcycleId") ?: 0L
            val initialTab = backStackEntry.arguments?.getString("tab")
                ?.let { value -> DetailTab.entries.firstOrNull { it.name == value } }
                ?: DetailTab.SCHEDULES
            val logTireChange = backStackEntry.arguments?.getBoolean("logTireChange") ?: false
            val viewModel: MotorcycleDetailViewModel = viewModel(
                factory = simpleFactory {
                    MotorcycleDetailViewModel(
                        motorcycleId = motorcycleId,
                        garageRepository = container.garageRepository,
                        maintenanceRepository = container.maintenanceRepository,
                        initialTab = initialTab,
                        oilProductsFlow = container.database.oilProductDao().observeAll(),
                        motorcycleModelsFlow = container.database.motorcycleModelDao().observeAll(),
                        oilCompatibilityFlow = container.database.motorcycleModelDao()
                            .observeAllOilCompatibility(),
                        componentTemplatesFlow = container.database.motorcycleModelDao()
                            .observeAllTemplates(),
                        tireRepository = container.tireRepository,
                        tirePressureSpecificationsFlow = container.database.motorcycleModelDao()
                            .observeAllTirePressures(),
                        personalPreferencesDao = container.database.personalPreferencesDao()
                    )
                }
            )
            MotorcycleDetailScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onEditMotorcycle = { id ->
                    navController.navigate(Routes.editMotorcycle(id))
                },
                onOpenEducationArticle = { articleId ->
                    navController.navigate(Routes.educationArticle(articleId))
                },
                openTireChangeOnLoad = logTireChange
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

        composable(Routes.DOCUMENTS) {
            val viewModel: LicenseDocumentsViewModel = viewModel(
                factory = simpleFactory {
                    LicenseDocumentsViewModel(container.database.licenseDao())
                }
            )
            LicenseDocumentsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Routes.BACKUP_EXPORT) {
            val viewModel: BackupAndExportViewModel = viewModel(
                factory = simpleFactory {
                    BackupAndExportViewModel(
                        backupRepository = container.backupRepository,
                        mediaDirectory = container.mediaDirectory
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
                factory = profileViewModelFactory(container)
            )
            ProfileScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onEditMotorcycle = { id -> navController.navigate(Routes.editMotorcycle(id)) },
                onAddMotorcycle = { navController.navigate(Routes.ADD_MOTORCYCLE) },
                onOpenOilCatalog = { modelId ->
                    if (modelId == null) {
                        navController.navigate(Routes.OIL_CATALOG)
                    } else {
                        navController.navigate(Routes.oilCatalogForModel(modelId))
                    }
                },
                onLogTireChange = { id ->
                    navController.navigate(Routes.motorcycleDetail(id, logTireChange = true))
                },
                onOpenEducationArticle = { articleId ->
                    navController.navigate(Routes.educationArticle(articleId))
                }
            )
        }

        composable(Routes.OIL_CATALOG) {
            val viewModel: ProfileViewModel = viewModel(
                factory = profileViewModelFactory(container)
            )
            OilCatalogScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onOpenEducationArticle = { articleId ->
                    navController.navigate(Routes.educationArticle(articleId))
                }
            )
        }

        composable(
            route = Routes.OIL_CATALOG_FOR_MODEL,
            arguments = listOf(navArgument("modelId") { type = NavType.StringType })
        ) { entry ->
            val viewModel: ProfileViewModel = viewModel(
                factory = profileViewModelFactory(container)
            )
            OilCatalogScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onOpenEducationArticle = { articleId ->
                    navController.navigate(Routes.educationArticle(articleId))
                },
                modelId = entry.arguments?.getString("modelId")
            )
        }

        composable(Routes.TIRE_INFORMATION) {
            val viewModel: ProfileViewModel = viewModel(
                factory = profileViewModelFactory(container)
            )
            TireInformationScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onOpenEducationArticle = { articleId ->
                    navController.navigate(Routes.educationArticle(articleId))
                },
                onOpenMotorcycleProfile = { navController.navigate(Routes.PROFILE) }
            )
        }

        composable(Routes.EDUCATION) {
            EducationScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenArticle = { articleId ->
                    navController.navigate(Routes.educationArticle(articleId))
                }
            )
        }

        composable(
            route = Routes.EDUCATION_ARTICLE,
            arguments = listOf(navArgument("articleId") { type = NavType.StringType })
        ) { entry ->
            EducationArticleScreen(
                articleId = entry.arguments?.getString("articleId").orEmpty(),
                onNavigateBack = { navController.popBackStack() },
                onOpenRelatedScreen = { destination ->
                    val route = when (destination) {
                        EducationRelatedScreen.OIL_CATALOG -> Routes.OIL_CATALOG
                        EducationRelatedScreen.TIRE_CATALOG -> Routes.TIRE_INFORMATION
                        EducationRelatedScreen.MOTORCYCLE_PROFILE -> Routes.PROFILE
                    }
                    navController.navigate(route)
                }
            )
        }
    }
}

private fun profileViewModelFactory(container: AppContainer): ViewModelProvider.Factory =
    simpleFactory {
        ProfileViewModel(
            garageRepository = container.garageRepository,
            oilProductDao = container.database.oilProductDao(),
            motorcycleModelDao = container.database.motorcycleModelDao(),
            tireRepository = container.tireRepository,
            tireCatalogDao = container.database.tireCatalogDao(),
            personalPreferencesDao = container.database.personalPreferencesDao(),
            customCatalogDao = container.database.customCatalogDao()
        )
    }

private inline fun <reified T : ViewModel> simpleFactory(
    crossinline creator: () -> T
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = creator() as VM
}
