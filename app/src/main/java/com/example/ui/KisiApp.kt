package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.screens.BankScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.TanyaScreen
import com.example.ui.screens.VaultScreen

object KisiRoutes {
    const val TANYA = "tanya_ai"
    const val BANK = "bank_kisi"
    const val VAULT = "impor_vault"
    const val RIWAYAT = "riwayat"
}

private data class KisiNavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val KISI_DESTINATIONS = listOf(
    KisiNavDestination(
        route = KisiRoutes.TANYA,
        labelRes = R.string.nav_ask,
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_tanya"
    ),
    KisiNavDestination(
        route = KisiRoutes.BANK,
        labelRes = R.string.nav_bank,
        selectedIcon = Icons.Rounded.LibraryBooks,
        unselectedIcon = Icons.Outlined.LibraryBooks,
        testTag = "nav_bank"
    ),
    KisiNavDestination(
        route = KisiRoutes.VAULT,
        labelRes = R.string.nav_vault,
        selectedIcon = Icons.Rounded.FolderOpen,
        unselectedIcon = Icons.Outlined.FolderOpen,
        testTag = "nav_vault"
    ),
    KisiNavDestination(
        route = KisiRoutes.RIWAYAT,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_history"
    )
)

@Composable
fun KisiApp(viewModel: KisiViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }

    val questionInput by viewModel.questionInput.collectAsStateWithLifecycle()
    val attachedScreenshotPath by viewModel.attachedScreenshotPath.collectAsStateWithLifecycle()
    val answerState by viewModel.answerState.collectAsStateWithLifecycle()
    val importExportState by viewModel.importExportState.collectAsStateWithLifecycle()
    val totalEntries by viewModel.totalEntries.collectAsStateWithLifecycle()
    val totalModules by viewModel.totalModules.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val bankSearchQuery by viewModel.bankSearchQuery.collectAsStateWithLifecycle()
    val bankEntries by viewModel.bankEntries.collectAsStateWithLifecycle()
    val importBatches by viewModel.importBatches.collectAsStateWithLifecycle()
    val chatHistory by viewModel.chatHistory.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()

    LaunchedEffect(importExportState) {
        when (val state = importExportState) {
            is ImportExportUiState.Completed -> {
                snackbarHostState.showSnackbar(state.message)
                viewModel.dismissImportExportState()
            }
            is ImportExportUiState.Error -> {
                snackbarHostState.showSnackbar(state.message)
            }
            else -> Unit
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        KISI_DESTINATIONS.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == dest.route
                            } == true
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        KISI_DESTINATIONS.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == dest.route
                            } == true
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = KisiRoutes.TANYA,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(KisiRoutes.TANYA) {
                        TanyaScreen(
                            questionInput = questionInput,
                            attachedScreenshotPath = attachedScreenshotPath,
                            answerState = answerState,
                            totalEntries = totalEntries,
                            totalModules = totalModules,
                            onQuestionChange = viewModel::updateQuestionInput,
                            onPickScreenshot = viewModel::attachScreenshot,
                            onRemoveScreenshot = viewModel::clearAttachedScreenshot,
                            onSubmitQuestion = viewModel::submitQuestion,
                            onLoadSamplePack = viewModel::loadSampleRetailPack,
                            onNavigateToVault = { navigateToTab(KisiRoutes.VAULT) },
                            onResetAnswer = viewModel::resetAnswerState
                        )
                    }
                    composable(KisiRoutes.BANK) {
                        BankScreen(
                            searchQuery = bankSearchQuery,
                            selectedCategory = selectedCategory,
                            categories = categories,
                            entries = bankEntries,
                            storageStats = storageStats,
                            onSearchQueryChange = viewModel::updateBankSearchQuery,
                            onCategorySelected = viewModel::selectCategory,
                            onSaveEntry = viewModel::saveManualEntry,
                            onDeleteEntry = viewModel::deleteEntry,
                            onLoadSamplePack = viewModel::loadSampleRetailPack,
                            onNavigateToVault = { navigateToTab(KisiRoutes.VAULT) }
                        )
                    }
                    composable(KisiRoutes.VAULT) {
                        VaultScreen(
                            storageStats = storageStats,
                            importBatches = importBatches,
                            importExportState = importExportState,
                            onImportUri = viewModel::importFileFromUri,
                            onExportJsonUri = viewModel::exportJsonToUri,
                            onExportXlsxUri = viewModel::exportXlsxToUri,
                            onLoadSamplePack = viewModel::loadSampleRetailPack,
                            onClearScreenshotCache = viewModel::clearScreenshotCache,
                            onClearKnowledgeBase = viewModel::clearKnowledgeBase,
                            onDismissStatus = viewModel::dismissImportExportState
                        )
                    }
                    composable(KisiRoutes.RIWAYAT) {
                        HistoryScreen(
                            historyItems = chatHistory,
                            onDeleteItem = viewModel::deleteHistoryItem,
                            onClearAll = viewModel::clearChatHistory
                        )
                    }
                }
            }
        }
    }
}
