package com.chesssolver.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesssolver.app.R
import com.chesssolver.app.analysis.AnalysisResult
import com.chesssolver.app.analysis.CandidateMove
import com.chesssolver.app.analysis.MoveExplainer
import com.chesssolver.app.analysis.evalText
import com.chesssolver.app.chess.Color as ChessColor
import com.chesssolver.app.chess.PositionStatus
import com.chesssolver.app.chess.squareName
import com.chesssolver.app.data.AppSettings
import com.chesssolver.app.ui.AnalysisUiState
import com.chesssolver.app.ui.ChessViewModel
import com.chesssolver.app.ui.components.ChessBoard
import com.chesssolver.app.ui.components.EvalBar
import com.chesssolver.app.ui.components.EvalPill
import com.chesssolver.app.ui.components.ExplanationList
import com.chesssolver.app.ui.components.MoveHistory
import com.chesssolver.app.ui.components.PromotionDialog
import com.chesssolver.app.ui.components.SectionCard
import com.chesssolver.app.ui.components.TurnStatusLine
import com.chesssolver.app.ui.theme.BoardTheme
import java.util.Locale

@Composable
fun AnalysisScreen(viewModel: ChessViewModel, settings: AppSettings) {
    val board = viewModel.analysisBoard
    val state = viewModel.analysisState
    val boardTheme = BoardTheme.fromKey(settings.boardTheme)
    var fenText by rememberSaveable { mutableStateOf(board.position.toFen()) }
    val currentFen = board.position.toFen()
    LaunchedEffect(currentFen) { fenText = currentFen }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(text = stringResource(R.string.analysis_title), style = MaterialTheme.typography.headlineMedium)
        }

        item {
            val result = (state as? AnalysisUiState.Done)?.result
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EvalBar(
                    centipawns = result?.centipawns,
                    mateIn = result?.mateIn,
                    modifier = Modifier.weight(1f)
                )
                EvalPill(
                    centipawns = result?.centipawns,
                    mateIn = result?.mateIn,
                    pov = ChessColor.WHITE
                )
            }
            Spacer(Modifier.size(6.dp))
            TurnStatusLine(status = board.status, sideToMove = board.position.sideToMove)
            if (board.lastMove != null) {
                Text(
                    text = stringResource(
                        R.string.last_move_label,
                        board.game.sans.getOrNull(board.game.cursor - 1) ?: "",
                        squareName(board.lastMove!!.from),
                        squareName(board.lastMove!!.to)
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
        }

        item {
            ChessBoard(
                position = board.position,
                orientationWhite = board.orientationWhite,
                selectedSquare = board.selected,
                legalMoves = board.selectedMoves,
                lastMove = if (settings.highlightLastMove) board.lastMove else null,
                checkSquare = board.checkSquare,
                boardTheme = boardTheme,
                showCoordinates = settings.showCoordinates,
                showHints = settings.showHints,
                onSquareClick = viewModel::onAnalysisClick
            )
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = viewModel::undoAnalysis, enabled = board.game.canUndo) {
                    Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = stringResource(R.string.action_undo))
                }
                IconButton(onClick = viewModel::redoAnalysis, enabled = board.game.canRedo) {
                    Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = stringResource(R.string.action_redo))
                }
                IconButton(onClick = viewModel::flipAnalysis) {
                    Icon(Icons.Outlined.SwapVert, contentDescription = stringResource(R.string.action_flip))
                }
                Spacer(Modifier.weight(1f))
                if (state is AnalysisUiState.Running) {
                    OutlinedButton(onClick = viewModel::stopAnalysis) {
                        Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_stop))
                    }
                } else {
                    Button(onClick = viewModel::analysePosition) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_analyse))
                    }
                }
            }
        }

        item {
            AnalysisStatusCard(
                state = state,
                onPlayBest = viewModel::playBestMove,
                canPlayBest = state is AnalysisUiState.Done &&
                    state.result.bestMove != null &&
                    state.result.status != PositionStatus.CHECKMATE &&
                    state.result.status != PositionStatus.STALEMATE
            )
        }

        if (state is AnalysisUiState.Done) {
            val result = state.result
            item {
                CandidateMovesCard(
                    result = result,
                    pov = board.position.sideToMove,
                    onCandidate = viewModel::playCandidate
                )
            }
            item {
                SectionCard(title = stringResource(R.string.analysis_facts_title)) {
                    ExplanationList(MoveExplainer.describePosition(result))
                }
            }
        }

        item {
            SectionCard(title = stringResource(R.string.analysis_position_tools)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = viewModel::useBoardGameForAnalysis,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.use_board_game), fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = viewModel::newAnalysisGame,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.action_new_game), fontSize = 12.sp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fenText,
                        onValueChange = { fenText = it },
                        label = { Text(stringResource(R.string.fen_label)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { viewModel.loadAnalysisFen(fenText) }) {
                        Text(stringResource(R.string.action_load))
                    }
                }
            }
        }

        if (board.game.moves.isNotEmpty()) {
            item {
                SectionCard(title = stringResource(R.string.move_history_title)) {
                    MoveHistory(
                        game = board.game,
                        onSelect = viewModel::jumpAnalysis,
                        modifier = Modifier.heightIn(max = 220.dp)
                    )
                }
            }
        }
    }

    val pending = board.pendingPromotion
    if (pending != null) {
        PromotionDialog(
            color = pending.color,
            onPick = viewModel::onAnalysisPromotion,
            onDismiss = viewModel::cancelAnalysisPromotion
        )
    }
}

