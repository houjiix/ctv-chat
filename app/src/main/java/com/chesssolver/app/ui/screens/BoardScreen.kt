package com.chesssolver.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesssolver.app.R
import com.chesssolver.app.chess.Pgn
import com.chesssolver.app.data.AppSettings
import com.chesssolver.app.ui.ChessViewModel
import com.chesssolver.app.ui.components.ChessBoard
import com.chesssolver.app.ui.components.MoveHistory
import com.chesssolver.app.ui.components.PromotionDialog
import com.chesssolver.app.ui.components.SectionCard
import com.chesssolver.app.ui.components.TurnStatusLine
import com.chesssolver.app.ui.theme.BoardTheme

private enum class PgnDialog { NONE, IMPORT, EXPORT }

@Composable
fun BoardScreen(viewModel: ChessViewModel, settings: AppSettings) {
    val board = viewModel.board
    val boardTheme = BoardTheme.fromKey(settings.boardTheme)
    val clipboard = LocalClipboardManager.current

    var fenText by rememberSaveable { mutableStateOf(board.position.toFen()) }
    val currentFen = board.position.toFen()
    LaunchedEffect(currentFen) { fenText = currentFen }

    var dialog by remember { mutableStateOf(PgnDialog.NONE) }
    var pgnInput by rememberSaveable { mutableStateOf("") }
    var exportedPgn by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(text = stringResource(R.string.board_title), style = MaterialTheme.typography.headlineMedium)
        }
        item {
            TurnStatusLine(status = board.status, sideToMove = board.position.sideToMove)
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
                onSquareClick = viewModel::onBoardClick
            )
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = viewModel::undoBoard, enabled = board.game.canUndo) {
                    Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = stringResource(R.string.action_undo))
                }
                IconButton(onClick = viewModel::redoBoard, enabled = board.game.canRedo) {
                    Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = stringResource(R.string.action_redo))
                }
                IconButton(onClick = viewModel::flipBoard) {
                    Icon(Icons.Outlined.SwapVert, contentDescription = stringResource(R.string.action_flip))
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = viewModel::saveBoardGame) {
                    Icon(Icons.Outlined.Save, contentDescription = stringResource(R.string.action_save_game))
                }
                IconButton(onClick = viewModel::newBoardGame) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.action_new_game))
                }
            }
        }
        item {
            SectionCard(title = stringResource(R.string.position_setup_title)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fenText,
                        onValueChange = { fenText = it },
                        label = { Text(stringResource(R.string.fen_label)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { viewModel.loadBoardFen(fenText) }) {
                        Text(stringResource(R.string.action_load))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { clipboard.setText(AnnotatedString(currentFen)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.action_copy_fen), fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            pgnInput = ""
                            dialog = PgnDialog.IMPORT
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.action_import_pgn), fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            exportedPgn = Pgn.export(board.game)
                            dialog = PgnDialog.EXPORT
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.action_export_pgn), fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            SectionCard(title = stringResource(R.string.move_history_title)) {
                MoveHistory(
                    game = board.game,
                    onSelect = viewModel::jumpBoard,
                    modifier = Modifier.heightIn(max = 220.dp)
                )
            }
        }
    }

    val pending = board.pendingPromotion
    if (pending != null) {
        PromotionDialog(
            color = pending.color,
            onPick = viewModel::onBoardPromotion,
            onDismiss = viewModel::cancelBoardPromotion
        )
    }

    when (dialog) {
        PgnDialog.IMPORT -> {
            AlertDialog(
                onDismissRequest = { dialog = PgnDialog.NONE },
                title = { Text(stringResource(R.string.pgn_import_title)) },
                text = {
                    OutlinedTextField(
                        value = pgnInput,
                        onValueChange = { pgnInput = it },
                        label = { Text(stringResource(R.string.pgn_label)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        maxLines = 10
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        if (viewModel.importBoardPgn(pgnInput)) dialog = PgnDialog.NONE
                    }) {
                        Text(stringResource(R.string.action_import))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { dialog = PgnDialog.NONE }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }
        PgnDialog.EXPORT -> {
            AlertDialog(
                onDismissRequest = { dialog = PgnDialog.NONE },
                title = { Text(stringResource(R.string.pgn_export_title)) },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = exportedPgn,
                            fontSize = 12.sp,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        clipboard.setText(AnnotatedString(exportedPgn))
                        dialog = PgnDialog.NONE
                    }) {
                        Text(stringResource(R.string.action_copy_pgn))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { dialog = PgnDialog.NONE }) {
                        Text(stringResource(R.string.close))
                    }
                }
            )
        }
        PgnDialog.NONE -> Unit
    }
}
