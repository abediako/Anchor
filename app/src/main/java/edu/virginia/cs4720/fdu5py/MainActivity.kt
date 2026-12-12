
package edu.virginia.cs4720.fdu5py

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Person

import com.google.firebase.auth.FirebaseAuth

import edu.virginia.cs4720.fdu5py.data.model.User
import edu.virginia.cs4720.fdu5py.data.repository.BuddyRepository
import edu.virginia.cs4720.fdu5py.data.repository.BuddySession
import edu.virginia.cs4720.fdu5py.ui.auth.AuthViewModel
import edu.virginia.cs4720.fdu5py.ui.auth.LoginScreen
import edu.virginia.cs4720.fdu5py.ui.goals.GoalViewModel
import edu.virginia.cs4720.fdu5py.ui.goals.GoalsScreen
import edu.virginia.cs4720.fdu5py.ui.home.HomeScreen
import edu.virginia.cs4720.fdu5py.ui.home.HomeViewModel
import edu.virginia.cs4720.fdu5py.ui.profile.ProfileScreen
import edu.virginia.cs4720.fdu5py.ui.profile.ProfileSetupScreen
import edu.virginia.cs4720.fdu5py.ui.profile.ProfileViewModel
import edu.virginia.cs4720.fdu5py.ui.quests.QuestMapScreen
import edu.virginia.cs4720.fdu5py.ui.messages.MessagesScreen
import edu.virginia.cs4720.fdu5py.ui.theme.Anchorfdu5pyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            Anchorfdu5pyTheme {
                AnchorApp()
            }
        }
    }
}

@Composable
fun AnchorApp(
    authViewModel: AuthViewModel = viewModel()
) {
    val authState by authViewModel.uiState.collectAsState()

    var selectedTab by rememberSaveable {
        mutableStateOf("Home")
    }

    if (!authState.isSignedIn) {
        LoginScreen(
            uiState = authState,
            onLogin = authViewModel::login,
            onRegister = authViewModel::register,
            onGoogleSignIn = authViewModel::signInWithGoogle,
            onClearError = authViewModel::clearError
        )
    } else {
        AnchorAuthenticated(
            onLogout = {
                selectedTab = "Home"
                authViewModel.logout()
            },
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it }
        )
    }
}

@Composable
fun AnchorAuthenticated(
    onLogout: () -> Unit,
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    profileViewModel: ProfileViewModel = viewModel()
) {
    val uiState by profileViewModel.uiState.collectAsState()
    val uid = FirebaseAuth.getInstance().currentUser?.uid

    LaunchedEffect(uid) {
        if (uid != null) {
            profileViewModel.loadProfile()
        }
    }

    when {
        uiState.isLoading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        uiState.user == null -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    uiState.errorMessage
                        ?: "Unable to load profile."
                )

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = profileViewModel::loadProfile
                ) {
                    Text("Retry")
                }

                TextButton(onClick = onLogout) {
                    Text("Sign Out")
                }
            }
        }

        uiState.user!!.username.isBlank() -> {
            ProfileSetupScreen(
                uiState = uiState,
                onComplete = profileViewModel::completeProfile,
                onSignOut = onLogout
            )
        }

        else -> {
            AnchorMainTabs(
                user = uiState.user!!,
                profileState = uiState,
                profileViewModel = profileViewModel,
                onLogout = onLogout,
                selectedTab = selectedTab,
                onTabSelected = onTabSelected
            )
        }
    }
}

