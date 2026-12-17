package com.fivestar.app.ui.trainer

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Person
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
import com.fivestar.app.data.model.PlanType
import com.fivestar.app.data.model.User
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fivestar.app.ui.chat.ChatScreen
import com.fivestar.app.ui.client.ClientRoutes
import com.fivestar.app.ui.client.VideoPlayerScreen
import com.fivestar.app.ui.common.GlassBottomBar
import com.fivestar.app.ui.common.Tab
import com.fivestar.app.ui.common.appViewModel
import com.fivestar.app.ui.theme.Night

@Composable
fun TrainerShell(trainer: User, onLogout: () -> Unit) {
    val vm = appViewModel(key = "trainer_${trainer.uid}") { TrainerViewModel(it, trainer) }
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(vm.message) { vm.message?.let { snackbar.showSnackbar(it); vm.message = null } }

    val tabs = listOf(
        Tab("requests", "Zahtevi", Icons.Outlined.Inbox),
        Tab("clients", "Klijenti", Icons.Outlined.Groups),
        Tab("profile", "Profil", Icons.Outlined.Person),
    )
    Scaffold(containerColor = Night, bottomBar = { GlassBottomBar(nav, tabs) }, snackbarHost = { SnackbarHost(snackbar) }) { p ->
        NavHost(nav, "requests", Modifier.padding(bottom = p.calculateBottomPadding())) {
            composable("requests") { RequestsScreen(trainer, vm) }
            composable("clients") { ClientsScreen(vm) { nav.navigate("client/$it") } }
            composable("profile") { TrainerProfileScreen(trainer, vm, onLogout) }
            composable("client/{id}", listOf(navArgument("id") { type = NavType.StringType })) { e ->
                val id = e.arguments?.getString("id").orEmpty()
                ClientDetailScreen(
                    clientId = id,
                    onBack = { nav.popBackStack() },
                    onEditWorkout = { type -> nav.navigate("workout/$id/${type.name}") },
                    onEditMeals = { type -> nav.navigate("meals/$id/${type.name}") },
                    onPlayVideo = { nav.navigate(ClientRoutes.video(it)) },
                    onOpenChat = { nav.navigate("chat/$id") },
                )
            }
            composable("chat/{id}", listOf(navArgument("id") { type = NavType.StringType })) { e ->
                val id = e.arguments?.getString("id").orEmpty()
                val clientName = vm.clients.collectAsStateWithLifecycle().value.firstOrNull { it.uid == id }?.name ?: "Klijent"
                ChatScreen(
                    me = trainer, clientId = id, clientName = clientName, trainerId = trainer.uid,
                    otherName = clientName, onBack = { nav.popBackStack() },
                )
            }
            composable(
                "workout/{id}/{type}",
                listOf(navArgument("id") { type = NavType.StringType }, navArgument("type") { type = NavType.StringType }),
            ) { e ->
                WorkoutEditorScreen(
                    trainer, e.arguments?.getString("id").orEmpty(),
                    PlanType.valueOf(e.arguments?.getString("type") ?: PlanType.WEEKLY.name),
                    onDone = { nav.popBackStack() },
                )
            }
            composable(
                "meals/{id}/{type}",
                listOf(navArgument("id") { type = NavType.StringType }, navArgument("type") { type = NavType.StringType }),
            ) { e ->
                MealEditorScreen(
                    trainer, e.arguments?.getString("id").orEmpty(),
                    PlanType.valueOf(e.arguments?.getString("type") ?: PlanType.WEEKLY.name),
                    onDone = { nav.popBackStack() },
                )
            }
            composable(ClientRoutes.VIDEO, listOf(navArgument("url") { type = NavType.StringType; defaultValue = "" })) { e ->
                VideoPlayerScreen(e.arguments?.getString("url").orEmpty()) { nav.popBackStack() }
            }
        }
    }
}
