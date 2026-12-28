package com.chesssolver.app

import android.app.Application
import androidx.room.Room
import com.chesssolver.app.data.ChessSolverDatabase
import com.chesssolver.app.data.GameRepository
import com.chesssolver.app.data.SettingsStore

class ChessSolverApplication : Application() {
    val database: ChessSolverDatabase by lazy {
        Room.databaseBuilder(this, ChessSolverDatabase::class.java, "chesssolver.db").build()
    }

    val settings: SettingsStore by lazy { SettingsStore(this) }

    val gameRepository: GameRepository by lazy { GameRepository(database.savedGameDao()) }
}
