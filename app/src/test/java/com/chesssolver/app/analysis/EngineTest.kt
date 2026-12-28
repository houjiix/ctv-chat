package com.chesssolver.app.analysis

import com.chesssolver.app.analysis.uci.UciProtocol
import com.chesssolver.app.chess.Color
import com.chesssolver.app.chess.GameState
import com.chesssolver.app.chess.MoveGenerator
import com.chesssolver.app.chess.MoveMaker
import com.chesssolver.app.chess.Piece
import com.chesssolver.app.chess.PieceType
import com.chesssolver.app.chess.Pgn
import com.chesssolver.app.chess.Position
import com.chesssolver.app.chess.PositionStatus
import com.chesssolver.app.chess.San
import com.chesssolver.app.chess.parseSquare
import com.chesssolver.app.chess.status
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineTest {

    @Test
    fun evaluationIsSymmetricForTheStartPosition() {
        val start = Position.initial()
        assertEquals(0, Evaluation.whiteScore(start))
        assertEquals(0, Evaluation.evaluate(start))
    }

    @Test
    fun evaluationSeesMaterialAdvantage() {
        val start = Position.initial()
        val withoutBlackQueen = start.board.map { piece ->
            if (piece == Piece(Color.BLACK, PieceType.QUEEN)) null else piece
        }
        val position = start.copy(board = withoutBlackQueen)
        assertTrue(Evaluation.whiteScore(position) > 800)
        assertTrue(Evaluation.evaluate(position.copy(sideToMove = Color.BLACK)) < 0)
    }

    @Test
    fun localEngineFindsMateInOneForTrainingPositions() {
        for (training in TRAINING_POSITIONS) {
            val position = Position.fromFen(training.fen)
            val solution = San.parse(position, training.solutionSan)
            assertNotNull("Solution ${training.solutionSan} must be legal in ${training.id}", solution)
            if (training.solutionSan.endsWith("#")) {
                val after = MoveMaker.applyMove(position, solution!!)
                assertEquals(PositionStatus.CHECKMATE, after.status())
                val result = LocalEngine.analyse(position, depth = 2, timeMs = 1000)
                assertEquals("Engine must find the mate for ${training.id}", training.solutionSan, result.bestSan)
                assertTrue(result.mateIn != null && result.mateIn!! > 0)
            }
        }
    }

    @Test
    fun localEngineFindsKnightFork() {
        val training = TRAINING_POSITIONS.first { it.id == "knight_fork" }
        val position = Position.fromFen(training.fen)
        val result = LocalEngine.analyse(position, depth = 3, timeMs = 3000)
        assertEquals("Nc7+", result.bestSan)
        assertTrue(result.candidates.size >= 2)
        assertEquals("Nc7+", result.candidates.first().san)
        for (candidate in result.candidates) {
            assertTrue(MoveGenerator.legalMoves(position).contains(candidate.move))
        }
    }

    @Test
    fun analysisOfStartPositionReturnsLegalCandidates() {
        val result = LocalEngine.analyse(Position.initial(), depth = 2, timeMs = 1500, candidateCount = 5)
        assertNotNull(result.bestMove)
        assertTrue(result.bestSan == "e4" || result.bestSan == "d4" || result.candidates.any { it.san == "e4" || it.san == "d4" })
        assertTrue(result.candidates.isNotEmpty())
        assertTrue(result.candidates.size <= 5)
        assertTrue(result.depth >= 1)
        assertTrue(result.nodes > 0)
        val legal = MoveGenerator.legalMoves(Position.initial())
        assertTrue(legal.contains(result.bestMove))
        assertNotNull(result.centipawns)
    }

    @Test
    fun terminalPositionHasNoCandidates() {
        val position = Position.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        val result = LocalEngine.analyse(position, depth = 2, timeMs = 500)
        assertEquals(PositionStatus.STALEMATE, result.status)
        assertNull(result.bestMove)
        assertTrue(result.candidates.isEmpty())
    }

    @Test
    fun openingBookIdentifiesCommonLines() {
        assertEquals("C50", OpeningBook.identify(listOf("e4", "e5", "Nf3", "Nc6", "Bc4"))?.eco)
        assertEquals("Ruy Lopez", OpeningBook.identify(listOf("e4", "e5", "Nf3", "Nc6", "Bb5+"))?.name)
        assertEquals("B20", OpeningBook.identify(listOf("e4", "c5"))?.eco)
        assertNull(OpeningBook.identify(emptyList()))
        assertNull(OpeningBook.identify(listOf("a3")))
    }

    @Test
    fun evaluationTextFormatting() {
        assertEquals("+0.35", evalText(35, null, Color.WHITE))
        assertEquals("-0.35", evalText(35, null, Color.BLACK))
        assertEquals("+0.40", evalText(-40, null, Color.BLACK))
        assertEquals("0.00", evalText(0, null, Color.WHITE))
        assertEquals("#3", evalText(null, 3, Color.WHITE))
        assertEquals("#-3", evalText(null, 3, Color.BLACK))
        assertEquals(1f, whiteEvalFraction(null, 1))
        assertEquals(0f, whiteEvalFraction(null, -1))
        assertTrue(whiteEvalFraction(1500, null) > 0.97f)
        assertTrue(whiteEvalFraction(-1500, null) < 0.03f)
        assertEquals(0.5f, whiteEvalFraction(0, null))
    }

    @Test
    fun moveExplainerReportsTacticalFacts() {
        val position = Position.fromFen("6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1")
        val move = San.parse(position, "Ra8#")!!
        val facts = MoveExplainer.explain(position, move)
        assertTrue(facts.any { it.kind == ExplanationKind.CHECKMATE })

        val forkPosition = Position.fromFen("r3k3/8/8/1N6/8/8/8/4K3 w - - 0 1")
        val forkMove = San.parse(forkPosition, "Nc7+")!!
        val forkFacts = MoveExplainer.explain(forkPosition, forkMove)
        assertTrue(forkFacts.any { it.kind == ExplanationKind.CHECK })
        assertTrue(forkFacts.any { it.kind == ExplanationKind.FORK && it.count >= 2 })

        val start = Position.initial()
        val e4 = San.parse(start, "e4")!!
        val quietFacts = MoveExplainer.explain(start, e4)
        assertTrue(quietFacts.any { it.kind == ExplanationKind.CENTER_CONTROL })
    }

    @Test
    fun gameReviewFindsTheMateAndFlagsTheBlunder() {
        val game = Pgn.toGame("1. e4 e5 2. Bc4 Nc6 3. Qh5 Nf6 4. Qxf7#")
        var progressCalls = 0
        val review = runBlocking {
            GameReviewer.review(game, depth = 2, timePerMoveMs = 250L) { _, _ -> progressCalls++ }
        }
        assertEquals(7, review.reviewedPlies)
        assertEquals(7, review.totalPlies)
        assertEquals(7, progressCalls)
        assertEquals(7, review.moves.size)
        assertEquals(MoveQuality.BEST, review.moves.last().quality)
        assertEquals("Qxf7#", review.moves.last().playedSan)

        val blunder = review.moves.first { it.playedSan == "Nf6" }
        assertTrue(
            "Nf6 must be flagged as mistake or blunder but was ${blunder.quality}",
            blunder.quality == MoveQuality.MISTAKE || blunder.quality == MoveQuality.BLUNDER
        )
        assertNotNull(blunder.bestSan)
        assertTrue(blunder.bestSan != "Nf6")
        assertEquals(4, review.white.moves)
        assertEquals(3, review.black.moves)
        assertTrue(review.white.accuracy in 0..100)
        assertTrue(review.black.accuracy in 0..100)
        assertEquals("C20", review.opening?.eco)
    }

    @Test
    fun uciProtocolHelpersFormatAndParseText() {
        assertEquals(
            "position fen rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1 moves e2e4 e7e5",
            UciProtocol.formatPosition(Position.START_FEN, listOf("e2e4", "e7e5"))
        )
        assertEquals("go depth 4 movetime 1000", UciProtocol.formatGo(depth = 4, moveTimeMs = 1000))
        assertEquals("setoption name Threads value 2", UciProtocol.formatSetOption("Threads", "2"))

        val info = UciProtocol.parseInfo("info depth 12 seldepth 18 score cp 34 nodes 12345 pv e2e4 e7e5 g1f3")
        assertNotNull(info)
        assertEquals(12, info!!.depth)
        assertEquals(34, info.scoreCentipawns)
        assertEquals(12345L, info.nodes)
        assertEquals(listOf("e2e4", "e7e5", "g1f3"), info.principalVariation)
        val mateInfo = UciProtocol.parseInfo("info depth 5 score mate -2 nodes 99 pv h7h8q")
        assertEquals(-2, mateInfo?.scoreMateIn)
        assertNull(UciProtocol.parseInfo("readyok"))
        assertEquals("e2e4", UciProtocol.parseBestMove("bestmove e2e4 ponder e7e5"))
        assertNull(UciProtocol.parseBestMove("bestmove (none)"))
        assertNull(UciProtocol.parseBestMove("info depth 3"))
    }

    @Test
    fun staleMateAndCheckFactsUseRealBoardState() {
        val position = Position.fromFen("r3k3/8/8/8/8/8/4N3/4K3 w - - 0 1")
        assertFalse(MoveGenerator.isInCheck(position, Color.BLACK))
        val square = parseSquare("e1")!!
        assertEquals(Piece(Color.WHITE, PieceType.KING), position.pieceAt(square))
        val game = GameState.fromFen(position.toFen())
        assertEquals(0, game.cursor)
        assertFalse(game.canUndo)
    }
}
