package com.chesssolver.app.ui

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chesssolver.app.ChessSolverApplication
import com.chesssolver.app.R
import com.chesssolver.app.analysis.AnalysisResult
import com.chesssolver.app.analysis.GameReview
import com.chesssolver.app.analysis.GameReviewer
import com.chesssolver.app.analysis.LocalEngine
import com.chesssolver.app.analysis.TrainingPosition
import com.chesssolver.app.chess.GameState
import com.chesssolver.app.chess.Pgn
import com.chesssolver.app.chess.PieceType
import com.chesssolver.app.data.AppSettings
import com.chesssolver.app.data.SavedGameEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AnalysisUiState {
    data object Idle : AnalysisUiState
    data object Running : AnalysisUiState
    data class Done(val result: AnalysisResult) : AnalysisUiState
    data class Error(val messageRes: Int) : AnalysisUiState
}

sealed interface ReviewUiState {
    data object Idle : ReviewUiState
    data class Running(val done: Int, val total: Int) : ReviewUiState
    data class Done(val review: GameReview) : ReviewUiState
    data class Error(val messageRes: Int) : ReviewUiState
}

/**
 * Holds all screen state for ChessSolver: the free-play board, the analysis
 * board, engine output, game review, saved games and settings.
 */
class ChessViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ChessSolverApplication
    private val repository = app.gameRepository

    val settings: StateFlow<AppSettings> = app.settings.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val savedGames: StateFlow<List<SavedGameEntity>> = repository.observeSavedGames()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    var board: BoardUiState by mutableStateOf(BoardUiState())
        private set

    var analysisBoard: BoardUiState by mutableStateOf(BoardUiState())
        private set

    var analysisState: AnalysisUiState by mutableStateOf(AnalysisUiState.Idle)
        private set

    var reviewState: ReviewUiState by mutableStateOf(ReviewUiState.Idle)
        private set

    var reviewBoard: BoardUiState by mutableStateOf(BoardUiState())
        private set

    var reviewPgn: String by mutableStateOf("")
        private set

    var noticeRes: Int? by mutableStateOf(null)
        private set

    private var autoAnalyse: Boolean = false
    private var analysisJob: Job? = null
    private var reviewJob: Job? = null

    // ---------------------------------------------------------------- Board

    fun onBoardClick(square: Int) {
        board = BoardInteraction.tap(board, square)
    }

    fun onBoardPromotion(type: PieceType) {
        board = BoardInteraction.choosePromotion(board, type)
    }

    fun cancelBoardPromotion() {
        board = BoardInteraction.cancelPromotion(board)
    }

    fun undoBoard() {
        board = BoardInteraction.undo(board)
    }

    fun redoBoard() {
        board = BoardInteraction.redo(board)
    }

    fun flipBoard() {
        board = BoardInteraction.flip(board)
    }

    fun jumpBoard(cursor: Int) {
        board = BoardInteraction.jumpTo(board, cursor)
    }

    fun newBoardGame() {
        board = BoardInteraction.newGame(board)
    }

    fun loadBoardFen(fen: String): Boolean {
        return try {
            board = BoardInteraction.loadFen(board, fen)
            true
        } catch (_: Exception) {
            noticeRes = R.string.notice_fen_invalid
            false
        }
    }

    fun importBoardPgn(pgn: String): Boolean {
        return try {
            val game = Pgn.toGame(pgn)
            if (game.moves.isEmpty()) {
                noticeRes = R.string.notice_pgn_invalid
                return false
            }
            board = BoardInteraction.loadGame(board, game)
            noticeRes = R.string.notice_pgn_imported
            true
        } catch (_: Exception) {
            noticeRes = R.string.notice_pgn_invalid
            false
        }
    }

    fun playTrainingPosition(position: TrainingPosition): Boolean {
        return try {
            board = BoardInteraction.loadFen(BoardUiState(orientationWhite = board.orientationWhite), position.fen)
            true
        } catch (_: Exception) {
            noticeRes = R.string.notice_fen_invalid
            false
        }
    }

    fun saveBoardGame() {
        if (board.game.moves.isEmpty()) {
            noticeRes = R.string.notice_save_empty
            return
        }
        val game = board.game
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repository.saveGame(game, "") }
                noticeRes = R.string.notice_game_saved
            } catch (_: Exception) {
                noticeRes = R.string.notice_save_failed
            }
        }
    }

    fun loadSavedGame(entity: SavedGameEntity, forAnalysis: Boolean = false): Boolean {
        return try {
            val game = repository.loadGame(entity)
            if (forAnalysis) {
                analysisBoard = BoardInteraction.loadGame(analysisBoard, game)
                autoAnalyse = true
                analysePosition()
            } else {
                board = BoardInteraction.loadGame(board, game)
                noticeRes = R.string.notice_game_loaded
            }
            true
        } catch (_: Exception) {
            noticeRes = R.string.notice_pgn_invalid
            false
        }
    }

    fun deleteSavedGame(id: Long) {
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.deleteGame(id) } }
        }
    }

    // ------------------------------------------------------------- Analysis

    fun onAnalysisClick(square: Int) {
        val updated = BoardInteraction.tap(analysisBoard, square)
        if (updated != analysisBoard) {
            analysisBoard = updated
            if (autoAnalyse && updated.pendingPromotion == null) analysePosition()
        }
    }

    fun onAnalysisPromotion(type: PieceType) {
        analysisBoard = BoardInteraction.choosePromotion(analysisBoard, type)
        if (autoAnalyse) analysePosition()
    }

    fun cancelAnalysisPromotion() {
        analysisBoard = BoardInteraction.cancelPromotion(analysisBoard)
    }

    fun undoAnalysis() {
        analysisBoard = BoardInteraction.undo(analysisBoard)
        if (autoAnalyse) analysePosition()
    }

    fun redoAnalysis() {
        analysisBoard = BoardInteraction.redo(analysisBoard)
        if (autoAnalyse) analysePosition()
    }

    fun flipAnalysis() {
        analysisBoard = BoardInteraction.flip(analysisBoard)
    }

    fun jumpAnalysis(cursor: Int) {
        analysisBoard = BoardInteraction.jumpTo(analysisBoard, cursor)
        if (autoAnalyse) analysePosition()
    }

    fun newAnalysisGame() {
        analysisBoard = BoardInteraction.newGame(analysisBoard)
        analysisState = AnalysisUiState.Idle
        autoAnalyse = false
    }

    fun loadAnalysisFen(fen: String): Boolean {
        return try {
            analysisBoard = BoardInteraction.loadFen(analysisBoard, fen)
            if (autoAnalyse) analysePosition() else {
                analysisState = AnalysisUiState.Idle
            }
            true
        } catch (_: Exception) {
            noticeRes = R.string.notice_fen_invalid
            false
        }
    }

    fun loadPositionForAnalysis(fen: String) {
        analysisBoard = BoardInteraction.loadFen(BoardUiState(orientationWhite = analysisBoard.orientationWhite), fen)
        autoAnalyse = true
        analysePosition()
    }

    fun analysePosition() {
        val snapshot = analysisBoard
        val currentSettings = settings.value
        autoAnalyse = true
        analysisJob?.cancel()
        analysisState = AnalysisUiState.Running
        analysisJob = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.Default) {
                    LocalEngine.analyse(
                        position = snapshot.position,
                        depth = currentSettings.engineDepth,
                        timeMs = currentSettings.engineTimeMs,
                        historySans = snapshot.game.sans.take(snapshot.game.cursor),
                        candidateCount = 5
                    )
                }
                analysisState = AnalysisUiState.Done(result)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                analysisState = AnalysisUiState.Error(R.string.analysis_failed)
            }
        }
    }

    fun stopAnalysis() {
        analysisJob?.cancel()
        analysisJob = null
        autoAnalyse = false
        analysisState = AnalysisUiState.Idle
    }

    fun playAnalysisMove(move: com.chesssolver.app.chess.Move) {
        analysisBoard = BoardInteraction.playMove(analysisBoard, move)
        if (autoAnalyse) analysePosition() else analysisState = AnalysisUiState.Idle
    }

    fun playBestMove() {
        val result = (analysisState as? AnalysisUiState.Done)?.result ?: return
        result.bestMove?.let { playAnalysisMove(it) }
    }

    fun playCandidate(index: Int) {
        val result = (analysisState as? AnalysisUiState.Done)?.result ?: return
        result.candidates.getOrNull(index)?.let { playAnalysisMove(it.move) }
    }

    // --------------------------------------------------------------- Review

    fun updateReviewPgn(text: String) {
        reviewPgn = text
    }

    fun useBoardGameForReview() {
        reviewPgn = Pgn.export(board.game)
    }

    fun startReview() {
        reviewJob?.cancel()
        val text = reviewPgn.ifBlank { Pgn.export(board.game) }
        val game: GameState = try {
            Pgn.toGame(text)
        } catch (_: Exception) {
            reviewState = ReviewUiState.Error(R.string.notice_pgn_invalid)
            return
        }
        if (game.moves.isEmpty()) {
            reviewState = ReviewUiState.Error(R.string.review_no_game)
            return
        }
        val total = minOf(game.moves.size, GameReviewer.MAX_REVIEWED_PLIES)
        reviewState = ReviewUiState.Running(done = 0, total = total)
        reviewBoard = BoardInteraction.loadGame(BoardUiState(), game)
        reviewJob = viewModelScope.launch {
            try {
                val review = withContext(Dispatchers.Default) {
                    GameReviewer.review(
                        game = game,
                        depth = GameReviewer.REVIEW_DEPTH,
                        timePerMoveMs = GameReviewer.REVIEW_TIME_MS
                    ) { done, totalPlies ->
                        withContext(Dispatchers.Main) {
                            if (reviewState is ReviewUiState.Running) {
                                reviewState = ReviewUiState.Running(done = done, total = totalPlies)
                            }
                        }
                    }
                }
                reviewState = ReviewUiState.Done(review)
                reviewBoard = BoardInteraction.loadGame(BoardUiState(), game)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                reviewState = ReviewUiState.Error(R.string.review_failed)
            }
        }
    }

    fun cancelReview() {
        reviewJob?.cancel()
        reviewJob = null
        reviewState = ReviewUiState.Idle
    }

    fun selectReviewPly(ply: Int) {
        reviewBoard = BoardInteraction.jumpTo(reviewBoard, ply)
    }

    fun useBoardGameForAnalysis() {
        analysisBoard = BoardInteraction.loadGame(analysisBoard, board.game)
        autoAnalyse = true
        analysePosition()
    }

    // ------------------------------------------------------------- Settings

    fun setTheme(value: String) = launchSetting { app.settings.setTheme(value) }

    fun setLanguage(value: String) {
        viewModelScope.launch {
            app.settings.setLanguage(value)
            val tags = if (value == "auto") "" else value
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tags))
        }
    }

    fun setBoardTheme(value: String) = launchSetting { app.settings.setBoardTheme(value) }
    fun setShowHints(value: Boolean) = launchSetting { app.settings.setShowHints(value) }
    fun setHighlightLastMove(value: Boolean) = launchSetting { app.settings.setHighlightLastMove(value) }
    fun setShowCoordinates(value: Boolean) = launchSetting { app.settings.setShowCoordinates(value) }
    fun setReducedMotion(value: Boolean) = launchSetting { app.settings.setReducedMotion(value) }
    fun setEngineDepth(value: Int) = launchSetting { app.settings.setEngineDepth(value) }
    fun setEngineTimeMs(value: Long) = launchSetting { app.settings.setEngineTimeMs(value) }

    private fun launchSetting(block: suspend () -> Unit) {
        viewModelScope.launch { runCatching { block() } }
    }

    fun clearNotice() {
        noticeRes = null
    }

    override fun onCleared() {
        analysisJob?.cancel()
        reviewJob?.cancel()
        super.onCleared()
    }
}
