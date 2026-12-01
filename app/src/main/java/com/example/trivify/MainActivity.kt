package com.example.trivify

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.trivify.ui.Screen
import com.example.trivify.ui.game.GameScreen
import com.example.trivify.ui.game.GameViewModel
import com.example.trivify.ui.home.HomeScreen
import com.example.trivify.ui.home.HomeViewModel
import com.example.trivify.ui.leaderboard.LeaderboardScreen
import com.example.trivify.ui.leaderboard.LeaderboardViewModel
import com.example.trivify.ui.lobby.LobbyScreen
import com.example.trivify.ui.lobby.LobbyViewModel
import com.example.trivify.ui.theme.BackgroundNavy
import com.example.trivify.ui.theme.TrivifyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TrivifyTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BackgroundNavy
                ) {
                    TrivifyNavigation()
                }
            }
        }
    }
}

@Composable
fun TrivifyNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.HomeScreen.route
    ) {
        composable(route = Screen.HomeScreen.route) {
            val homeViewModel: HomeViewModel = hiltViewModel()
            HomeScreen(
                viewModel = homeViewModel,
                onNavigateToLobby = { roomCode, username, isHost ->
                    navController.navigate(
                        Screen.LobbyScreen.createRoute(roomCode, username, isHost)
                    )
                }
            )
        }

        composable(
            route = Screen.LobbyScreen.route,
            arguments = listOf(
                navArgument("roomCode") { type = NavType.StringType },
                navArgument("username") { type = NavType.StringType },
                navArgument("isHost") { type = NavType.BoolType }
            )
        ) {
            val lobbyViewModel: LobbyViewModel = hiltViewModel()
            LobbyScreen(
                viewModel = lobbyViewModel,
                onNavigateToGame = { roomCode, username ->
                    navController.navigate(
                        Screen.GameScreen.createRoute(roomCode, username)
                    )
                }
            )
        }

        composable(
            route = Screen.GameScreen.route,
            arguments = listOf(
                navArgument("roomCode") { type = NavType.StringType },
                navArgument("username") { type = NavType.StringType }
            )
        ) {
            val gameViewModel: GameViewModel = hiltViewModel()
            GameScreen(
                viewModel = gameViewModel,
                onNavigateToLeaderboard = { roomCode, username ->
                    navController.navigate(Screen.LeaderboardScreen.createRoute(roomCode, username)) {
                        // Pop GameScreen and LobbyScreen from the backstack
                        popUpTo(Screen.HomeScreen.route) {
                            inclusive = false
                        }
                    }
                }
            )
        }

        composable(
            route = Screen.LeaderboardScreen.route,
            arguments = listOf(
                navArgument("roomCode") { type = NavType.StringType },
                navArgument("username") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val roomCode = backStackEntry.arguments?.getString("roomCode") ?: ""
            val username = backStackEntry.arguments?.getString("username") ?: ""
            val leaderboardViewModel: LeaderboardViewModel = hiltViewModel()

            LeaderboardScreen(
                viewModel = leaderboardViewModel,
                onNavigateToLobby = {
                    navController.navigate(
                        Screen.LobbyScreen.createRoute(roomCode, username, false)
                    ) {
                        popUpTo(Screen.HomeScreen.route) {
                            inclusive = false
                        }
                    }
                },
                onNavigateToHome = {
                    navController.navigate(Screen.HomeScreen.route) {
                        popUpTo(0) {
                            inclusive = true
                        }
                    }
                }
            )
        }
    }
}