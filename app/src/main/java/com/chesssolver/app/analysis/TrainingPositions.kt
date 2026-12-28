package com.chesssolver.app.analysis

/**
 * Built-in training positions. The solution move is a SAN string that must be
 * legal in the FEN position; unit tests check every entry.
 */
data class TrainingPosition(
    val id: String,
    val fen: String,
    val solutionSan: String
)

val TRAINING_POSITIONS: List<TrainingPosition> = listOf(
    TrainingPosition(
        id = "back_rank_mate",
        fen = "6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1",
        solutionSan = "Ra8#"
    ),
    TrainingPosition(
        id = "scholar_mate",
        fen = "r1bqkbnr/pppp1ppp/2n5/4p3/2B1P3/5Q2/PPPP1PPP/RNB1K1NR w KQkq - 4 4",
        solutionSan = "Qxf7#"
    ),
    TrainingPosition(
        id = "smothered_mate",
        fen = "6rk/6pp/8/6N1/8/8/8/7K w - - 0 1",
        solutionSan = "Nf7#"
    ),
    TrainingPosition(
        id = "knight_fork",
        fen = "r3k3/8/8/1N6/8/8/8/4K3 w - - 0 1",
        solutionSan = "Nc7+"
    )
)
