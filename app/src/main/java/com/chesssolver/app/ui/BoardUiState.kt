package com.chesssolver.app.ui

import com.chesssolver.app.chess.Color
import com.chesssolver.app.chess.GameState
import com.chesssolver.app.chess.Move
import com.chesssolver.app.chess.MoveGenerator
import com.chesssolver.app.chess.PieceType
import com.chesssolver.app.chess.Position
import com.chesssolver.app.chess.PositionStatus
import com.chesssolver.app.chess.status

data class PendingPromotion(val from: Int, val to: Int, val color: Color)

/**
 * Presentation state of one interactive board: the game, the selected square,
 * a pending promotion choice and the board orientation.
 */
data class BoardUiState(
    val game: GameState = GameState.initial(),
    val selected: Int? = null,
    val pendingPromotion: PendingPromotion? = null,
    val orientationWhite: Boolean = true
) {
    val position: Position get() = game.currentPosition

    val legalMoves: List<Move> get() = MoveGenerator.legalMoves(position)

    val selectedMoves: List<Move>
        get() = selected?.let { from -> legalMoves.filter { it.from == from } } ?: emptyList()

    val lastMove: Move? get() = game.lastMove

    val checkSquare: Int?
        get() = if (position.status() == PositionStatus.CHECK || position.status() == PositionStatus.CHECKMATE) {
            position.kingSquare(position.sideToMove)
        } else {
            null
        }

    val status: PositionStatus get() = position.status()
}

/**
 * Pure board interaction logic. Tapping a piece selects it, tapping a legal
 * target plays the move, and promotion opens a choice.
 */
object BoardInteraction {

    fun tap(state: BoardUiState, square: Int): BoardUiState {
        if (state.pendingPromotion != null) return state
        val position = state.position
        val side = position.sideToMove
        val legal = state.legalMoves
        val selected = state.selected

        if (selected != null) {
            val candidates = legal.filter { it.from == selected && it.to == square }
            if (candidates.isNotEmpty()) {
                return if (candidates.size > 1 && candidates.any { it.promotion != null }) {
                    state.copy(pendingPromotion = PendingPromotion(selected, square, side), selected = null)
                } else {
                    playMove(state, candidates.first())
                }
            }
        }

        val piece = position.pieceAt(square)
        return when {
            piece != null && piece.color == side ->
                state.copy(selected = if (selected == square) null else square, pendingPromotion = null)
            selected != null -> state.copy(selected = null)
            else -> state
        }
    }

    fun playMove(state: BoardUiState, move: Move): BoardUiState =
        state.copy(game = state.game.play(move), selected = null, pendingPromotion = null)

    fun choosePromotion(state: BoardUiState, type: PieceType): BoardUiState {
        val pending = state.pendingPromotion ?: return state
        val move = state.legalMoves.firstOrNull {
            it.from == pending.from && it.to == pending.to && it.promotion == type
        } ?: return state.copy(pendingPromotion = null, selected = null)
        return playMove(state, move)
    }

    fun cancelPromotion(state: BoardUiState): BoardUiState =
        state.copy(pendingPromotion = null, selected = null)

    fun undo(state: BoardUiState): BoardUiState =
        state.copy(game = state.game.undo(), selected = null, pendingPromotion = null)

    fun redo(state: BoardUiState): BoardUiState =
        state.copy(game = state.game.redo(), selected = null, pendingPromotion = null)

    fun jumpTo(state: BoardUiState, cursor: Int): BoardUiState =
        state.copy(game = state.game.jumpTo(cursor), selected = null, pendingPromotion = null)

    fun flip(state: BoardUiState): BoardUiState =
        state.copy(orientationWhite = !state.orientationWhite, selected = null, pendingPromotion = null)

    fun newGame(state: BoardUiState, keepOrientation: Boolean = true): BoardUiState = BoardUiState(
        orientationWhite = if (keepOrientation) state.orientationWhite else true
    )

    fun loadFen(state: BoardUiState, fen: String): BoardUiState = state.copy(
        game = GameState.fromFen(fen),
        selected = null,
        pendingPromotion = null
    )

    fun loadGame(state: BoardUiState, game: GameState): BoardUiState = state.copy(
        game = game.copy(cursor = game.moves.size),
        selected = null,
        pendingPromotion = null
    )
}
