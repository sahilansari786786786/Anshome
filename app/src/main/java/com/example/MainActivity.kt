package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import com.example.ui.screens.AskScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.RouterScreen
import com.example.ui.theme.AnswerHomeTheme
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyBlueSoft
import kotlinx.coroutines.launch

private enum class AppTab(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  ASK("ask", R.string.tab_ask, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ask"),
  FRIENDS("friends", R.string.tab_friends, Icons.Filled.Group, Icons.Outlined.Group, "nav_friends"),
  LIBRARY("library", R.string.tab_saved, Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks, "nav_library"),
  ROUTER("router", R.string.tab_router, Icons.Filled.Person, Icons.Outlined.Person, "nav_router"),
}

class MainActivity : ComponentActivity() {

  private val viewModel: MainViewModel by viewModels()
  private var pendingAgeVerified18Plus: Boolean = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleAuthIntent(intent)

    setContent {
      AnswerHomeTheme {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        var ageVerified18Plus by rememberSaveable { mutableStateOf(false) }

        AnswerHomeRoot(
          uiState = uiState,
          ageVerified18Plus = ageVerified18Plus,
          onAgeVerifiedChange = {
            ageVerified18Plus = it
            pendingAgeVerified18Plus = it
            viewModel.clearAuthMessage()
          },
          onStartGoogleOAuth = {
            if (!ageVerified18Plus) {
              viewModel.showAuthError(getString(R.string.age_gate_required))
            } else {
              pendingAgeVerified18Plus = true
              val oauthUri = viewModel.buildGoogleOAuthUri()
              if (oauthUri != null) {
                startActivity(Intent(Intent.ACTION_VIEW, oauthUri))
              } else {
                viewModel.showAuthError("Supabase OAuth URL is unavailable.")
              }
            }
          },
          viewModel = viewModel,
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleAuthIntent(intent)
  }

  private fun handleAuthIntent(intent: Intent?) {
    val data = intent?.data ?: return
    if (data.scheme == "answerhome" && data.host == "auth") {
      viewModel.handleOAuthCallback(data, pendingAgeVerified18Plus || viewModel.uiState.value.session.ageVerified18Plus)
    }
  }
}

@Composable
private fun AnswerHomeRoot(
  uiState: MainUiState,
  ageVerified18Plus: Boolean,
  onAgeVerifiedChange: (Boolean) -> Unit,
  onStartGoogleOAuth: () -> Unit,
  viewModel: MainViewModel,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val context = LocalContext.current

  if (!uiState.sessionLoaded) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator(color = ElectricBlue)
    }
    return
  }

  if (!uiState.session.isAuthenticated) {
    Scaffold(
      containerColor = PureWhite,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
      AuthScreen(
        uiState = uiState,
        ageVerified18Plus = ageVerified18Plus,
        onAgeVerifiedChange = onAgeVerifiedChange,
        onGoogleSignIn = onStartGoogleOAuth,
        onEmailSignIn = { email, password ->
          viewModel.signInWithEmail(email, password, ageVerified18Plus)
        },
        onEmailSignUp = { email, password, fullName ->
          viewModel.signUpWithEmail(email, password, fullName, ageVerified18Plus)
        },
        onContinueAsGuest = {
          if (!ageVerified18Plus) {
            viewModel.showAuthError(context.getString(R.string.age_gate_required))
          } else {
            viewModel.continueAsGuest(ageVerified18Plus = true)
          }
        },
        onRefreshGoogleReady = viewModel::refreshGoogleReady,
        modifier = Modifier.padding(innerPadding),
      )
    }
    return
  }

  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = backStackEntry?.destination

  fun navigateToTab(route: String) {
    viewModel.playTapFeedback()
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      bottomBar = {
        if (!useNavRail) {
          NavigationBar(
            containerColor = PureWhite,
            tonalElevation = 3.dp,
          ) {
            AppTab.entries.forEach { tab ->
              val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = stringResource(tab.labelRes),
                  )
                },
                label = { Text(stringResource(tab.labelRes)) },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = ElectricBlue,
                  selectedTextColor = ElectricBlue,
                  indicatorColor = SkyBlueSoft,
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
        if (useNavRail) {
          NavigationRail(
            containerColor = PureWhite,
          ) {
            AppTab.entries.forEach { tab ->
              val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = stringResource(tab.labelRes),
                  )
                },
                label = { Text(stringResource(tab.labelRes)) },
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = AppTab.ASK.route,
          modifier = Modifier.weight(1f),
        ) {
          composable(AppTab.ASK.route) {
            AskScreen(
              uiState = uiState,
              onPromptChange = viewModel::updatePrompt,
              onImageSelected = viewModel::setSelectedImage,
              onStructuredModeChange = viewModel::setStructuredMode,
              onSelectClass = viewModel::selectClass,
              onSelectSubject = viewModel::selectSubject,
              onSelectEngine = viewModel::selectEnginePreference,
              onClearReplyToAnswer = { viewModel.setReplyToAnswer(null) },
              onReplyToAnswer = viewModel::setReplyToAnswer,
              onRewriteAnswer = viewModel::rewriteAnswer,
              onSubmitQuestion = viewModel::submitQuestion,
              onToggleBookmark = viewModel::toggleBookmark,
              onDeleteAnswer = viewModel::deleteAnswer,
              onNavigateToRouter = { navigateToTab(AppTab.ROUTER.route) },
              onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }
          composable(AppTab.FRIENDS.route) {
            FriendsScreen(
              uiState = uiState,
              onSearchQueryChange = viewModel::updateFriendSearch,
              onAddFriend = viewModel::addFriend,
              onPromoteFriend = { person ->
                viewModel.promoteToFriend(person)
                scope.launch { snackbarHostState.showSnackbar("Added ${person.name} to friends") }
              },
              onDeleteFriend = viewModel::deleteFriend,
              onOpenChat = viewModel::openFriendChat,
              onChatDraftChange = viewModel::updateChatDraft,
              onChatImageSelected = viewModel::setChatImage,
              onReplyToMessage = viewModel::setReplyToChatMessage,
              onSendChatMessage = viewModel::sendChatMessage,
            )
          }
          composable(AppTab.LIBRARY.route) {
            LibraryScreen(
              uiState = uiState,
              onSearchQueryChange = viewModel::updateSearchQuery,
              onSelectFilter = viewModel::selectFilter,
              onToggleBookmark = viewModel::toggleBookmark,
              onDeleteAnswer = viewModel::deleteAnswer,
              onReplyClick = { answer ->
                viewModel.setReplyToAnswer(answer)
                navigateToTab(AppTab.ASK.route)
              },
              onRewriteClick = viewModel::rewriteAnswer,
              onFollowUpClick = { followUp ->
                navigateToTab(AppTab.ASK.route)
                viewModel.submitQuestion(followUp)
              },
              onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }
          composable(AppTab.ROUTER.route) {
            RouterScreen(
              uiState = uiState,
              onUpdateProfilePhoto = viewModel::updateProfilePhoto,
              onSaveProfileDetails = viewModel::updateProfileDetails,
              onUpdateFeedbackSettings = viewModel::updateFeedbackSettings,
              onTestFeedback = viewModel::testFeedback,
              onSelectEngine = viewModel::selectEnginePreference,
              onClearCooldowns = {
                viewModel.clearCooldowns()
                scope.launch { snackbarHostState.showSnackbar("All provider cooldowns reset") }
              },
              onOpenAnswer = { navigateToTab(AppTab.LIBRARY.route) },
              onSignOut = viewModel::signOut,
              onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }
        }
      }
    }
  }
}
