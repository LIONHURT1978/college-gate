package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.*
import com.example.ui.AppViewModel
import com.example.ui.components.PortalDrawerContent
import com.example.ui.screens.*
import com.example.ui.theme.UniversityPortalTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: AppViewModel = viewModel()
            val darkTheme by viewModel.darkTheme.collectAsStateWithLifecycle()

            UniversityPortalTheme(darkTheme = darkTheme) {
                UniversityPortalApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun UniversityPortalApp(viewModel: AppViewModel) {
    val needsAdminSetup by viewModel.needsAdminSetup.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val authLoading by viewModel.authLoading.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val darkTheme by viewModel.darkTheme.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val newsList by viewModel.newsList.collectAsStateWithLifecycle()
    val videosList by viewModel.videosList.collectAsStateWithLifecycle()
    val galleryPhotos by viewModel.galleryPhotos.collectAsStateWithLifecycle()
    val colleges by viewModel.colleges.collectAsStateWithLifecycle()
    val services by viewModel.services.collectAsStateWithLifecycle()
    val developerProfile by viewModel.developerProfile.collectAsStateWithLifecycle()

    val userSalaries by viewModel.userSalaries.collectAsStateWithLifecycle()
    val activeSalaryRecord by viewModel.activeSalaryRecord.collectAsStateWithLifecycle()
    val activeSalaryItems by viewModel.activeSalaryItems.collectAsStateWithLifecycle()
    val userDocuments by viewModel.userDocuments.collectAsStateWithLifecycle()
    val userFamily by viewModel.userFamily.collectAsStateWithLifecycle()
    val userServiceRequests by viewModel.userServiceRequests.collectAsStateWithLifecycle()

    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val totalUserCount by viewModel.totalUserCount.collectAsStateWithLifecycle()
    val inquiries by viewModel.inquiries.collectAsStateWithLifecycle()

    val parsedImportRows by viewModel.parsedImportRows.collectAsStateWithLifecycle()
    val importSourceName by viewModel.importSourceName.collectAsStateWithLifecycle()
    val importProgress by viewModel.importProgress.collectAsStateWithLifecycle()
    val lastBulkResult by viewModel.lastBulkResult.collectAsStateWithLifecycle()
    val lastSingleCred by viewModel.lastGeneratedSingleCred.collectAsStateWithLifecycle()
    val parsedSalaryRows by viewModel.parsedSalaryRows.collectAsStateWithLifecycle()
    val salaryImportSourceName by viewModel.salaryImportSourceName.collectAsStateWithLifecycle()
    val salaryImportRunning by viewModel.salaryImportRunning.collectAsStateWithLifecycle()
    val lastSalaryImportResult by viewModel.lastSalaryImportResult.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var activeVideoDialog by remember { mutableStateOf<VideoEntity?>(null) }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Loading splash while checking DB admin status
    if (needsAdminSetup == null) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        return
    }

    // Gate all screens behind authentication / first-run admin setup
    val user = currentUser
    if (user == null) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { _ ->
            AuthScreen(
                needsAdminSetup = needsAdminSetup == true,
                isLoading = authLoading,
                errorMessage = authError,
                onSetupAdmin = viewModel::setupInitialAdmin,
                onLogin = viewModel::login,
                onClearError = viewModel::clearAuthError
            )
        }
        return
    }

    // Handle back navigation on sub-screens
    BackHandler(enabled = currentScreen !is AppScreen.MainTabs || drawerState.isOpen) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            viewModel.goBackHome()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = currentScreen is AppScreen.MainTabs,
        drawerContent = {
            PortalDrawerContent(
                user = user,
                darkTheme = darkTheme,
                onToggleDarkTheme = viewModel::toggleDarkTheme,
                onNavigate = { target ->
                    scope.launch { drawerState.close() }
                    viewModel.navigateTo(target)
                },
                onLogout = {
                    scope.launch { drawerState.close() }
                    viewModel.logout()
                }
            )
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (currentScreen is AppScreen.MainTabs) {
                    PortalBottomNavigationBar(
                        selectedTab = selectedTab,
                        onSelectTab = viewModel::selectTab
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (val screen = currentScreen) {
                    AppScreen.MainTabs -> {
                        when (selectedTab) {
                            BottomTab.HOME -> HomeScreen(
                                user = user,
                                newsList = newsList,
                                videosList = videosList,
                                totalUserCount = totalUserCount,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onOpenSalary = { viewModel.navigateTo(AppScreen.Salaries) },
                                onOpenAdmin = { viewModel.navigateTo(AppScreen.Admin) },
                                onOpenAllNews = { viewModel.navigateTo(AppScreen.AllNews) },
                                onOpenNewsDetail = { id -> viewModel.navigateTo(AppScreen.NewsDetail(id)) },
                                onSelectVideo = { video -> activeVideoDialog = video }
                            )

                            BottomTab.GALLERY -> GalleryScreen(
                                photos = galleryPhotos,
                                onOpenDrawer = { scope.launch { drawerState.open() } }
                            )

                            BottomTab.SERVICES -> ServicesScreen(
                                services = services,
                                myRequests = userServiceRequests,
                                onSubmitRequest = viewModel::submitServiceRequest,
                                onOpenDrawer = { scope.launch { drawerState.open() } }
                            )

                            BottomTab.COLLEGES -> CollegesScreen(
                                colleges = colleges,
                                onOpenDrawer = { scope.launch { drawerState.open() } }
                            )

                            BottomTab.CONTACT -> ContactScreen(
                                user = user,
                                onSubmitInquiry = viewModel::submitInquiry,
                                onOpenAboutApp = { viewModel.navigateTo(AppScreen.AboutApp) },
                                onOpenDrawer = { scope.launch { drawerState.open() } }
                            )
                        }
                    }

                    AppScreen.Salaries -> SalaryScreen(
                        user = user,
                        allRecords = userSalaries,
                        activeRecord = activeSalaryRecord,
                        lineItems = activeSalaryItems,
                        onSelectRecord = viewModel::selectSalaryRecord,
                        onRefresh = viewModel::refreshSalaries,
                        onBack = viewModel::goBackHome
                    )

                    AppScreen.Profile -> ProfileScreen(
                        user = user,
                        onUpdateProfile = viewModel::updateProfile,
                        onChangePassword = viewModel::changeOwnPassword,
                        onBack = viewModel::goBackHome
                    )

                    AppScreen.Documents -> DocumentsScreen(
                        documents = userDocuments,
                        onSaveDocument = viewModel::saveDocument,
                        onDeleteDocument = viewModel::deleteDocument,
                        onBack = viewModel::goBackHome
                    )

                    AppScreen.Family -> FamilyScreen(
                        members = userFamily,
                        onSaveMember = viewModel::saveFamilyMember,
                        onDeleteMember = viewModel::deleteFamilyMember,
                        onBack = viewModel::goBackHome
                    )

                    AppScreen.Admin -> AdminScreen(
                        currentAdminId = user.id,
                        users = allUsers,
                        newsList = newsList,
                        videosList = videosList,
                        inquiries = inquiries,
                        parsedImportRows = parsedImportRows,
                        importSourceName = importSourceName,
                        importProgress = importProgress,
                        lastBulkResult = lastBulkResult,
                        lastSingleCred = lastSingleCred,
                        parsedSalaryRows = parsedSalaryRows,
                        salaryImportSourceName = salaryImportSourceName,
                        salaryImportRunning = salaryImportRunning,
                        lastSalaryImportResult = lastSalaryImportResult,
                        onClearSingleCred = viewModel::clearSingleCredDialog,
                        onCreateSingleUser = viewModel::createSingleUser,
                        onToggleUserActive = viewModel::toggleUserActive,
                        onResetUserPassword = viewModel::resetUserPassword,
                        onDeleteUser = viewModel::deleteUser,
                        onPickSpreadsheet = viewModel::parseSpreadsheetFile,
                        onLoadSample500 = viewModel::loadSample500Students,
                        onCommitBulkImport = viewModel::commitBulkImport,
                        onClearImportPreview = viewModel::clearImportPreview,
                        onClearLastBulkResult = viewModel::clearLastBulkResult,
                        onPickSalaryFile = viewModel::parseSalarySpreadsheetFile,
                        onLoadSampleSalaries = viewModel::loadSampleMonthlySalaries,
                        onCommitSalaryImport = viewModel::commitSalaryImport,
                        onClearSalaryPreview = viewModel::clearSalaryImportPreview,
                        onClearSalaryResult = viewModel::clearSalaryImportResult,
                        onSaveManualSalary = viewModel::saveManualMonthlySalary,
                        onSaveNews = viewModel::saveNews,
                        onDeleteNews = viewModel::deleteNews,
                        onSaveVideo = viewModel::saveVideo,
                        onDeleteVideo = viewModel::deleteVideo,
                        onUpdateInquiryStatus = viewModel::updateInquiryStatus,
                        onBack = viewModel::goBackHome
                    )

                    AppScreen.AllNews -> AllNewsScreen(
                        newsList = newsList,
                        onBack = viewModel::goBackHome,
                        onOpenNews = { id -> viewModel.navigateTo(AppScreen.NewsDetail(id)) }
                    )

                    is AppScreen.NewsDetail -> {
                        val article by viewModel.observeNewsDetail(screen.newsId)
                            .collectAsStateWithLifecycle(initialValue = newsList.find { it.id == screen.newsId })
                        NewsDetailScreen(
                            news = article,
                            onBack = viewModel::goBackHome
                        )
                    }

                    AppScreen.AboutApp -> AboutAppScreen(
                        profile = developerProfile,
                        isAdmin = user.role == UserRole.ADMIN.name,
                        onUpdatePhoto = viewModel::updateDeveloperPhoto,
                        onSaveProfile = viewModel::saveDeveloperProfile,
                        onBack = viewModel::goBackHome
                    )
                }
            }
        }
    }

    activeVideoDialog?.let { video ->
        VideoDetailDialog(
            video = video,
            onDismiss = { activeVideoDialog = null }
        )
    }
}

@Composable
private fun PortalBottomNavigationBar(
    selectedTab: BottomTab,
    onSelectTab: (BottomTab) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        windowInsets = WindowInsets.navigationBars
    ) {
        BottomTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            val icon: ImageVector = when (tab) {
                BottomTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                BottomTab.GALLERY -> if (selected) Icons.Rounded.PhotoLibrary else Icons.Outlined.PhotoLibrary
                BottomTab.SERVICES -> if (selected) Icons.Rounded.MiscellaneousServices else Icons.Outlined.MiscellaneousServices
                BottomTab.COLLEGES -> if (selected) Icons.Rounded.Apartment else Icons.Outlined.Apartment
                BottomTab.CONTACT -> if (selected) Icons.Rounded.Forum else Icons.Outlined.Forum
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = { Icon(icon, contentDescription = tab.label) },
                label = { Text(tab.label, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.testTag("bottom_tab_${tab.route}")
            )
        }
    }
}