@Composable
private fun AnalysisStatusCard(
    state: AnalysisUiState,
    onPlayBest: () -> Unit,
    canPlayBest: Boolean
) {
    SectionCard(title = stringResource(R.string.analysis_engine_title)) {
        when (state) {
            AnalysisUiState.Idle -> {
                Text(
                    text = stringResource(R.string.analysis_idle_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            AnalysisUiState.Running -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(
                        text = stringResource(R.string.analysis_running),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            is AnalysisUiState.Error -> {
                Text(
                    text = stringResource(state.messageRes),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            is AnalysisUiState.Done -> {
                val result = state.result
                val seconds = String.format(Locale.US, "%.2f", result.timeMs / 1000.0)
                Text(
                    text = stringResource(R.string.analysis_info, result.depth, result.nodes, seconds),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (result.truncatedByTime) {
                    Text(
                        text = stringResource(R.string.analysis_truncated),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                result.opening?.let { opening ->
                    Text(
                        text = stringResource(R.string.analysis_opening, opening.name, opening.eco),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                when (result.status) {
                    PositionStatus.CHECKMATE -> Text(
                        text = stringResource(R.string.analysis_checkmate),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                    PositionStatus.STALEMATE -> Text(
                        text = stringResource(R.string.analysis_stalemate),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    else -> {
                        result.bestSan?.let { bestSan ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(R.string.analysis_best_move, bestSan),
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                EvalPill(centipawns = result.centipawns, mateIn = result.mateIn, pov = ChessColor.WHITE)
                            }
                        }
                        if (result.principalVariation.isNotEmpty()) {
                            Text(
                                text = stringResource(
                                    R.string.analysis_line,
                                    result.principalVariation.joinToString(" ")
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.analysis_eval_white,
                                evalText(result.centipawns, result.mateIn, ChessColor.WHITE)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (canPlayBest) {
                    Button(onClick = onPlayBest) {
                        Text(stringResource(R.string.analysis_play_best))
                    }
                }
            }
        }
    }
}

@Composable
private fun CandidateMovesCard(
    result: AnalysisResult,
    pov: ChessColor,
    onCandidate: (Int) -> Unit
) {
    SectionCard(title = stringResource(R.string.analysis_candidates_title)) {
        if (result.candidates.isEmpty()) {
            Text(
                text = stringResource(R.string.analysis_no_candidates),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                result.candidates.forEachIndexed { index, candidate ->
                    CandidateRow(
                        rank = index,
                        candidate = candidate,
                        pov = pov,
                        onClick = { onCandidate(index) }
                    )
                }
            }
            Text(
                text = stringResource(R.string.analysis_candidates_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun CandidateRow(
    rank: Int,
    candidate: CandidateMove,
    pov: ChessColor,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${rank + 1}.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    modifier = Modifier.width(22.dp)
                )
                Text(
                    text = candidate.san,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f)
                )
                EvalPill(centipawns = candidate.centipawns, mateIn = candidate.mateIn, pov = pov)
            }
            if (candidate.lineSan.isNotEmpty()) {
                Text(
                    text = candidate.lineSan.joinToString(" "),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 30.dp)
                )
            }
        }
    }
}
