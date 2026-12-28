package com.chesssolver.app.chess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessRulesTest {

    private fun perft(position: Position, depth: Int): Long {
        if (depth == 0) return 1L
        var nodes = 0L
        for (move in MoveGenerator.legalMoves(position)) {
            nodes += perft(MoveMaker.applyMove(position, move), depth - 1)
        }
        return nodes
    }

    @Test
    fun startPositionPerftMatchesKnownCounts() {
        val start = Position.initial()
        assertEquals(20L, perft(start, 1))
        assertEquals(400L, perft(start, 2))
        assertEquals(8902L, perft(start, 3))
    }

    @Test
    fun kiwipetePerftMatchesKnownCounts() {
        val kiwipete = Position.fromFen("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1")
        assertEquals(48L, perft(kiwipete, 1))
        assertEquals(2039L, perft(kiwipete, 2))
    }

    @Test
    fun enPassantPerftPositionMatchesKnownCounts() {
        val position = Position.fromFen("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1")
        assertEquals(14L, perft(position, 1))
        assertEquals(191L, perft(position, 2))
    }

    @Test
    fun fenRoundTripKeepsEveryField() {
        val fens = listOf(
            Position.START_FEN,
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1",
            "8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 7 23",
            "6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1"
        )
        for (fen in fens) {
            assertEquals(fen, Position.fromFen(fen).toFen())
        }
    }

    @Test
    fun invalidFenIsRejected() {
        val invalid = listOf(
            "",
            "not a fen",
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR x KQkq - 0 1",
            "8/8/8/8/8/8/8/8 w - - 0 1",
            "rnbqkbnr/pppppppp/9/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
        )
        for (fen in invalid) {
            var threw = false
            try {
                Position.fromFen(fen)
            } catch (_: FenException) {
                threw = true
            }
            assertTrue("Expected FenException for '$fen'", threw)
        }
    }

    @Test
    fun castlingMovesKingAndRookAndUpdatesRights() {
        val position = Position.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val legal = MoveGenerator.legalMoves(position)
        val castle = legal.filter { it.isCastle }
        assertEquals(2, castle.size)
        val shortCastle = castle.first { squareFile(it.to) == 6 }
        val after = MoveMaker.applyMove(position, shortCastle)
        assertEquals(Piece(Color.WHITE, PieceType.KING), after.pieceAt(6))
        assertEquals(Piece(Color.WHITE, PieceType.ROOK), after.pieceAt(5))
        assertEquals(null, after.pieceAt(4))
        assertEquals(null, after.pieceAt(7))
        assertEquals(0, after.castlingRights and (Position.WHITE_KINGSIDE or Position.WHITE_QUEENSIDE))
        assertEquals("O-O", San.toSan(position, shortCastle))
    }

    @Test
    fun enPassantCaptureRemovesThePassedPawn() {
        var game = GameState.initial()
        for (san in listOf("e4", "a6", "e5", "d5")) {
            val move = San.parse(game.currentPosition, san)
            assertNotNull(move)
            game = game.play(move!!)
        }
        val epMove = San.parse(game.currentPosition, "exd6")
        assertNotNull(epMove)
        assertTrue(epMove!!.isEnPassant)
        val after = MoveMaker.applyMove(game.currentPosition, epMove)
        assertNull(after.pieceAt(parseSquare("d5")!!))
        assertEquals(Piece(Color.WHITE, PieceType.PAWN), after.pieceAt(parseSquare("d6")!!))
    }

    @Test
    fun promotionProducesFourChoicesAndParsesFromSan() {
        val position = Position.fromFen("8/P6k/8/8/8/8/8/K7 w - - 0 1")
        val promotionMoves = MoveGenerator.legalMoves(position).filter { it.from == parseSquare("a7") }
        assertEquals(4, promotionMoves.size)
        val queenMove = San.parse(position, "a8=Q")
        assertNotNull(queenMove)
        assertEquals(PieceType.QUEEN, queenMove!!.promotion)
        assertEquals("a8=Q", San.toSan(position, queenMove))
    }

    @Test
    fun checkmateAndStalemateAreDetected() {
        val backRank = Position.fromFen("6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1")
        val mateMove = San.parse(backRank, "Ra8#")
        assertNotNull(mateMove)
        val afterMate = MoveMaker.applyMove(backRank, mateMove!!)
        assertEquals(PositionStatus.CHECKMATE, afterMate.status())
        assertEquals(GameResult.WHITE_WINS, afterMate.gameResult())

        val stalemate = Position.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        assertEquals(PositionStatus.STALEMATE, stalemate.status())
        assertEquals(GameResult.UNKNOWN, stalemate.gameResult())
    }

    @Test
    fun sanUsesFileOrRankDisambiguation() {
        val position = Position.fromFen("4k3/8/8/8/8/8/4K3/R6R w - - 0 1")
        val toD1 = parseSquare("d1")!!
        val fromA1 = MoveGenerator.legalMoves(position).first { it.from == parseSquare("a1")!! && it.to == toD1 }
        val fromH1 = MoveGenerator.legalMoves(position).first { it.from == parseSquare("h1")!! && it.to == toD1 }
        assertEquals("Rad1", San.toSan(position, fromA1))
        assertEquals("Rhd1", San.toSan(position, fromH1))
        assertEquals(fromA1, San.parse(position, "Rad1"))
        assertEquals(fromH1, San.parse(position, "Rhd1"))
    }

    @Test
    fun undoRedoAndNewMoveTruncateTheFuture() {
        var game = GameState.initial()
        game = game.play(San.parse(game.currentPosition, "e4")!!)
        game = game.play(San.parse(game.currentPosition, "e5")!!)
        game = game.play(San.parse(game.currentPosition, "Nf3")!!)
        assertEquals(3, game.moves.size)

        val undone = game.undo().undo()
        assertEquals(1, undone.cursor)
        assertTrue(undone.canRedo)
        assertEquals("e4", undone.sans[0])

        val redone = undone.redo()
        assertEquals(2, redone.cursor)

        val branched = undone.play(San.parse(undone.currentPosition, "c5")!!)
        assertEquals(listOf("e4", "c5"), branched.sans)
        assertEquals(3, branched.positions.size)
        assertEquals(2, branched.cursor)
        assertFalse(branched.canRedo)
    }

    @Test
    fun pgnRoundTripKeepsMovesResultAndStartFen() {
        val pgn = """
            [Event "Test game"]
            [Result "1-0"]

            1. e4 e5 2. Nf3 Nc6 3. Bc4 Bc5 4. O-O Nf6 5. d3 d6 1-0
        """.trimIndent()
        val game = Pgn.toGame(pgn)
        assertEquals(listOf("e4", "e5", "Nf3", "Nc6", "Bc4", "Bc5", "O-O", "Nf6", "d3", "d6"), game.sans)
        assertEquals(GameResult.WHITE_WINS, game.result)
        assertEquals("Test game", game.tags["Event"])

        val exported = Pgn.export(game)
        val reparsed = Pgn.toGame(exported)
        assertEquals(game.sans, reparsed.sans)
        assertEquals(GameResult.WHITE_WINS, reparsed.result)

        val fromFen = GameState.fromFen("6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1")
        val fenGame = fromFen.play(San.parse(fromFen.currentPosition, "Ra8#")!!)
        val exportedFenGame = Pgn.export(fenGame)
        assertTrue(exportedFenGame.contains("[FEN \"6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1\"]"))
        assertTrue(exportedFenGame.contains("1. Ra8# 1-0"))
        assertEquals(fenGame.sans, Pgn.toGame(exportedFenGame).sans)
    }

    @Test
    fun pgnParserSkipsCommentsVariationsAndNags() {
        val pgn = "1. e4 {best by test} e5 (1... c5 2. Nf3) 2. Nf3 \$1 Nc6 ; line comment\n3. Bb5 a6 1/2-1/2"
        val parsed = Pgn.parse(pgn)
        assertEquals(listOf("e4", "e5", "Nf3", "Nc6", "Bb5", "a6"), parsed.moves)
        assertEquals(GameResult.DRAW, parsed.result)
    }

    @Test
    fun illegalPgnMoveIsReported() {
        var message: String? = null
        try {
            Pgn.toGame("1. e4 e5 2. Qh5 Qxh5")
        } catch (error: PgnException) {
            message = error.message
        }
        assertNotNull(message)
    }
}
