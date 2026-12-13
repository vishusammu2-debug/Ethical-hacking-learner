package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.auth.attemptAutoSignIn
import com.example.ui.AurionViewModel
import com.example.ui.components.AurionAtmosphereBackground
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.AurionAuthScreen
import com.example.ui.screens.AurionSplashScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LanguageSelectorScreen
import com.example.ui.screens.PracticalLabsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressAndCertificatesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.Tutor4DScreen
import com.example.ui.screens.VideoTheoryScreen
import com.example.ui.theme.AurionTheme
import com.example.ui.theme.ElectricBlue
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            AurionTheme(darkTheme = true) {
                AurionRootApp()
            }
        }
    }
}

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    AI_CHAT("AI Chat", Icons.Rounded.SmartToy),
    LEARN("Learn", Icons.Rounded.School),
    PROGRESS("Progress", Icons.Rounded.Insights),
    PROFILE("Profile", Icons.Rounded.Person)
}

private enum class LearnSubMode(val label: String, val icon: ImageVector) {
    TUTORS_4D("4D Tutors", Icons.Rounded.ViewInAr),
    VIDEO_THEORY("Videos", Icons.Rounded.PlayCircle),
    PRACTICAL_LABS("Labs", Icons.Rounded.Science)
}

private enum class OverlayScreen {
    NONE,
    SETTINGS,
    LANGUAGES
}

@Composable
fun AurionRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isBootSplash by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    isBootSplash = false
                },
                onUnauthenticated = {
                    isBootSplash = false
                },
                scope = scope
            )
        }
        delay(900L)
        isBootSplash = false
    }

    if (isBootSplash) {
        AurionSplashScreen()
    } else if (currentUser == null) {
        AurionAuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            val viewModel: AurionViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        AurionViewModel(app.applicationContext, uid)
                    }
                }
            )
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            AurionTheme(darkTheme = settings.darkThemeEnabled) {
                AurionAuthenticatedShell(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AurionAuthenticatedShell(viewModel: AurionViewModel) {
    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var learnMode by remember { mutableStateOf(LearnSubMode.TUTORS_4D) }
    var overlay by remember { mutableStateOf(OverlayScreen.NONE) }
    var progressTabIndex by remember { mutableIntStateOf(0) }

    BackHandler(enabled = overlay != OverlayScreen.NONE || activeTab != MainTab.HOME) {
        if (overlay != OverlayScreen.NONE) {
            overlay = OverlayScreen.NONE
        } else {
            activeTab = MainTab.HOME
        }
    }

    AurionAtmosphereBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                ),
                bottomBar = {
                    if (!useRail && overlay == OverlayScreen.NONE) {
                        NavigationBar {
                            MainTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = activeTab == tab,
                                    onClick = { activeTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) }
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
                    if (useRail && overlay == OverlayScreen.NONE) {
                        NavigationRail {
                            MainTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = activeTab == tab,
                                    onClick = { activeTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }

                    val contentModifier = Modifier
                        .weight(1f)
                        .fillMaxSize()

                    when (overlay) {
                        OverlayScreen.SETTINGS -> {
                            SettingsScreen(
                                viewModel = viewModel,
                                onBack = { overlay = OverlayScreen.NONE },
                                onOpenLanguagePicker = { overlay = OverlayScreen.LANGUAGES },
                                modifier = contentModifier
                            )
                        }
                        OverlayScreen.LANGUAGES -> {
                            LanguageSelectorScreen(
                                viewModel = viewModel,
                                onBack = { overlay = OverlayScreen.NONE },
                                modifier = contentModifier
                            )
                        }
                        OverlayScreen.NONE -> {
                            when (activeTab) {
                                MainTab.HOME -> DashboardScreen(
                                    viewModel = viewModel,
                                    onOpenAiChat = { activeTab = MainTab.AI_CHAT },
                                    onOpen4DTutors = {
                                        learnMode = LearnSubMode.TUTORS_4D
                                        activeTab = MainTab.LEARN
                                    },
                                    onOpenVideoTheory = {
                                        learnMode = LearnSubMode.VIDEO_THEORY
                                        activeTab = MainTab.LEARN
                                    },
                                    onOpenPracticalLabs = {
                                        learnMode = LearnSubMode.PRACTICAL_LABS
                                        activeTab = MainTab.LEARN
                                    },
                                    onOpenLanguagePicker = { overlay = OverlayScreen.LANGUAGES },
                                    onOpenSettings = { overlay = OverlayScreen.SETTINGS },
                                    modifier = contentModifier
                                )
                                MainTab.AI_CHAT -> AiChatScreen(
                                    viewModel = viewModel,
                                    onOpenLanguagePicker = { overlay = OverlayScreen.LANGUAGES },
                                    modifier = contentModifier
                                )
                                MainTab.LEARN -> {
                                    Column(modifier = contentModifier) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                LearnSubMode.entries.forEach { mode ->
                                                    val selected = learnMode == mode
                                                    FilterChip(
                                                        selected = selected,
                                                        onClick = { learnMode = mode },
                                                        label = { Text(mode.label, maxLines = 1) },
                                                        leadingIcon = {
                                                            Icon(
                                                                imageVector = mode.icon,
                                                                contentDescription = mode.label
                                                            )
                                                        },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = ElectricBlue.copy(alpha = 0.2f),
                                                            selectedLabelColor = ElectricBlue
                                                        ),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("learn_mode_${mode.name.lowercase()}")
                                                    )
                                                }
                                            }
                                        }

                                        when (learnMode) {
                                            LearnSubMode.TUTORS_4D -> Tutor4DScreen(
                                                viewModel = viewModel,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                            )
                                            LearnSubMode.VIDEO_THEORY -> VideoTheoryScreen(
                                                viewModel = viewModel,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                            )
                                            LearnSubMode.PRACTICAL_LABS -> PracticalLabsScreen(
                                                viewModel = viewModel,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                                MainTab.PROGRESS -> ProgressAndCertificatesScreen(
                                    viewModel = viewModel,
                                    initialTab = progressTabIndex,
                                    modifier = contentModifier
                                )
                                MainTab.PROFILE -> ProfileScreen(
                                    viewModel = viewModel,
                                    onOpenSettings = { overlay = OverlayScreen.SETTINGS },
                                    onOpenCertificates = {
                                        progressTabIndex = 4
                                        activeTab = MainTab.PROGRESS
                                    },
                                    onOpenLanguagePicker = { overlay = OverlayScreen.LANGUAGES },
                                    modifier = contentModifier
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
