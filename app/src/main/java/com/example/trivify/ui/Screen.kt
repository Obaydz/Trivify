package com.example.trivify.ui

import android.net.Uri

sealed class Screen(val route: String) {
    data object HomeScreen : Screen("home_screen")

    data object LobbyScreen : Screen("lobby_screen/{roomCode}/{username}/{isHost}") {
        fun createRoute(roomCode: String, username: String, isHost: Boolean): String {
            val encodedUsername = Uri.encode(username)
            return "lobby_screen/$roomCode/$encodedUsername/$isHost"
        }
    }

    data object GameScreen : Screen("game_screen/{roomCode}/{username}") {
        fun createRoute(roomCode: String, username: String): String {
            val encodedUsername = Uri.encode(username)
            return "game_screen/$roomCode/$encodedUsername"
        }
    }

    data object LeaderboardScreen : Screen("leaderboard_screen/{roomCode}/{username}") {
        fun createRoute(roomCode: String, username: String): String {
            val encodedUsername = Uri.encode(username)
            return "leaderboard_screen/$roomCode/$encodedUsername"
        }
    }
}
