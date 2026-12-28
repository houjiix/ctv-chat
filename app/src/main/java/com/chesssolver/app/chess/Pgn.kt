package com.chesssolver.app.chess

import java.time.LocalDate
import java.time.format.DateTimeFormatter

class PgnException(message: String) : IllegalArgumentException(message)

/**
 * Portable Game Notation import and export.
 *
 * Supported on import: tag pairs, standard SAN moves, move numbers, comments
 * in braces, line comments, NAGs, nested variations and the result token.
 * Variations and comments are skipped; the main line is kept.
 */
object Pgn {

    private val TAG_PATTERN = Regex("^\\[(\\w+)\\s+\"([^\"]*)\"]\\s*$")
    private val RESULT_TOKENS = setOf("1-0", "0-1", "1/2-1/2", "*")

    fun export(game: GameState, date: LocalDate = LocalDate.now()): String {
        val finalPosition = game.positions.lastOrNull() ?: game.currentPosition
        val result = if (game.result != GameResult.UNKNOWN) game.result else finalPosition.gameResult()
        val tags = linkedMapOf(
            "Event" to (game.tags["Event"] ?: "ChessSolver Game"),
            "Site" to (game.tags["Site"] ?: "ChessSolver"),
            "Date" to date.format(DateTimeFormatter.ofPattern("yyyy.MM.dd")),
            "Round" to (game.tags["Round"] ?: "-"),
            "White" to (game.tags["White"] ?: "?"),
            "Black" to (game.tags["Black"] ?: "?"),
            "Result" to result.pgn
        )
        if (game.startFen != Position.START_FEN) {
            tags["SetUp"] = "1"
            tags["FEN"] = game.startFen
        }

        val body = buildString {
            for ((index, san) in game.sans.withIndex()) {
                if (index % 2 == 0) append(index / 2 + 1).append(". ")
                append(san).append(' ')
                if ((index + 1) % 12 == 0) append('\n')
            }
            append(result.pgn)
        }.trim()

        return buildString {
            for ((key, value) in tags) {
                append('[').append(key).append(" \"").append(value).append("\"]\n")
            }
            append('\n')
            append(body)
            append('\n')
        }
    }

    fun parse(pgn: String): PgnGame {
        if (pgn.isBlank()) throw PgnException("The PGN text is empty.")
        val tags = linkedMapOf<String, String>()
        val moveText = StringBuilder()
        var inHeader = true
        for (line in pgn.lines()) {
            val trimmed = line.trim()
            if (inHeader) {
                if (trimmed.isEmpty()) {
                    inHeader = false
                    continue
                }
                val match = TAG_PATTERN.matchEntire(trimmed)
                if (match != null) {
                    tags[match.groupValues[1]] = match.groupValues[2]
                    continue
                }
                inHeader = false
            }
            moveText.append(line).append('\n')
        }

        val clean = stripComments(moveText.toString())
        val tokens = clean.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val moves = ArrayList<String>()
        var result = GameResult.UNKNOWN
        for (raw in tokens) {
            if (raw.startsWith("$")) continue
            var token = raw.replace(Regex("^\\d+\\.+"), "")
            if (token.isEmpty()) continue
            if (token in RESULT_TOKENS) {
                result = when (token) {
                    "1-0" -> GameResult.WHITE_WINS
                    "0-1" -> GameResult.BLACK_WINS
                    "1/2-1/2" -> GameResult.DRAW
                    else -> GameResult.UNKNOWN
                }
                continue
            }
            // Keep suffixes such as !, ? and + that belong to the SAN token.
            if (token.startsWith("(") || token.startsWith(")")) {
                token = token.replace("(", "").replace(")", "")
            }
            if (token.isNotEmpty()) moves.add(token)
        }

        return PgnGame(tags = tags, moves = moves, result = result)
    }

    /**
     * Parse PGN text and replay every move on a board.
     *
     * @throws PgnException when a move is illegal.
     */
    fun toGame(pgn: String): GameState {
        val parsed = parse(pgn)
        val startFen = parsed.tags["FEN"]
        var game = if (startFen != null) {
            GameState.fromFen(startFen, tags = parsed.tags, result = parsed.result)
        } else {
            GameState.initial(tags = parsed.tags, result = parsed.result)
        }
        for ((index, san) in parsed.moves.withIndex()) {
            val move = San.parse(game.currentPosition, san)
                ?: throw PgnException("Illegal move '$san' at ply ${index + 1}.")
            game = game.play(move)
        }
        // play() resets the result; restore the result token from the PGN.
        return game.copy(result = parsed.result)
    }

    private fun stripComments(text: String): String {
        val out = StringBuilder(text.length)
        var braceDepth = 0
        var variationDepth = 0
        var lineComment = false
        for (ch in text) {
            if (lineComment) {
                if (ch == '\n') lineComment = false
                continue
            }
            if (braceDepth > 0) {
                if (ch == '}') braceDepth--
                continue
            }
            if (variationDepth > 0) {
                when (ch) {
                    '(' -> variationDepth++
                    ')' -> variationDepth--
                }
                continue
            }
            when (ch) {
                '{' -> braceDepth++
                ';' -> lineComment = true
                '(' -> variationDepth = 1
                else -> out.append(ch)
            }
        }
        return out.toString()
    }
}

data class PgnGame(
    val tags: Map<String, String>,
    val moves: List<String>,
    val result: GameResult
)
