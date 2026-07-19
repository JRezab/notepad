package cz.skeleton.notepad.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cz.skeleton.notepad.data.NEW_NOTE_ID

@Composable
fun AppNav() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "home") {
        composable("home") {
            HomeScreen(nav = nav, isPrivate = false)
        }
        composable("private") {
            HomeScreen(nav = nav, isPrivate = true)
        }
        composable(
            route = "edit?id={id}&private={private}",
            arguments = listOf(
                navArgument("id") {
                    type = NavType.LongType
                    defaultValue = NEW_NOTE_ID
                },
                navArgument("private") {
                    type = NavType.BoolType
                    defaultValue = false
                },
            ),
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: NEW_NOTE_ID
            val isPrivate = entry.arguments?.getBoolean("private") ?: false
            EditorScreen(nav = nav, noteId = id, isPrivate = isPrivate)
        }
    }
}
