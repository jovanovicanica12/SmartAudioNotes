package com.example.san.nav

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.san.SmartAudioNotesApp
import com.example.san.ui.common.RecordVmFactory
import com.example.san.ui.detail.NoteDetailScreen
import com.example.san.ui.home.HomeScreen
import com.example.san.ui.record.RecordScreen
import com.example.san.ui.record.RecordViewModel

object Routes {
    const val HOME = "pocetna"
    const val RECORD = "snimanje"
    const val DETAIL = "detalji/{id}"
    fun detail(id: Long) = "detalji/$id"
}

@Composable
fun NavGraph() {
    val nav = rememberNavController()

    NavHost(navController = nav, startDestination = Routes.HOME) {

        composable(Routes.HOME) {
            HomeScreen(
                onRecord = { nav.navigate(Routes.RECORD) },
                onOpenNote = { id -> nav.navigate(Routes.detail(id)) }
            )
        }

        composable(Routes.RECORD) {
            val ctx = LocalContext.current
            val app = ctx.applicationContext as SmartAudioNotesApp

            val recordVm: RecordViewModel = viewModel(
                factory = RecordVmFactory(app)
            )

            RecordScreen(
                onBack = { nav.popBackStack() },
                onSaved = { createdId ->
                    nav.popBackStack()
                },
                vm = recordVm
            )
        }

        composable(
            Routes.DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { backStack ->
            val id = backStack.arguments?.getLong("id") ?: 0L
            NoteDetailScreen(noteId = id, onBack = { nav.popBackStack() })
        }
    }
}