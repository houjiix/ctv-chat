package com.chesssolver.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesssolver.app.R
import com.chesssolver.app.analysis.LocalEngine
import com.chesssolver.app.data.AppSettings
import com.chesssolver.app.ui.ChessViewModel
import com.chesssolver.app.ui.components.BoardThemeSwatch
import com.chesssolver.app.ui.components.ChoiceChips
import com.chesssolver.app.ui.components.PreferenceSwitch
import com.chesssolver.app.ui.components.SectionCard
import com.chesssolver.app.ui.theme.BoardTheme

@Composable
fun SettingsScreen(viewModel: ChessViewModel, settings: AppSettings) {
    val savedGames by viewModel.savedGames.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(text = stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)
        }

        item {
            SectionCard(title = stringResource(R.string.settings_appearance)) {
                Text(text = stringResource(R.string.settings_theme), style = MaterialTheme.typography.bodyMedium)
                ChoiceChips(
                    options = listOf(
                        "system" to stringResource(R.string.theme_system),
                        "dark" to stringResource(R.string.theme_dark),
                        "light" to stringResource(R.string.theme_light)
                    ),
                    selected = settings.theme,
                    onSelect = viewModel::setTheme
                )
                Text(text = stringResource(R.string.settings_board_theme), style = MaterialTheme.typography.bodyMedium)
                ChoiceChips(
                    options = BoardTheme.entries.map { it.key to stringResource(it.labelRes) },
                    selected = settings.boardTheme,
                    onSelect = viewModel::setBoardTheme
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    BoardTheme.entries.forEach { theme ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            BoardThemeSwatch(theme)
                            Text(
                                text = stringResource(theme.labelRes),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                PreferenceSwitch(
                    label = stringResource(R.string.settings_show_hints),
                    checked = settings.showHints,
                    onChange = viewModel::setShowHints
                )
                PreferenceSwitch(
                    label = stringResource(R.string.settings_highlight_last),
                    checked = settings.highlightLastMove,
                    onChange = viewModel::setHighlightLastMove
                )
                PreferenceSwitch(
                    label = stringResource(R.string.settings_show_coordinates),
                    checked = settings.showCoordinates,
                    onChange = viewModel::setShowCoordinates
                )
                PreferenceSwitch(
                    label = stringResource(R.string.settings_reduced_motion),
                    checked = settings.reducedMotion,
                    onChange = viewModel::setReducedMotion
                )
            }
        }

        item {
            SectionCard(title = stringResource(R.string.settings_engine)) {
                Text(text = stringResource(R.string.settings_depth), style = MaterialTheme.typography.bodyMedium)
                ChoiceChips(
                    options = listOf(
                        "2" to stringResource(R.string.depth_fast),
                        "3" to stringResource(R.string.depth_balanced),
                        "4" to stringResource(R.string.depth_deep)
                    ),
                    selected = settings.engineDepth.toString(),
                    onSelect = { value -> value.toIntOrNull()?.let(viewModel::setEngineDepth) }
                )
                Text(text = stringResource(R.string.settings_time), style = MaterialTheme.typography.bodyMedium)
                ChoiceChips(
                    options = listOf(
                        "1000" to stringResource(R.string.time_1s),
                        "2000" to stringResource(R.string.time_2s),
                        "4000" to stringResource(R.string.time_4s)
                    ),
                    selected = settings.engineTimeMs.toString(),
                    onSelect = { value -> value.toLongOrNull()?.let(viewModel::setEngineTimeMs) }
                )
                Text(
                    text = stringResource(R.string.settings_engine_note),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        item {
            SectionCard(title = stringResource(R.string.settings_language)) {
                ChoiceChips(
                    options = listOf(
                        "auto" to stringResource(R.string.automatic),
                        "en" to stringResource(R.string.english),
                        "fr" to stringResource(R.string.french),
                        "ar" to stringResource(R.string.arabic)
                    ),
                    selected = settings.language,
                    onSelect = viewModel::setLanguage
                )
                Text(
                    text = stringResource(R.string.settings_language_note),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
        }

        item {
            SectionCard(title = stringResource(R.string.settings_data)) {
                Text(
                    text = stringResource(R.string.settings_saved_count, savedGames.size),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = stringResource(R.string.settings_data_note),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
        }

        item {
            SectionCard(title = stringResource(R.string.about)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.about_version, "1.0.0"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.app_subtitle),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = stringResource(
                            R.string.about_engine,
                            LocalEngine.info.name,
                            LocalEngine.info.version
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = stringResource(R.string.about_external_engine),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = stringResource(R.string.about_creator),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = stringResource(R.string.about_license),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}
