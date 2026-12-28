package com.chesssolver.app.chess

/**
 * A game or a variation as a list of snapshots. [cursor] points at the
 * position currently shown, so undo and redo never lose the played moves.
 */
data class GameState(
    val startFen: String = Position.START_FEN,
    val positions: List<Position>,
    val moves: List<Move> = emptyList(),
    val sans: List<String> = emptyList(),
    val cursor: Int = positions.lastIndex,
    val result: GameResult = GameResult.UNKNOWN,
    val tags: Map<String, String> = emptyMap()
) {
    val currentPosition: Position
        get() = positions[cursor.coerceIn(0, positions.lastIndex)]

    val canUndo: Boolean get() = cursor > 0
    val canRedo: Boolean get() = cursor < moves.size

    /** Move that led to the current position, if any. */
    val lastMove: Move? get() = moves.getOrNull(cursor - 1)

    val status: PositionStatus get() = currentPosition.status()

    fun play(move: Move): GameState {
        val position = currentPosition
        val nextPosition = MoveMaker.applyMove(position, move)
        val san = San.toSan(position, move)
        val keptPositions = positions.take(cursor + 1)
        val keptMoves = moves.take(cursor)
        val keptSans = sans.take(cursor)
        return copy(
            positions = keptPositions + nextPosition,
            moves = keptMoves + move,
            sans = keptSans + san,
            cursor = cursor + 1,
            result = GameResult.UNKNOWN
        )
    }

    fun undo(): GameState = if (canUndo) copy(cursor = cursor - 1) else this

    fun redo(): GameState = if (canRedo) copy(cursor = cursor + 1) else this

    fun jumpTo(index: Int): GameState {
        val target = index.coerceIn(0, positions.lastIndex)
        return if (target == cursor) this else copy(cursor = target)
    }

    companion object {
        fun initial(tags: Map<String, String> = emptyMap(), result: GameResult = GameResult.UNKNOWN): GameState {
            val start = Position.initial()
            return GameState(
                startFen = Position.START_FEN,
                positions = listOf(start),
                cursor = 0,
                result = result,
                tags = tags
            )
        }

        fun fromFen(
            fen: String,
            tags: Map<String, String> = emptyMap(),
            result: GameResult = GameResult.UNKNOWN
        ): GameState {
            val position = Position.fromFen(fen)
            return GameState(
                startFen = fen.trim(),
                positions = listOf(position),
                cursor = 0,
                result = result,
                tags = tags
            )
        }
    }
}
