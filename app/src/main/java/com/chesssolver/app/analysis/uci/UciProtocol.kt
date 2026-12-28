package com.chesssolver.app.analysis.uci

/**
 * Pure text helpers for the Universal Chess Interface (UCI) protocol.
 *
 * These helpers describe how ChessSolver would talk to an external UCI
 * engine. No external engine binary is bundled with the app and the app does
 * not start one, so this protocol layer is currently not connected to the
 * analysis screens. It is unit tested as a text parser only.
 */
object UciProtocol {

    data class UciInfo(
        val depth: Int? = null,
        val scoreCentipawns: Int? = null,
        val scoreMateIn: Int? = null,
        val nodes: Long? = null,
        val principalVariation: List<String> = emptyList()
    )

    fun formatUci(): String = "uci"

    fun formatIsReady(): String = "isready"

    fun formatSetOption(name: String, value: String): String = "setoption name $name value $value"

    fun formatPosition(fen: String, moves: List<String> = emptyList()): String = buildString {
        append("position fen ").append(fen.trim())
        if (moves.isNotEmpty()) {
            append(" moves")
            for (move in moves) append(' ').append(move)
        }
    }

    fun formatGo(depth: Int? = null, moveTimeMs: Long? = null): String = buildString {
        append("go")
        if (depth != null) append(" depth ").append(depth.coerceAtLeast(1))
        if (moveTimeMs != null) append(" movetime ").append(moveTimeMs.coerceAtLeast(1L))
    }

    /**
     * Parse an "info" line from a UCI engine.
     * Returns null for other lines or lines without usable data.
     */
    fun parseInfo(line: String): UciInfo? {
        val tokens = line.trim().split(Regex("\\s+"))
        if (tokens.firstOrNull() != "info") return null
        var depth: Int? = null
        var cp: Int? = null
        var mate: Int? = null
        var nodes: Long? = null
        var pv: List<String> = emptyList()
        var index = 1
        while (index < tokens.size) {
            when (tokens[index]) {
                "depth" -> {
                    depth = tokens.getOrNull(index + 1)?.toIntOrNull()
                    index += 2
                }
                "nodes" -> {
                    nodes = tokens.getOrNull(index + 1)?.toLongOrNull()
                    index += 2
                }
                "score" -> {
                    when (tokens.getOrNull(index + 1)) {
                        "cp" -> {
                            cp = tokens.getOrNull(index + 2)?.toIntOrNull()
                            index += 3
                        }
                        "mate" -> {
                            mate = tokens.getOrNull(index + 2)?.toIntOrNull()
                            index += 3
                        }
                        else -> index += 2
                    }
                }
                "pv" -> {
                    pv = tokens.drop(index + 1)
                    index = tokens.size
                }
                else -> index++
            }
        }
        if (depth == null && cp == null && mate == null && nodes == null && pv.isEmpty()) return null
        return UciInfo(depth = depth, scoreCentipawns = cp, scoreMateIn = mate, nodes = nodes, principalVariation = pv)
    }

    /** Parse "bestmove e2e4 ponder e7e5" and return the first move token. */
    fun parseBestMove(line: String): String? {
        val tokens = line.trim().split(Regex("\\s+"))
        if (tokens.firstOrNull() != "bestmove") return null
        val move = tokens.getOrNull(1) ?: return null
        return if (move == "(none)") null else move
    }
}
