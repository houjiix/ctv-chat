package com.chesssolver.app.analysis

import com.chesssolver.app.chess.Move
import com.chesssolver.app.chess.MoveMaker
import com.chesssolver.app.chess.Position
import com.chesssolver.app.chess.San

/**
 * Description of an analysis engine. [available] is false for engines that
 * are only planned and not bundled with the app.
 */
data class EngineInfo(
    val id: String,
    val name: String,
    val version: String,
    val available: Boolean,
    val runsOnDevice: Boolean
)

/**
 * On-device analysis engine. It combines [SearchEngine], [OpeningBook] and
 * [MoveExplainer] and returns results in White's point of view.
 */
object LocalEngine {

    val info = EngineInfo(
        id = "chesssolver-local",
        name = "ChessSolver Local Engine",
        version = "1.0",
        available = true,
        runsOnDevice = true
    )

    fun analyse(
        position: Position,
        depth: Int,
        timeMs: Long,
        historySans: List<String> = emptyList(),
        candidateCount: Int = 5
    ): AnalysisResult {
        val raw = SearchEngine.analyse(
            position = position,
            maxDepth = depth,
            timeMs = timeMs,
            candidateLines = 3,
            linePlies = 4
        )
        val candidates = raw.scored.take(candidateCount).map {
            CandidateMove(
                move = it.move,
                san = it.san,
                centipawns = it.whiteCentipawns,
                mateIn = it.whiteMateIn,
                lineSan = it.lineSan
            )
        }
        val best = candidates.firstOrNull()
        val opening = if (historySans.isNotEmpty()) OpeningBook.identify(historySans) else null
        return AnalysisResult(
            fen = position.toFen(),
            depth = raw.depth,
            nodes = raw.nodes,
            timeMs = raw.timeMs,
            centipawns = best?.centipawns,
            mateIn = best?.mateIn,
            bestMove = best?.move,
            bestSan = best?.san,
            principalVariation = best?.lineSan ?: emptyList(),
            candidates = candidates,
            status = raw.status,
            opening = opening,
            truncatedByTime = raw.truncatedByTime
        )
    }

    /** Short SAN variation from move objects, used by the review screen. */
    fun variationSan(start: Position, moves: List<Move>): List<String> {
        val out = ArrayList<String>()
        var current = start
        for (move in moves) {
            out += San.toSan(current, move)
            current = MoveMaker.applyMove(current, move)
        }
        return out
    }
}
