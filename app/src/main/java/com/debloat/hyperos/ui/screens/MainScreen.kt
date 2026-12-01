package com.debloat.hyperos.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.debloat.hyperos.R
import com.debloat.hyperos.data.AppLanguage
import com.debloat.hyperos.ui.components.CollapsibleCategoryHeader
import com.debloat.hyperos.ui.components.CompactTopBar
import com.debloat.hyperos.ui.components.DebloatSearchBar
import com.debloat.hyperos.ui.components.FilterChipBar
import com.debloat.hyperos.ui.components.FloatingSelectionBar
import com.debloat.hyperos.ui.components.PackageDetailBottomSheet
import com.debloat.hyperos.ui.components.PackageListCard
import com.debloat.hyperos.ui.components.ProfileImportSheet
import com.debloat.hyperos.ui.components.SettingsBottomSheet
import com.debloat.hyperos.ui.components.ShizukuGuideSheet
import com.debloat.hyperos.ui.components.UnsafeWarningDialog
import com.debloat.hyperos.ui.theme.DebloatTheme
import com.debloat.hyperos.ui.theme.ThemeOption
import com.debloat.hyperos.viewmodel.DebloatViewModel
import com.debloat.hyperos.viewmodel.DebloatViewModelFactory
import com.debloat.hyperos.viewmodel.FilterChipType
import com.debloat.hyperos.viewmodel.MainTab
import com.debloat.hyperos.viewmodel.ShizukuStatus

