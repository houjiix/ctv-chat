package com.chesssolver.app.analysis

import com.chesssolver.app.chess.Color
import com.chesssolver.app.chess.GameState

enum class MoveQuality {
    BEST,
    GOOD,
    INACCURACY,
    MISTAKE,
    BLUNDER
}

data class MoveReview(
    val ply: Int,
    val moveNumber: Int,
    val mover: Color,
    val playedSan: String,
    val bestSan: String?,
    val evalBeforeText: String,
    val evalAfterText: String,
    val lossCentipawns: Int,
    val quality: MoveQuality,
    val facts: List<MoveExplanation>,
    val bestLineSan: List<String>
)

data class PlayerSummary(
    val color: Color,
    val accuracy: Int,
    val moves: Int,
    val best: Int,
    val good: Int,
    val inaccuracies: Int,
    val mistakes: Int,
    val blunders: Int
)

data class GameReview(
    val game: GameState,
    val opening: OpeningInfo?,
    val moves: List<MoveReview>,
    val white: PlayerSummary,
    val black: PlayerSummary,
    val finalEvalText: String,
    val depth: Int,
    val timePerMoveMs: Long,
    val reviewedPlies: Int,
    val totalPlies: Int
) {
    val isPartial: Boolean get() = reviewedPlies < totalPlies
}
