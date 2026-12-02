package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.model.DocumentCategory
import com.example.data.model.VaultDocument
import com.example.security.BiometricAvailability
import com.example.security.BiometricHelper
import com.example.ui.navigation.VaultRoute
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.DocumentDetailScreen
import com.example.ui.screens.DocumentEditScreen
import com.example.ui.screens.DocumentsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.SonnetVaultTheme

private data class TopLevelTab(
    val label: String,
    val route: VaultRoute,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val TopLevelTabs = listOf(
    TopLevelTab(
        label = "Home",
        route = VaultRoute.Home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home",
    ),
    TopLevelTab(
        label = "Documents",
        route = VaultRoute.Documents,
        selectedIcon = Icons.Rounded.Description,
        unselectedIcon = Icons.Outlined.Description,
        testTag = "nav_documents",
    ),
    TopLevelTab(
        label = "Settings",
        route = VaultRoute.Settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings",
    ),
)

@Composable
fun SonnetVaultApp(
    viewModel: VaultViewModel,
    skipSplash: Boolean = false,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    var splashCompleted by remember { mutableStateOf(skipSplash) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    SonnetVaultTheme(themeMode = uiState.settings.themeMode) {
        Crossfade(
            targetState = splashCompleted && uiState.isInitialized,
            animationSpec = tween(durationMillis = 280),
            label = "splashTransition",
        ) { ready ->
            if (!ready) {
                SplashScreen(
                    onFinished = { splashCompleted = true },
                )
            } else if (uiState.isLocked) {
                val biometricReady = remember(uiState.settings.isBiometricEnabled) {
                    uiState.settings.isBiometricEnabled &&
                        BiometricHelper.checkAvailability(context) == BiometricAvailability.AVAILABLE
                }
                LockScreen(
                    expectedPinLength = uiState.settings.pinLength,
                    pinError = uiState.pinError,
                    lockoutRemainingSeconds = uiState.lockoutRemainingSeconds,
                    biometricAvailableAndEnabled = biometricReady && activity != null,
                    onSubmitPin = viewModel::submitPinUnlock,
                    onRequestBiometric = {
                        if (activity != null) {
                            BiometricHelper.authenticate(
                                activity = activity,
                                onSuccess = { viewModel.unlockWithBiometric() },
                                onFallbackToPin = {},
                                onError = {},
                            )
                        }
                    },
                    onClearError = viewModel::clearPinError,
                )
            } else {
                VaultMainShell(
                    uiState = uiState,
                    viewModel = viewModel,
                    activity = activity,
                    snackbarHostState = snackbarHostState,
                )
            }
        }
    }
}

@Composable
private fun VaultMainShell(
    uiState: VaultUiState,
    viewModel: VaultViewModel,
    activity: FragmentActivity?,
    snackbarHostState: SnackbarHostState,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val isTopLevelRoute = currentDestination?.hasRoute<VaultRoute.Home>() == true ||
        currentDestination?.hasRoute<VaultRoute.Documents>() == true ||
        currentDestination?.hasRoute<VaultRoute.Settings>() == true

    val isHomeVisible = currentDestination?.hasRoute<VaultRoute.Home>() == true

    fun navigateTopLevel(route: VaultRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                AnimatedVisibility(
                    visible = isTopLevelRoute && !useNavRail,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(140)),
                ) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        TopLevelTabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isTopLevelRoute && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.weight(0.15f))
                        TopLevelTabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                ),
                                modifier = Modifier
                                    .padding(vertical = 4.dp)
                                    .testTag(tab.testTag),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = VaultRoute.Home,
                    ) {
                        composable<VaultRoute.Home> {
                            HomeScreen(
                                uiState = uiState,
                                isHomeVisible = isHomeVisible,
                                onAddDocument = { category ->
                                    navController.navigate(
                                        VaultRoute.DocumentEdit(
                                            documentId = null,
                                            initialCategoryKey = category?.name,
                                        ),
                                    )
                                },
                                onOpenDocument = { docId ->
                                    navController.navigate(VaultRoute.DocumentDetail(docId))
                                },
                                onOpenCategory = { category ->
                                    viewModel.selectCategoryFilter(category)
                                    navigateTopLevel(VaultRoute.Documents)
                                },
                                onOpenAllDocuments = {
                                    viewModel.selectCategoryFilter(null)
                                    navigateTopLevel(VaultRoute.Documents)
                                },
                                onOpenSettings = {
                                    navigateTopLevel(VaultRoute.Settings)
                                },
                            )
                        }

                        composable<VaultRoute.Documents> {
                            DocumentsScreen(
                                uiState = uiState,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onSelectCategory = viewModel::selectCategoryFilter,
                                onOpenDocument = { docId ->
                                    navController.navigate(VaultRoute.DocumentDetail(docId))
                                },
                                onAddDocument = { category ->
                                    navController.navigate(
                                        VaultRoute.DocumentEdit(
                                            documentId = null,
                                            initialCategoryKey = category?.name,
                                        ),
                                    )
                                },
                            )
                        }

                        composable<VaultRoute.Settings> {
                            SettingsScreen(
                                uiState = uiState,
                                onRefreshStorage = viewModel::refreshStorageSize,
                                onEnableAppLock = { pin -> viewModel.enableAppLock(pin) },
                                onChangePin = viewModel::changePin,
                                onDisableAppLock = viewModel::disableAppLock,
                                onSetBiometricEnabled = viewModel::setBiometricEnabled,
                                onRequestBiometricVerification = { onOk, onFail ->
                                    if (activity == null) {
                                        onFail("Biometric prompt unavailable in this context.")
                                    } else {
                                        BiometricHelper.authenticate(
                                            activity = activity,
                                            title = "Confirm Biometric Unlock",
                                            subtitle = "Verify your fingerprint or face to enable biometric unlock",
                                            negativeButtonText = "Cancel",
                                            onSuccess = onOk,
                                            onFallbackToPin = {},
                                            onError = onFail,
                                        )
                                    }
                                },
                                onSetAutoLockTimeout = viewModel::setAutoLockTimeout,
                                onLockNow = viewModel::lockVaultNow,
                                onSetThemeMode = viewModel::setThemeMode,
                                onSetDisplayName = viewModel::setDisplayName,
                                onWipeAllData = {
                                    viewModel.wipeAllData {
                                        navigateTopLevel(VaultRoute.Home)
                                    }
                                },
                                onOpenAbout = {
                                    navController.navigate(VaultRoute.About)
                                },
                            )
                        }

                        composable<VaultRoute.DocumentDetail> { entry ->
                            val route = entry.toRoute<VaultRoute.DocumentDetail>()
                            DocumentDetailScreen(
                                documentId = route.documentId,
                                documents = uiState.allDocuments,
                                onMarkAccessed = viewModel::markDocumentAccessed,
                                onTogglePinned = viewModel::togglePinned,
                                onEdit = { id ->
                                    navController.navigate(
                                        VaultRoute.DocumentEdit(documentId = id),
                                    )
                                },
                                onDelete = { id ->
                                    viewModel.deleteDocument(id) {
                                        navController.popBackStack()
                                    }
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable<VaultRoute.DocumentEdit> { entry ->
                            val route = entry.toRoute<VaultRoute.DocumentEdit>()
                            val initialCategory = route.initialCategoryKey
                                ?.let { DocumentCategory.fromKey(it) }
                                ?: DocumentCategory.NATIONAL_ID

                            val existingDoc by produceState<VaultDocument?>(
                                initialValue = uiState.allDocuments.firstOrNull { it.id == route.documentId },
                                key1 = route.documentId,
                            ) {
                                val id = route.documentId
                                if (id != null && value == null) {
                                    value = viewModel.getDocumentById(id)
                                }
                            }

                            DocumentEditScreen(
                                existingDocument = existingDoc,
                                initialCategory = initialCategory,
                                isSaving = uiState.isSavingDocument,
                                onSave = { existingId, category, title, fields, isPinned, createdAt ->
                                    viewModel.saveDocument(
                                        existingId = existingId,
                                        category = category,
                                        title = title,
                                        fields = fields,
                                        isPinned = isPinned,
                                        existingCreatedAt = createdAt,
                                        onSaved = { navController.popBackStack() },
                                        onError = { /* snackbar or inline */ },
                                    )
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable<VaultRoute.About> {
                            AboutScreen(
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
    }
}
