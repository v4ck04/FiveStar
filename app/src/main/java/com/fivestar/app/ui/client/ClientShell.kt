package com.fivestar.app.ui.client

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fivestar.app.data.model.User
import com.fivestar.app.ui.common.GlassBottomBar
import com.fivestar.app.ui.common.Tab
import com.fivestar.app.ui.common.appViewModel
import com.fivestar.app.ui.chat.ChatScreen
import com.fivestar.app.ui.onboarding.OnboardingDialog
import com.fivestar.app.ui.theme.Night

object ClientRoutes {
    const val HOME = "home"
    const val WORKOUTS = "workouts"
    const val NUTRITION = "nutrition"
    const val ACTIVITY = "activity"
    const val PROFILE = "profile"
    const val SUBSCRIPTION = "subscription"
    const val CHAT = "chat"
    const val VIDEO = "video?url={url}"
    fun video(url: String) = "video?url=${Uri.encode(url)}"
}

@Composable
fun ClientShell(user: User, onLogout: () -> Unit) {
    val vm = appViewModel(key = "client_${user.uid}") { ClientViewModel(it, user.uid) }
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val tabs = listOf(
        Tab(ClientRoutes.HOME, "Početna", Icons.Outlined.Home),
        Tab(ClientRoutes.WORKOUTS, "Trening", Icons.Outlined.FitnessCenter),
        Tab(ClientRoutes.NUTRITION, "Ishrana", Icons.Outlined.Restaurant),
        Tab(ClientRoutes.ACTIVITY, "Aktivnost", Icons.Outlined.Insights),
        Tab(ClientRoutes.PROFILE, "Profil", Icons.Outlined.Person),
    )

    LaunchedEffect(vm.error) {
        vm.error?.let { snackbar.showSnackbar(it); vm.error = null }
    }

    val goSubscription = { nav.navigate(ClientRoutes.SUBSCRIPTION) }
    val playVideo = { url: String -> nav.navigate(ClientRoutes.video(url)) }

    Scaffold(
        containerColor = Night,
        bottomBar = { GlassBottomBar(nav, tabs) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        NavHost(nav, startDestination = ClientRoutes.HOME, modifier = Modifier.padding(bottom = padding.calculateBottomPadding())) {
            composable(ClientRoutes.HOME) {
                HomeScreen(
                    user, vm, onUpgrade = goSubscription, onPlayVideo = playVideo,
                    onOpenWorkouts = { nav.navigate(ClientRoutes.WORKOUTS) },
                    onOpenChat = { nav.navigate(ClientRoutes.CHAT) },
                )
            }
            composable(ClientRoutes.WORKOUTS) { WorkoutsScreen(user, vm, goSubscription, playVideo) }
            composable(ClientRoutes.NUTRITION) { NutritionScreen(user, vm, goSubscription) }
            composable(ClientRoutes.ACTIVITY) { ActivityScreen(user, vm, goSubscription) }
            composable(ClientRoutes.PROFILE) { ProfileScreen(user, vm, goSubscription, onLogout) }
            composable(ClientRoutes.CHAT) {
                val trainerId = user.trainerId
                if (trainerId == null) nav.popBackStack()
                else ChatScreen(
                    me = user, clientId = user.uid, clientName = user.name, trainerId = trainerId,
                    otherName = user.trainerName ?: "Trener", onBack = { nav.popBackStack() },
                )
            }
            composable(ClientRoutes.SUBSCRIPTION) { SubscriptionScreen(user, vm, onBack = { nav.popBackStack() }) }
            composable(
                ClientRoutes.VIDEO,
                arguments = listOf(navArgument("url") { type = NavType.StringType; defaultValue = "" }),
            ) { entry ->
                VideoPlayerScreen(entry.arguments?.getString("url").orEmpty(), onBack = { nav.popBackStack() })
            }
        }
    }

    // Pop-up poruka posle prve prijave: težina, visina i cilj
    if (!user.onboardingDone) {
        OnboardingDialog(user, vm)
    }
}
