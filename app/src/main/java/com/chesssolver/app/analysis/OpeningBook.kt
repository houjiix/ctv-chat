package com.chesssolver.app.analysis

/**
 * Small built-in opening identifier. It recognises common opening lines by
 * their SAN move sequence. This is a pattern list, not a full ECO database.
 */
object OpeningBook {

    private data class Line(val moves: List<String>, val eco: String, val name: String)

    private fun line(eco: String, name: String, vararg moves: String) =
        Line(moves.toList(), eco, name)

    private val lines = listOf(
        line("A00", "Irregular Opening"),
        line("A04", "Reti Opening", "Nf3"),
        line("A10", "English Opening", "c4"),
        line("A40", "Queen's Pawn Opening", "d4"),
        line("A45", "Indian Defense", "d4", "Nf6"),
        line("D00", "Queen's Pawn Game", "d4", "d5"),
        line("D06", "Queen's Gambit", "d4", "d5", "c4"),
        line("D30", "Queen's Gambit Declined", "d4", "d5", "c4", "e6"),
        line("D10", "Slav Defense", "d4", "d5", "c4", "c6"),
        line("D20", "Queen's Gambit Accepted", "d4", "d5", "c4", "dxc4"),
        line("D02", "London System", "d4", "d5", "Nf3", "Nf6", "Bf4"),
        line("E60", "King's Indian Defense", "d4", "Nf6", "c4", "g6"),
        line("E20", "Nimzo-Indian Defense", "d4", "Nf6", "c4", "e6", "Nc3", "Bb4"),
        line("B00", "King's Pawn Opening", "e4"),
        line("C20", "King's Pawn Game", "e4", "e5"),
        line("C40", "King's Knight Opening", "e4", "e5", "Nf3"),
        line("C30", "King's Gambit", "e4", "e5", "f4"),
        line("C25", "Vienna Game", "e4", "e5", "Nc3"),
        line("C20", "Bishop's Opening", "e4", "e5", "Bc4"),
        line("C45", "Scotch Game", "e4", "e5", "Nf3", "Nc6", "d4"),
        line("C50", "Italian Game", "e4", "e5", "Nf3", "Nc6", "Bc4"),
        line("C60", "Ruy Lopez", "e4", "e5", "Nf3", "Nc6", "Bb5"),
        line("C41", "Philidor Defense", "e4", "e5", "Nf3", "d6"),
        line("C42", "Petrov Defense", "e4", "e5", "Nf3", "Nf6"),
        line("B20", "Sicilian Defense", "e4", "c5"),
        line("B27", "Sicilian Defense: Open", "e4", "c5", "Nf3"),
        line("B50", "Sicilian Defense: Classical", "e4", "c5", "Nf3", "d6"),
        line("C00", "French Defense", "e4", "e6"),
        line("B10", "Caro-Kann Defense", "e4", "c6"),
        line("B12", "Caro-Kann Defense: Advance", "e4", "c6", "d4", "d5"),
        line("B01", "Scandinavian Defense", "e4", "d5"),
        line("B02", "Alekhine Defense", "e4", "Nf6")
    )

    private fun normalize(san: String): String = san.trim().trimEnd('!', '?', '+', '#')

    /** Return the deepest opening line that matches the start of [sans]. */
    fun identify(sans: List<String>): OpeningInfo? {
        if (sans.isEmpty()) return null
        val normalized = sans.map(::normalize)
        var best: Line? = null
        for (opening in lines) {
            if (opening.moves.isEmpty()) continue
            if (normalized.size < opening.moves.size) continue
            if (normalized.subList(0, opening.moves.size) != opening.moves) continue
            if (best == null || opening.moves.size > best.moves.size) best = opening
        }
        return best?.let { OpeningInfo(it.eco, it.name) }
    }
}