@Composable
fun MainScreen(
    viewModelFactory: DebloatViewModelFactory,
    currentTheme: ThemeOption = ThemeOption.AMOLED,
    currentLanguage: AppLanguage = AppLanguage.SYSTEM,
    onThemeChange: (ThemeOption) -> Unit = {},
    onLanguageChange: (AppLanguage) -> Unit = {}
) {
    val viewModel: DebloatViewModel = viewModel(factory = viewModelFactory)
    val uiState by viewModel.uiState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val historySessions by viewModel.historySessions.collectAsState()
    val importPreviewState by viewModel.profileImportPreview.collectAsState()

    val colors = DebloatTheme.colors
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showSettingsSheet by remember { mutableStateOf(false) }
    var showShizukuGuide by remember { mutableStateOf(false) }
    var showHistoryScreen by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportProfile(uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.parseProfileForImport(uri)
        }
    }

    LaunchedEffect(uiState.lastResultMessage) {
        uiState.lastResultMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.consumeResultMessage()
        }
    }

    if (showHistoryScreen) {
        HistoryScreen(
            sessions = historySessions,
            onBack = { showHistoryScreen = false },
            onRollbackSession = viewModel::rollbackSession,
            onClearHistory = viewModel::clearHistory
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = colors.background,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(
                        bottom = if (uiState.selectedCount > 0 || uiState.batchInProgress) 84.dp else 12.dp
                    )
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = colors.surfaceContainerHigh,
                        contentColor = colors.onSurfacePrimary,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            },
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.background)
                        .statusBarsPadding()
                ) {
                    CompactTopBar(
                        shizukuStatus = uiState.shizukuStatus,
                        onStatusPillClick = {
                            focusManager.clearFocus()
                            if (uiState.shizukuStatus == ShizukuStatus.GRANT_REQUIRED) {
                                viewModel.requestShizukuPermission()
                            } else {
                                showShizukuGuide = true
                            }
                        },
                        onRefreshClick = {
                            focusManager.clearFocus()
                            viewModel.refreshFromDevice()
                        },
                        onHistoryClick = {
                            focusManager.clearFocus()
                            showHistoryScreen = true
                        },
                        onSettingsClick = {
                            focusManager.clearFocus()
                            showSettingsSheet = true
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    DebloatSearchBar(
                        query = searchQuery,
                        onQueryChange = viewModel::onSearchQueryChange
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    FilterChipBar(
                        selectedChip = uiState.activeChip,
                        onChipSelected = { chip ->
                            focusManager.clearFocus()
                            viewModel.setActiveChip(chip)
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    MainTabRow(
                        activeTab = uiState.activeTab,
                        onTabSelected = { tab ->
                            focusManager.clearFocus()
                            viewModel.setActiveTab(tab)
                        }
                    )
                }
            }
        ) { innerPadding ->
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = colors.primaryAccent)
                }
            } else if (uiState.groups.isEmpty()) {
                val hasFilters = searchQuery.isNotBlank() || uiState.activeChip != FilterChipType.ALL
                EmptyPackageState(
                    activeTab = uiState.activeTab,
                    hasActiveFilters = hasFilters,
                    onClearFilters = viewModel::clearFilters,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { focusManager.clearFocus() })
                        },
                    contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp)
                ) {
                    uiState.groups.forEach { group ->
                        item(
                            key = "header_${group.category}",
                            contentType = "category_header"
                        ) {
                            CollapsibleCategoryHeader(
                                group = group,
                                onToggleExpand = {
                                    viewModel.toggleCategoryExpanded(group.category)
                                },
                                onSelectAllToggle = { selected ->
                                    viewModel.toggleCategoryVisibleSelection(
                                        packageNames = group.apps.map { it.packageName },
                                        selected = selected
                                    )
                                }
                            )
                        }

                        if (group.isExpanded) {
                            items(
                                items = group.apps,
                                key = { it.packageName },
                                contentType = { "package_card" }
                            ) { item ->
                                PackageListCard(
                                    item = item,
                                    onCardClick = {
                                        focusManager.clearFocus()
                                        viewModel.openPackageDetail(item)
                                    },
                                    onSelectedChange = { selected ->
                                        viewModel.toggleAppSelection(item.packageName, selected)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingSelectionBar(
            activeTab = uiState.activeTab,
            selectedCount = uiState.selectedCount,
            batchInProgress = uiState.batchInProgress,
            batchLabel = uiState.batchProgressLabel,
            batchCompleted = uiState.batchProgressCompleted,
            batchTotal = uiState.batchProgressTotal,
            onClearSelection = viewModel::clearSelection,
            onActionClick = viewModel::requestBatchAction,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    uiState.inspectedPackage?.let { detail ->
        PackageDetailBottomSheet(
            detail = detail,
            onDismiss = viewModel::dismissPackageDetail,
            onActionClick = { action ->
                viewModel.requestSinglePackageAction(detail.packageName, action)
            }
        )
    }

    uiState.unsafeConfirmation?.let { request ->
        UnsafeWarningDialog(
            request = request,
            onConfirm = viewModel::confirmUnsafeAction,
            onDismiss = viewModel::dismissUnsafeConfirmation
        )
    }

    importPreviewState?.let { preview ->
        ProfileImportSheet(
            previewState = preview,
            onApply = viewModel::applyImportedProfile,
            onDismiss = viewModel::dismissImportPreview
        )
    }

    if (showShizukuGuide) {
        ShizukuGuideSheet(
            status = uiState.shizukuStatus,
            onRequestPermission = viewModel::requestShizukuPermission,
            onDismiss = { showShizukuGuide = false }
        )
    }

    if (showSettingsSheet) {
        SettingsBottomSheet(
            currentTheme = currentTheme,
            currentLanguage = currentLanguage,
            onThemeChange = {
                onThemeChange(it)
                showSettingsSheet = false
            },
            onLanguageChange = {
                onLanguageChange(it)
                showSettingsSheet = false
            },
            onExportProfileClick = {
                showSettingsSheet = false
                exportLauncher.launch("debloat_profile_${System.currentTimeMillis()}.json")
            },
            onImportProfileClick = {
                showSettingsSheet = false
                importLauncher.launch(arrayOf("application/json"))
            },
            onOpenHistoryClick = {
                showSettingsSheet = false
                showHistoryScreen = true
            },
            onDismiss = { showSettingsSheet = false }
        )
    }
}

@Composable
private fun MainTabRow(
    activeTab: MainTab,
    onTabSelected: (MainTab) -> Unit
) {
    val colors = DebloatTheme.colors
    val tabs = listOf(
        MainTab.INSTALLED to R.string.tab_installed,
        MainTab.DISABLED to R.string.tab_disabled,
        MainTab.REMOVED to R.string.tab_removed
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { (tab, labelRes) ->
                val selected = activeTab == tab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onTabSelected(tab) }
                        .padding(top = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(labelRes),
                        color = if (selected) colors.primaryAccent else colors.onSurfaceSecondary,
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(3.dp)
                            .background(
                                color = if (selected) colors.primaryAccent else androidx.compose.ui.graphics.Color.Transparent,
                                shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                            )
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = 0.5.dp,
            color = colors.dividerSubtle
        )
    }
}

@Composable
private fun EmptyPackageState(
    activeTab: MainTab,
    hasActiveFilters: Boolean,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DebloatTheme.colors
    val messageRes = if (hasActiveFilters) {
        R.string.empty_filtered
    } else {
        when (activeTab) {
            MainTab.INSTALLED -> R.string.empty_installed
            MainTab.DISABLED -> R.string.empty_disabled
            MainTab.REMOVED -> R.string.empty_removed
        }
    }

    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(messageRes),
            color = colors.onSurfaceSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )

        if (hasActiveFilters) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onClearFilters,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, colors.primaryAccent),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryAccentContainer,
                    contentColor = colors.primaryAccentText
                )
            ) {
                Text(
                    text = stringResource(R.string.clear_filters),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
