package com.chesssolver.app.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chesssolver.app.R
import com.chesssolver.app.ui.screens.AnalysisScreen
import com.chesssolver.app.ui.screens.BoardScreen
import com.chesssolver.app.ui.screens.HomeScreen
import com.chesssolver.app.ui.screens.ReviewScreen
import com.chesssolver.app.ui.screens.SettingsScreen
import com.chesssolver.app.ui.theme.ChessSolverTheme

enum class Destination(val labelRes: Int, val icon: ImageVector) {
    HOME(R.string.nav_home, Icons.Outlined.Home),
    ANALYSIS(R.string.nav_analysis, Icons.Outlined.QueryStats),
    BOARD(R.string.nav_board, Icons.Outlined.GridOn),
    REVIEW(R.string.nav_review, Icons.Outlined.HistoryEdu),
    SETTINGS(R.string.nav_settings, Icons.Outlined.Settings)
}

@Composable
fun ChessSolverApp(viewModel: ChessViewModel = viewModel()) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    var destination by rememberSaveable { mutableStateOf(Destination.HOME) }

    val notice = viewModel.noticeRes
    LaunchedEffect(notice) {
        if (notice != null) {
            Toast.makeText(context, context.getString(notice), Toast.LENGTH_SHORT).show()
            viewModel.clearNotice()
        }
    }

    ChessSolverTheme(theme = settings.theme, reducedMotion = settings.reducedMotion) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                NavigationBar {
                    Destination.entries.forEach { item ->
                        NavigationBarItem(
                            selected = destination == item,
                            onClick = { destination = item },
                            icon = { Icon(item.icon, contentDescription = stringResource(item.labelRes)) },
                            label = { Text(stringResource(item.labelRes), maxLines = 1) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                when (destination) {
                    Destination.HOME -> HomeScreen(
                        viewModel = viewModel,
                        settings = settings,
                        onNavigate = { destination = it }
                    )
                    Destination.ANALYSIS -> AnalysisScreen(viewModel = viewModel, settings = settings)
                    Destination.BOARD -> BoardScreen(viewModel = viewModel, settings = settings)
                    Destination.REVIEW -> ReviewScreen(viewModel = viewModel, settings = settings)
                    Destination.SETTINGS -> SettingsScreen(viewModel = viewModel, settings = settings)
                }
            }
        }
    }
}
