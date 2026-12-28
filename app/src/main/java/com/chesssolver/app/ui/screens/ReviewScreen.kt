package com.chesssolver.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesssolver.app.R
import com.chesssolver.app.analysis.GameReview
import com.chesssolver.app.analysis.GameReviewer
import com.chesssolver.app.analysis.MoveQuality
import com.chesssolver.app.analysis.MoveReview
import com.chesssolver.app.analysis.PlayerSummary
import com.chesssolver.app.chess.Color as ChessColor
import com.chesssolver.app.data.AppSettings
import com.chesssolver.app.ui.ChessViewModel
import com.chesssolver.app.ui.ReviewUiState
import com.chesssolver.app.ui.components.ChessBoard
import com.chesssolver.app.ui.components.ExplanationList
import com.chesssolver.app.ui.components.QualityBadge
import com.chesssolver.app.ui.components.QualityCount
import com.chesssolver.app.ui.components.SectionCard
import com.chesssolver.app.ui.theme.BoardTheme

@Composable
fun ReviewScreen(viewModel: ChessViewModel, settings: AppSettings) {
    val state = viewModel.reviewState
    val board = viewModel.reviewBoard
    val boardTheme = BoardTheme.fromKey(settings.boardTheme)
    var selectedPly by rememberSaveable { mutableStateOf(-1) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = stringResource(R.string.review_title), style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = stringResource(R.string.review_subtitle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        item {
            SectionCard(title = stringResource(R.string.review_pgn_title)) {
                OutlinedTextField(
                    value = viewModel.reviewPgn,
                    onValueChange = viewModel::updateReviewPgn,
                    label = { Text(stringResource(R.string.pgn_label)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 110.dp, max = 180.dp),
                    maxLines = 8
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = viewModel::useBoardGameForReview,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.use_board_game), fontSize = 12.sp)
                    }
                    if (state is ReviewUiState.Running) {
                        OutlinedButton(
                            onClick = viewModel::cancelReview,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.action_cancel), fontSize = 12.sp)
                        }
                    } else {
                        Button(
                            onClick = {
                                selectedPly = -1
                                viewModel.startReview()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.review_start), fontSize = 12.sp)
                        }
                    }
                }
                Text(
                    text = stringResource(
                        R.string.review_engine_note,
                        GameReviewer.REVIEW_DEPTH,
                        GameReviewer.REVIEW_TIME_MS
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
        }

        when (state) {
            ReviewUiState.Idle -> {
                item {
                    Text(
                        text = stringResource(R.string.review_idle_hint),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            is ReviewUiState.Running -> {
                item {
                    SectionCard(title = stringResource(R.string.review_running_title)) {
                        val fraction = if (state.total > 0) state.done.toFloat() / state.total else 0f
                        LinearProgressIndicator(
                            progress = { fraction.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = stringResource(R.string.review_running, state.done, state.total),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            is ReviewUiState.Error -> {
                item {
                    Text(
                        text = stringResource(state.messageRes),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            is ReviewUiState.Done -> {
                val review = state.review
                item {
                    ChessBoard(
                        position = board.position,
                        orientationWhite = board.orientationWhite,
                        selectedSquare = null,
                        legalMoves = emptyList(),
                        lastMove = if (settings.highlightLastMove) board.lastMove else null,
                        checkSquare = board.checkSquare,
                        boardTheme = boardTheme,
                        showCoordinates = settings.showCoordinates,
                        showHints = false,
                        onSquareClick = {}
                    )
                    Text(
                        text = stringResource(R.string.review_board_hint),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                item {
                    ReviewSummaryCard(review)
                }
                if (review.isPartial) {
                    item {
                        Text(
                            text = stringResource(R.string.review_partial, review.reviewedPlies, review.totalPlies),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                if (review.moves.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.review_no_game),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    itemsIndexed(review.moves, key = { _, item -> item.ply }) { _, move ->
                        MoveReviewRow(
                            review = move,
                            selected = selectedPly == move.ply,
                            onClick = {
                                selectedPly = if (selectedPly == move.ply) -1 else move.ply
                                viewModel.selectReviewPly(move.ply)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewSummaryCard(review: GameReview) {
    SectionCard(title = stringResource(R.string.review_summary_title)) {
        review.opening?.let { opening ->
            Text(
                text = stringResource(R.string.analysis_opening, opening.name, opening.eco),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = stringResource(R.string.review_final_eval, review.finalEvalText),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        PlayerSummaryBlock(review.white)
        PlayerSummaryBlock(review.black)
        Text(
            text = stringResource(R.string.review_accuracy_note),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun PlayerSummaryBlock(summary: PlayerSummary) {
    val name = stringResource(
        if (summary.color == ChessColor.WHITE) R.string.side_white else R.string.side_black
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(
                text = if (summary.moves > 0) {
                    stringResource(R.string.review_accuracy, summary.accuracy)
                } else {
                    stringResource(R.string.review_no_moves_for_side)
                },
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            QualityCount(MoveQuality.BEST, summary.best)
            QualityCount(MoveQuality.GOOD, summary.good)
            QualityCount(MoveQuality.INACCURACY, summary.inaccuracies)
            QualityCount(MoveQuality.MISTAKE, summary.mistakes)
            QualityCount(MoveQuality.BLUNDER, summary.blunders)
        }
    }
}

@Composable
private fun MoveReviewRow(review: MoveReview, selected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.surfaceVariant
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${review.moveNumber}. ${review.playedSan}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f)
                )
                QualityBadge(review.quality)
            }
            Text(
                text = stringResource(R.string.review_eval_change, review.evalBeforeText, review.evalAfterText),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
            if (review.quality != MoveQuality.BEST && review.bestSan != null) {
                Text(
                    text = stringResource(R.string.review_best_was, review.bestSan),
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (selected) {
                if (review.bestLineSan.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.review_best_line, review.bestLineSan.joinToString(" ")),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
                ExplanationList(review.facts)
            }
        }
    }
}