@Composable
fun AnchorMainTabs(
    user: User,
    profileState:
    edu.virginia.cs4720.fdu5py.ui.profile.ProfileUiState,
    profileViewModel: ProfileViewModel,
    onLogout: () -> Unit,
    selectedTab: String,
    onTabSelected: (String) -> Unit
) {
    // Increases whenever Today is pressed,
    // including when already on the Home tab.
    var homeNavigationRequest by rememberSaveable(user.uid) {
        mutableIntStateOf(0)
    }

    // The location quest selected from Home.
    var mapQuestId by rememberSaveable(user.uid) {
        mutableStateOf<String?>(null)
    }

    val homeViewModel: HomeViewModel = viewModel(
        key = "Home-${user.uid}"
    )

    val homeState by homeViewModel.uiState.collectAsState()

    val goalViewModel: GoalViewModel = viewModel(
        key = "goals-${user.uid}"
    )

    val goalState by goalViewModel.uiState.collectAsState()

    LaunchedEffect(user.uid) {
        homeViewModel.loadQuests()
        goalViewModel.loadGoals()
    }

    // Listen for buddy invitations to show a Chat badge.
    val buddyRepository = remember {
        BuddyRepository()
    }

    var sessions by remember(user.uid) {
        mutableStateOf<List<BuddySession>>(emptyList())
    }

    DisposableEffect(user.uid) {
        val listener = buddyRepository.listenToSessions(
            onUpdate = { updatedSessions ->
                sessions = updatedSessions
            },
            onError = { error ->
                android.util.Log.e(
                    "AnchorNotifications",
                    "Unable to load buddy sessions",
                    error
                )
            }
        )

        onDispose {
            listener.remove()
        }
    }

    // Only incoming pending invitations count here.
    val pendingInvitations = sessions.count { session ->
        session.status == "pending" &&
                session.createdBy != user.uid &&
                user.uid in session.members
    }

    val notificationCount = pendingInvitations

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor =
                    MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp
            ) {
                val colors =
                    NavigationBarItemDefaults.colors(
                        selectedIconColor =
                            MaterialTheme.colorScheme.primary,
                        selectedTextColor =
                            MaterialTheme.colorScheme.primary,
                        indicatorColor =
                            MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor =
                            MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor =
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )

                // TODAY: Always return to the Home dashboard.
                NavigationBarItem(
                    selected = selectedTab == "Home" ||
                            selectedTab == "Goals",
                    onClick = {
                        homeNavigationRequest++
                        onTabSelected("Home")
                    },
                    colors = colors,
                    icon = {
                        Icon(
                            Icons.Outlined.Home,
                            contentDescription = "Today"
                        )
                    },
                    label = { Text("Today") }
                )

                NavigationBarItem(
                    selected = selectedTab == "Explore",
                    onClick = {
                        mapQuestId = null
                        onTabSelected("Explore")
                    },
                    colors = colors,
                    icon = {
                        Icon(
                            Icons.Outlined.Place,
                            contentDescription = "Map"
                        )
                    },
                    label = { Text("Explore") }
                )

                NavigationBarItem(
                    selected = selectedTab == "Messages",
                    onClick = {
                        onTabSelected("Messages")
                    },
                    colors = colors,
                    icon = {
                        BadgedBox(
                            badge = {
                                if (notificationCount > 0) {
                                    Badge {
                                        Text(
                                            if (notificationCount > 9) {
                                                "9+"
                                            } else {
                                                notificationCount.toString()
                                            }
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector =
                                    Icons.AutoMirrored.Filled.Message,
                                contentDescription = "Messages"
                            )
                        }
                    },
                    label = { Text("Chat") }
                )

                NavigationBarItem(
                    selected = selectedTab == "Profile",
                    onClick = {
                        onTabSelected("Profile")
                    },
                    colors = colors,
                    icon = {
                        Icon(
                            Icons.Outlined.Person,
                            contentDescription = "Profile"
                        )
                    },
                    label = { Text("Profile") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {

                "Home" -> HomeScreen(
                    displayName = user.displayName,
                    uiState = homeState,
                    goalState = goalState,
                    onRefresh = homeViewModel::loadQuests,
                    onCreateGoal = goalViewModel::createGoal,
                    onLogProgress = goalViewModel::logProgress,
                    onOpenGoals = {
                        onTabSelected("Goals")
                    },
                    onOpenQuestOnMap = { questId ->
                        mapQuestId = questId
                        onTabSelected("Explore")
                    },
                    homeNavigationRequest =
                        homeNavigationRequest
                )

                "Explore" -> QuestMapScreen(
                    quests = homeState.quests,
                    goals = goalState.goals,
                    initialQuestId = mapQuestId
                )

                "Messages" -> MessagesScreen(
                    userUid = user.uid
                )

                "Profile" -> ProfileScreen(
                    user = user,
                    isSaving = profileState.isSaving,
                    errorMessage = profileState.errorMessage,
                    onSaveName =
                        profileViewModel::updateDisplayName,
                    onLogout = onLogout
                )

                "Goals" -> GoalsScreen(
                    uiState = goalState,
                    onCreateGoal = goalViewModel::createGoal,
                    onLogProgress = goalViewModel::logProgress,
                    onBack = {
                        homeNavigationRequest++
                        onTabSelected("Home")
                    }
                )
            }
        }
    }
}
