package com.chesssolver.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesssolver.app.R
import com.chesssolver.app.chess.Color as ChessColor
import com.chesssolver.app.chess.FILES
import com.chesssolver.app.chess.Move
import com.chesssolver.app.chess.Piece
import com.chesssolver.app.chess.PieceType
import com.chesssolver.app.chess.Position
import com.chesssolver.app.ui.theme.BoardTheme

/** Solid chess glyph for a piece type. Both colours use the solid range. */
fun pieceGlyph(type: PieceType): String = when (type) {
    PieceType.KING -> "\u265A"
    PieceType.QUEEN -> "\u265B"
    PieceType.ROOK -> "\u265C"
    PieceType.BISHOP -> "\u265D"
    PieceType.KNIGHT -> "\u265E"
    PieceType.PAWN -> "\u265F"
}

@Composable
fun PieceView(piece: Piece, fontSize: TextUnit, modifier: Modifier = Modifier) {
    val isWhite = piece.color == ChessColor.WHITE
    val fill = if (isWhite) Color(0xFFFAF6EC) else Color(0xFF1F1D1A)
    val shadowColor = if (isWhite) Color(0xAA0B0B0B) else Color(0x88F2EEE6)
    Text(
        text = pieceGlyph(piece.type),
        modifier = modifier,
        textAlign = TextAlign.Center,
        style = TextStyle(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Normal,
            fontSize = fontSize,
            color = fill,
            shadow = Shadow(
                color = shadowColor,
                offset = Offset(1.6f, 1.6f),
                blurRadius = 1.2f
            )
        )
    )
}

/**
 * Interactive 8x8 chess board.
 *
 * The board shows the selected square, legal targets (dot for a quiet move,
 * ring for a capture), the last move and a check marker. Taps are reported
 * through [onSquareClick]; all move rules live in the chess package.
 */
@Composable
fun ChessBoard(
    position: Position,
    orientationWhite: Boolean,
    selectedSquare: Int?,
    legalMoves: List<Move>,
    lastMove: Move?,
    checkSquare: Int?,
    boardTheme: BoardTheme,
    showCoordinates: Boolean,
    showHints: Boolean,
    modifier: Modifier = Modifier,
    onSquareClick: (Int) -> Unit
) {
    val targetSquares = remember(legalMoves) { legalMoves.map { it.to }.toSet() }
    val captureSquares = remember(legalMoves, position) {
        legalMoves.filter { position.pieceAt(it.to) != null || it.isEnPassant }.map { it.to }.toSet()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
    ) {
        val cell: Dp = maxWidth / 8
        Column(Modifier.fillMaxSize()) {
            for (row in 0..7) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (col in 0..7) {
                        val file = if (orientationWhite) col else 7 - col
                        val rank = if (orientationWhite) 7 - row else row
                        val square = rank * 8 + file
                        val isLight = (file + rank) % 2 == 1
                        val squareColor = if (isLight) boardTheme.light else boardTheme.dark
                        val isLastMove = lastMove != null && (lastMove.from == square || lastMove.to == square)
                        val isSelected = selectedSquare == square
                        val showTarget = showHints && square in targetSquares
                        val isCaptureTarget = square in captureSquares
                        val interactionSource = remember { MutableInteractionSource() }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(squareColor)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) { onSquareClick(square) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isLastMove) {
                                Box(Modifier.fillMaxSize().background(Color(0x66F6D365)))
                            }
                            if (isSelected) {
                                Box(Modifier.fillMaxSize().background(Color(0x99F6D365)))
                            }
                            if (checkSquare == square) {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.radialGradient(
                                                listOf(Color(0xCCE53935), Color(0x00E53935))
                                            )
                                        )
                                )
                            }
                            if (showTarget && isCaptureTarget) {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .padding(cell * 0.05f)
                                        .border(cell * 0.09f, Color(0x88000000), CircleShape)
                                )
                            } else if (showTarget) {
                                Box(
                                    Modifier
                                        .size(cell * 0.28f)
                                        .background(Color(0x66000000), CircleShape)
                                )
                            }

                            val piece = position.pieceAt(square)
                            if (piece != null) {
                                val fontSize = with(LocalDensity.current) { (cell * 0.8f).toSp() }
                                PieceView(piece = piece, fontSize = fontSize)
                            }

                            if (showCoordinates) {
                                val coordinateColor = if (isLight) {
                                    boardTheme.dark.copy(alpha = 0.9f)
                                } else {
                                    boardTheme.light.copy(alpha = 0.9f)
                                }
                                if (col == 0) {
                                    Text(
                                        text = (rank + 1).toString(),
                                        color = coordinateColor,
                                        fontSize = with(LocalDensity.current) { (cell * 0.2f).toSp() },
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(start = 2.dp, top = 1.dp)
                                    )
                                }
                                if (row == 7) {
                                    Text(
                                        text = FILES[file].toString(),
                                        color = coordinateColor,
                                        fontSize = with(LocalDensity.current) { (cell * 0.2f).toSp() },
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 2.dp, bottom = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PromotionDialog(
    color: ChessColor,
    onPick: (PieceType) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.choose_promotion)) },
        text = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach { type ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(4.dp)
                            .clickable { onPick(type) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        PieceView(piece = Piece(color, type), fontSize = 38.sp)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
