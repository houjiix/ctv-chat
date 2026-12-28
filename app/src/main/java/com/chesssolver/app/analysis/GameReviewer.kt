package com.chesssolver.app.analysis

import com.chesssolver.app.chess.Color
import com.chesssolver.app.chess.GameResult
import com.chesssolver.app.chess.GameState
import com.chesssolver.app.chess.gameResult
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Reviews a played game move by move with the local engine.
 *
 * For every played move the engine scores the position before the move. The
 * score of the best move is compared with the score of the move that was
 * played. The difference in centipawns decides the quality label.
 *
 * This is a heuristic training aid. It is not a grandmaster review and it is
 * limited by the small search depth used for speed.
 */
object GameReviewer {

    const val MAX_REVIEWED_PLIES = 100
    const val REVIEW_DEPTH = 2
    const val REVIEW_TIME_MS = 350L

    private const val GOOD_LIMIT = 25
    private const val INACCURACY_LIMIT = 75
    private const val MISTAKE_LIMIT = 200

    fun qualityFor(playedMoveMatchesBest: Boolean, lossCentipawns: Int): MoveQuality = when {
        playedMoveMatchesBest -> MoveQuality.BEST
        lossCentipawns <= GOOD_LIMIT -> MoveQuality.GOOD
        lossCentipawns <= INACCURACY_LIMIT -> MoveQuality.INACCURACY
        lossCentipawns <= MISTAKE_LIMIT -> MoveQuality.MISTAKE
        else -> MoveQuality.BLUNDER
    }

    /** Heuristic accuracy from 0 to 100: 100 * exp(-loss / 400). */
    fun moveAccuracy(lossCentipawns: Int): Double =
        100.0 * exp(-lossCentipawns.coerceAtLeast(0) / 400.0)

    suspend fun review(
        game: GameState,
        depth: Int,
        timePerMoveMs: Long,
        onProgress: suspend (done: Int, total: Int) -> Unit = { _, _ -> }
    ): GameReview {
        val totalPlies = game.moves.size
        val pliesToReview = minOf(totalPlies, MAX_REVIEWED_PLIES)
        val reviews = ArrayList<MoveReview>(pliesToReview)

        for (ply in 1..pliesToReview) {
            currentCoroutineContext().ensureActive()
            val before = game.positions[ply - 1]
            val mover = before.sideToMove
            val playedMove = game.moves[ply - 1]
            val playedSan = game.sans[ply - 1]

            val raw = SearchEngine.analyse(
                position = before,
                maxDepth = depth,
                timeMs = timePerMoveMs,
                candidateLines = 1,
                linePlies = 1
            )
            val best = raw.scored.firstOrNull()
            val played = raw.scored.firstOrNull { it.move == playedMove }

            val bestComparable = best?.let { comparableScore(it.whiteCentipawns, it.whiteMateIn) * mover.sign }
            val playedComparable = played?.let { comparableScore(it.whiteCentipawns, it.whiteMateIn) * mover.sign }
            val loss = if (bestComparable != null && playedComparable != null) {
                (bestComparable - playedComparable).coerceAtLeast(0)
            } else {
                0
            }
            val quality = qualityFor(
                playedMoveMatchesBest = best != null && best.move == playedMove,
                lossCentipawns = loss
            )
            val evalBeforeText = evalText(best?.whiteCentipawns, best?.whiteMateIn, Color.WHITE)
            val evalAfterText = evalText(played?.whiteCentipawns, played?.whiteMateIn, Color.WHITE)

            reviews += MoveReview(
                ply = ply,
                moveNumber = (ply + 1) / 2,
                mover = mover,
                playedSan = playedSan,
                bestSan = best?.san,
                evalBeforeText = evalBeforeText,
                evalAfterText = evalAfterText,
                lossCentipawns = loss,
                quality = quality,
                facts = MoveExplainer.explain(before, playedMove),
                bestLineSan = best?.lineSan?.take(3) ?: emptyList()
            )
            onProgress(ply, pliesToReview)
        }

        val white = summarize(Color.WHITE, reviews)
        val black = summarize(Color.BLACK, reviews)
        val finalPosition = game.positions.lastOrNull() ?: game.currentPosition
        val finalResult = if (game.result != GameResult.UNKNOWN) game.result else finalPosition.gameResult()
        val finalEvalText = when {
            reviews.isNotEmpty() && finalResult == GameResult.UNKNOWN -> reviews.last().evalAfterText
            else -> evalText(finalPosition.let { Evaluation.whiteScore(it) }, null, Color.WHITE)
        }

        return GameReview(
            game = game,
            opening = OpeningBook.identify(game.sans),
            moves = reviews,
            white = white,
            black = black,
            finalEvalText = finalEvalText,
            depth = depth,
            timePerMoveMs = timePerMoveMs,
            reviewedPlies = pliesToReview,
            totalPlies = totalPlies
        )
    }

    private fun summarize(color: Color, reviews: List<MoveReview>): PlayerSummary {
        val own = reviews.filter { it.mover == color }
        val moves = own.size
        val averageAccuracy = if (moves == 0) {
            100.0
        } else {
            own.map { moveAccuracy(it.lossCentipawns.coerceAtMost(2000)) }.average()
        }
        return PlayerSummary(
            color = color,
            accuracy = averageAccuracy.roundToInt().coerceIn(0, 100),
            moves = moves,
            best = own.count { it.quality == MoveQuality.BEST },
            good = own.count { it.quality == MoveQuality.GOOD },
            inaccuracies = own.count { it.quality == MoveQuality.INACCURACY },
            mistakes = own.count { it.quality == MoveQuality.MISTAKE },
            blunders = own.count { it.quality == MoveQuality.BLUNDER }
        )
    }
}
