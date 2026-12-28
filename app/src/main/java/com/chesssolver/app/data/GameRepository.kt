package com.chesssolver.app.data

import com.chesssolver.app.chess.GameState
import com.chesssolver.app.chess.Pgn
import kotlinx.coroutines.flow.Flow

/**
 * Local library of saved games. Games are stored as PGN text in Room and
 * never leave the device.
 */
class GameRepository(private val dao: SavedGameDao) {

    fun observeSavedGames(): Flow<List<SavedGameEntity>> = dao.observeAll()

    suspend fun saveGame(game: GameState, title: String): Long {
        val pgn = Pgn.export(game)
        return dao.insert(
            SavedGameEntity(
                title = title.ifBlank { defaultTitle() },
                pgn = pgn,
                savedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteGame(id: Long) = dao.delete(id)

    fun loadGame(entity: SavedGameEntity): GameState = Pgn.toGame(entity.pgn)

    private fun defaultTitle(): String = "ChessSolver game"
}
