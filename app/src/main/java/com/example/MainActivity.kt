package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.UiState
import com.example.security.configureAppCheck
import com.example.security.signOut
import com.example.ui.JebvynxViewModel
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BrandScreen
import com.example.ui.screens.ContentScreen
import com.example.ui.screens.GrowthScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.ElectricTealContainer
import com.example.ui.theme.JebvynxTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ADMIN_EMAIL = "jessedbless@gmail.com"

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("Today", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    CONTENT("Content", Icons.Rounded.ViewAgenda, Icons.Outlined.ViewAgenda),
    GROWTH("Growth", Icons.Rounded.AutoGraph, Icons.Outlined.AutoGraph),
    BRAND("Brand", Icons.Rounded.Brush, Icons.Outlined.Brush),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory: Configure App Check with launch intent before setContent, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            JebvynxTheme {
                JebvynxRootApp()
            }
        }
    }
}

@Composable
private fun JebvynxRootApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedWorkspace(
                uid = user.uid,
                displayName = user.displayName ?: "Creator",
                userEmail = user.email,
                isVerifiedAdmin = user.isEmailVerified && user.email.equals(ADMIN_EMAIL, ignoreCase = true)
            )
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(
    uid: String,
    displayName: String,
    userEmail: String?,
    isVerifiedAdmin: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val db = remember(context) {
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    }

    val viewModel: JebvynxViewModel = viewModel(
        key = uid,
        factory = JebvynxViewModel.provideFactory(uid = uid, displayName = displayName, db = db)
    )

    val workspaceState by viewModel.workspaceState.collectAsStateWithLifecycle()
    val brandState by viewModel.brandState.collectAsStateWithLifecycle()
    val agentState by viewModel.agentState.collectAsStateWithLifecycle()
    val contentState by viewModel.contentState.collectAsStateWithLifecycle()
    val platformsState by viewModel.platformsState.collectAsStateWithLifecycle()
    val logsState by viewModel.logsState.collectAsStateWithLifecycle()
    val memoryState by viewModel.memoryState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val systemConfigState by viewModel.systemConfigState.collectAsStateWithLifecycle()

    val cycleProgress by viewModel.cycleProgress.collectAsStateWithLifecycle()
    val busyMessage by viewModel.busyMessage.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val onboardingPreview by viewModel.onboardingPreview.collectAsStateWithLifecycle()
    val imageGenState by viewModel.imageGenState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage, errorMessage) {
        val msg = feedbackMessage ?: errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBannerMessages()
        }
    }

    var currentTab by remember { mutableStateOf(MainTab.TODAY) }
    var showRedoOnboarding by remember { mutableStateOf(false) }
    var showAdminScreen by remember { mutableStateOf(false) }

    val workspace = (workspaceState as? UiState.Success)?.data
    val brand = (brandState as? UiState.Success)?.data
    val agent = (agentState as? UiState.Success)?.data
    val content = (contentState as? UiState.Success)?.data.orEmpty()
    val platforms = (platformsState as? UiState.Success)?.data.orEmpty()
    val logs = (logsState as? UiState.Success)?.data.orEmpty()
    val memories = (memoryState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val systemConfig = (systemConfigState as? UiState.Success)?.data

    // Show clean loading state only during initial workspace fetch
    if (workspaceState is UiState.Loading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = ElectricTeal)
        }
        return
    }

    // Conversational Onboarding if not yet completed or user requested redo
    if (workspace?.onboardingCompleted == false || showRedoOnboarding) {
        OnboardingScreen(
            previewBrand = onboardingPreview,
            busyMessage = busyMessage,
            errorMessage = errorMessage,
            onGenerateBrand = { viewModel.generateOnboardingBrand(it) },
            onConfirmBrand = { profile, name, mode ->
                viewModel.confirmAndActivateBrand(profile, name, mode)
                showRedoOnboarding = false
                currentTab = MainTab.TODAY
            },
            onBackToSteps = { viewModel.clearOnboardingPreview() },
            onDismissError = { msg ->
                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            },
            onCancelRedo = if (showRedoOnboarding) {
                {
                    viewModel.clearOnboardingPreview()
                    showRedoOnboarding = false
                }
            } else null
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail && !showAdminScreen) {
                    NavigationBar(containerColor = ObsidianSurface) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricTeal,
                                    selectedTextColor = ElectricTeal,
                                    indicatorColor = ElectricTealContainer
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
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
                if (useRail && !showAdminScreen) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets(0))
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricTeal,
                                    selectedTextColor = ElectricTeal,
                                    indicatorColor = ElectricTealContainer
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (showAdminScreen && isVerifiedAdmin) {
                        AdminScreen(
                            config = systemConfig,
                            onBack = { showAdminScreen = false },
                            onSave = { textProv, imgProv, resProv, limit, msg ->
                                viewModel.saveSystemConfig(textProv, imgProv, resProv, limit, msg)
                            }
                        )
                    } else {
                        AnimatedContent(
                            targetState = currentTab,
                            label = "main_tabs"
                        ) { tab ->
                            when (tab) {
                                MainTab.TODAY -> TodayScreen(
                                    brand = brand,
                                    agent = agent,
                                    content = content,
                                    logs = logs,
                                    notifications = notifications,
                                    cycleProgress = cycleProgress,
                                    onRunCycle = { viewModel.runAutonomousCycle() },
                                    onTogglePause = { viewModel.toggleEmergencyPause(it) },
                                    onSelectMode = { viewModel.setOperatingMode(it) },
                                    onOpenContent = { currentTab = MainTab.CONTENT },
                                    onMarkNotificationRead = { viewModel.markNotificationRead(it) }
                                )
                                MainTab.CONTENT -> ContentScreen(
                                    brand = brand,
                                    items = content,
                                    busyMessage = busyMessage,
                                    imageGenState = imageGenState,
                                    onCreatePost = { p, f, pillar, prompt ->
                                        viewModel.generateSinglePost(p, f, pillar, prompt)
                                    },
                                    onGenerateImage = { viewModel.generateVisualImage(it) },
                                    onResetImage = { viewModel.resetImageState() },
                                    onUpdateStatus = { id, status -> viewModel.setContentStatus(id, status) },
                                    onSaveEdits = { id, t, c, s -> viewModel.saveContentEdits(id, t, c, s) },
                                    onDeletePost = { viewModel.deleteContent(it) },
                                    onInfoNotice = { msg ->
                                        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                )
                                MainTab.GROWTH -> GrowthScreen(
                                    brand = brand,
                                    content = content,
                                    memories = memories,
                                    onAddMemory = { cat, t, body -> viewModel.addMemory(cat, t, body) },
                                    onToggleMemory = { id, active -> viewModel.toggleMemory(id, active) },
                                    onDeleteMemory = { viewModel.deleteMemory(it) }
                                )
                                MainTab.BRAND -> BrandScreen(
                                    brand = brand,
                                    platforms = platforms,
                                    onSaveBrand = { viewModel.saveBrandEdits(it) },
                                    onRedoOnboarding = { showRedoOnboarding = true },
                                    onUpdatePlatform = { docId, handle, auto ->
                                        viewModel.updatePlatform(docId, handle, auto)
                                    }
                                )
                                MainTab.SETTINGS -> SettingsScreen(
                                    userEmail = userEmail,
                                    workspace = workspace,
                                    agent = agent,
                                    notifications = notifications,
                                    showAdminEntry = isVerifiedAdmin,
                                    onSelectMode = { viewModel.setOperatingMode(it) },
                                    onTogglePause = { viewModel.toggleEmergencyPause(it) },
                                    onSavePreferences = { name, obj, reqSens ->
                                        viewModel.updateAgentPreferences(name, obj, reqSens)
                                    },
                                    onMarkNotificationRead = { viewModel.markNotificationRead(it) },
                                    onOpenAdmin = { showAdminScreen = true },
                                    onSignOut = {
                                        signOut(credentialManager = credentialManager, scope = scope)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
