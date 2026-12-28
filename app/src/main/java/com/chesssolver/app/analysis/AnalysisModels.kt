package com.chesssolver.app.analysis

import com.chesssolver.app.chess.Color
import com.chesssolver.app.chess.Move
import com.chesssolver.app.chess.PositionStatus
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp

/**
 * One candidate move returned by the analysis engine.
 * Scores use White's point of view; [evalText] converts them for display.
 */
data class CandidateMove(
    val move: Move,
    val san: String,
    val centipawns: Int?,
    val mateIn: Int?,
    val lineSan: List<String> = emptyList()
)

/**
 * Result of one engine analysis. [centipawns] and [mateIn] use White's point
 * of view so that the evaluation bar and the move list agree.
 */
data class AnalysisResult(
    val fen: String,
    val depth: Int,
    val nodes: Long,
    val timeMs: Long,
    val centipawns: Int?,
    val mateIn: Int?,
    val bestMove: Move?,
    val bestSan: String?,
    val principalVariation: List<String>,
    val candidates: List<CandidateMove>,
    val status: PositionStatus,
    val opening: OpeningInfo? = null,
    val truncatedByTime: Boolean = false
)

data class OpeningInfo(
    val eco: String,
    val name: String
)

/**
 * Numeric score on a comparable scale. Mate positions receive a very large
 * value that grows when the mate is closer.
 */
fun comparableScore(centipawns: Int?, mateIn: Int?): Int {
    if (mateIn != null) {
        val sign = if (mateIn > 0) 1 else -1
        return sign * (100_000 - abs(mateIn) * 100)
    }
    return centipawns ?: 0
}

/**
 * Format an evaluation for display from the point of view of [pov].
 * Input values use White's point of view.
 */
fun evalText(centipawns: Int?, mateIn: Int?, pov: Color = Color.WHITE): String {
    val factor = pov.sign
    if (mateIn != null && mateIn != 0) {
        val relative = mateIn * factor
        return (if (relative > 0) "#" else "#-") + abs(relative)
    }
    val cp = (centipawns ?: 0) * factor
    val pawns = cp / 100.0
    return when {
        cp > 0 -> String.format(Locale.US, "+%.2f", pawns)
        cp < 0 -> String.format(Locale.US, "-%.2f", abs(pawns))
        else -> "0.00"
    }
}

/** Fraction of the vertical evaluation bar that belongs to White (0..1). */
fun whiteEvalFraction(centipawns: Int?, mateIn: Int?): Float {
    if (mateIn != null && mateIn != 0) return if (mateIn > 0) 1f else 0f
    val cp = (centipawns ?: 0).coerceIn(-1500, 1500)
    return (1.0 / (1.0 + exp(-cp / 400.0))).toFloat()
}

/** Short description of the static or engine score in words-free form. */
fun evalAdvantageSide(centipawns: Int?, mateIn: Int?): Color? {
    if (mateIn != null && mateIn != 0) return if (mateIn > 0) Color.WHITE else Color.BLACK
    val cp = centipawns ?: 0
    return when {
        cp >= 50 -> Color.WHITE
        cp <= -50 -> Color.BLACK
        else -> null
    }
}
