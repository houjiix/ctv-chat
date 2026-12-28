package com.chesssolver.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesssolver.app.R
import com.chesssolver.app.analysis.LocalEngine
import com.chesssolver.app.analysis.TRAINING_POSITIONS
import com.chesssolver.app.analysis.TrainingPosition
import com.chesssolver.app.chess.Position
import com.chesssolver.app.data.AppSettings
import com.chesssolver.app.data.SavedGameEntity
import com.chesssolver.app.ui.ChessViewModel
import com.chesssolver.app.ui.Destination
import com.chesssolver.app.ui.components.SectionCard
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    viewModel: ChessViewModel,
    settings: AppSettings,
    onNavigate: (Destination) -> Unit
) {
    val savedGames by viewModel.savedGames.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            BrandHeader()
        }
        item {
            IntroCard(
                onAnalyseStart = {
                    viewModel.loadPositionForAnalysis(Position.START_FEN)
                    onNavigate(Destination.ANALYSIS)
                },
                onOpenBoard = { onNavigate(Destination.BOARD) }
            )
        }
        item {
            EngineStatusCard()
        }
        item {
            Text(
                text = stringResource(R.string.home_training_title),
                style = MaterialTheme.typography.titleLarge
            )
        }
        items(TRAINING_POSITIONS, key = { it.id }) { position ->
            TrainingCard(
                position = position,
                onPractise = {
                    if (viewModel.playTrainingPosition(position)) onNavigate(Destination.BOARD)
                },
                onAnalyse = {
                    viewModel.loadPositionForAnalysis(position.fen)
                    onNavigate(Destination.ANALYSIS)
                }
            )
        }
        item {
            Text(
                text = stringResource(R.string.home_saved_title),
                style = MaterialTheme.typography.titleLarge
            )
        }
        if (savedGames.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.home_saved_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            items(savedGames, key = { it.id }) { saved ->
                SavedGameCard(
                    saved = saved,
                    onOpen = {
                        if (viewModel.loadSavedGame(saved)) onNavigate(Destination.BOARD)
                    },
                    onAnalyse = {
                        if (viewModel.loadSavedGame(saved, forAnalysis = true)) {
                            onNavigate(Destination.ANALYSIS)
                        }
                    },
                    onDelete = { viewModel.deleteSavedGame(saved.id) }
                )
            }
        }
        item {
            Text(
                text = stringResource(R.string.about_version, "1.0.0"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun BrandHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "\u265F",
                fontSize = 30.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = stringResource(R.string.app_subtitle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun IntroCard(
    onAnalyseStart: () -> Unit,
    onOpenBoard: () -> Unit
) {
    SectionCard(title = stringResource(R.string.home_intro_title)) {
        Text(
            text = stringResource(R.string.home_intro_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onAnalyseStart, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.home_analyse_start))
            }
            OutlinedButton(onClick = onOpenBoard, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.home_open_board))
            }
        }
    }
}

@Composable
private fun EngineStatusCard() {
    SectionCard(title = stringResource(R.string.home_engine_title)) {
        EngineRow(
            name = "${LocalEngine.info.name} ${LocalEngine.info.version}",
            status = stringResource(R.string.engine_local_status),
            available = true
        )
        EngineRow(
            name = stringResource(R.string.engine_external_name),
            status = stringResource(R.string.engine_external_status),
            available = false
        )
        Text(
            text = stringResource(R.string.engine_disclaimer),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EngineRow(name: String, status: String, available: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(
                    if (available) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.outline
                )
        )
        Column(Modifier.weight(1f)) {
            Text(text = name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = status,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
    }
}

private fun trainingTitleRes(id: String): Int = when (id) {
    "back_rank_mate" -> R.string.training_backrank_title
    "scholar_mate" -> R.string.training_scholar_title
    "smothered_mate" -> R.string.training_smothered_title
    "knight_fork" -> R.string.training_fork_title
    else -> R.string.training_generic_title
}

private fun trainingDescriptionRes(id: String): Int = when (id) {
    "back_rank_mate" -> R.string.training_backrank_desc
    "scholar_mate" -> R.string.training_scholar_desc
    "smothered_mate" -> R.string.training_smothered_desc
    "knight_fork" -> R.string.training_fork_desc
    else -> R.string.training_generic_desc
}

@Composable
private fun TrainingCard(
    position: TrainingPosition,
    onPractise: () -> Unit,
    onAnalyse: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(trainingTitleRes(position.id)),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(R.string.training_find_solution),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = stringResource(trainingDescriptionRes(position.id)),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPractise) { Text(stringResource(R.string.training_practise)) }
                TextButton(onClick = onAnalyse) { Text(stringResource(R.string.training_analyse)) }
            }
        }
    }
}

private val savedGameDateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

@Composable
private fun SavedGameCard(
    saved: SavedGameEntity,
    onOpen: () -> Unit,
    onAnalyse: () -> Unit,
    onDelete: () -> Unit
) {
    val dateText = remember(saved.savedAt) {
        savedGameDateFormat.format(Instant.ofEpochMilli(saved.savedAt).atZone(ZoneId.systemDefault()))
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(text = saved.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(R.string.home_saved_date, dateText),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.home_saved_delete)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onOpen) { Text(stringResource(R.string.home_saved_open)) }
                TextButton(onClick = onAnalyse) { Text(stringResource(R.string.home_saved_analyse)) }
            }
        }
    }
}

