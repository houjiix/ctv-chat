# ChessSolver ♟️

**Chess Analysis & Learning** · Android · Kotlin · Jetpack Compose · Material 3

ChessSolver is an offline Android chess analysis and learning application. It
contains a complete chess rules implementation, an original on-device engine,
an interactive board, a game review mode and a small set of training
positions. The interface is written in Kotlin with Jetpack Compose and
Material 3.

ChessSolver is intended for study and practice: analysing positions, reviewing
your own games and learning from explained mistakes. It is not a cheating
tool. The app has no live-game integration, no overlays, no hidden assists and
no network permission.

---

## Features

### Implemented

**Chess rules (`com.chesssolver.app.chess`)**

- Complete legal move generation: normal moves, captures, pawn double pushes,
  en passant, castling (with all legality checks), promotion to queen, rook,
  bishop or knight.
- Check, checkmate and stalemate detection.
- Immutable `Position` with FEN import and export. Invalid FEN input is
  rejected with a readable error.
- Standard Algebraic Notation (SAN) with check, checkmate and disambiguation
  suffixes, and a SAN parser.
- PGN import and export. Import handles tag pairs, comments in braces, line
  comments, NAGs, nested variations (skipped) and result tokens. Export writes
  tags, move numbers, result and `SetUp`/`FEN` for non-standard starts.
- Undo, redo and branching: a new move after undo drops the old continuation.

**Interactive board**

- 8×8 board with coloured squares, piece glyphs, selected-square highlight,
  legal-target dots and capture rings, last-move highlight, check marker and
  optional coordinates.
- Tap a piece, tap a target square to move. Promotion opens a piece chooser.
- Undo, redo, board flip, move history with clickable plies.
- FEN load and copy, PGN import and export, copy PGN, save game.
- Three board colour themes (green, brown, blue) and light/dark/system app
  themes.

**Analysis**

- Position analysis with the local engine: best move, evaluation in
  centipawns or mate distance, up to five candidate moves with scores and
  short variations, principal variation, search depth, node count, time and an
  honest note when the time limit stopped the search early.
- Evaluation bar and evaluation pills (White point of view for the position,
  side-to-move point of view for candidate moves).
- Move explanations built from real board facts: captures, checks, checkmate,
  castling, promotion, en passant, forks (two or more attacked pieces),
  centre control and development.
- Opening identification from a small built-in list of common opening lines.
- Engine status panel that separates the working local engine from the
  planned external engine integration.

**Game review**

- Review a PGN game or the current board game move by move.
- Classification of each move as Best, Good, Inaccuracy, Mistake or Blunder
  from the engine score loss of the played move.
- Per-player accuracy estimate and counts of each move quality.
- Review board: tap any move to see its position, expand it to see the
  engine's preferred move, a short best line and move explanations.
- Progress display and cancel support. Games are reviewed up to 100
  half-moves.

**Learning**

- Four built-in training positions with verified solutions: back-rank mate,
  Scholar's mate, smothered mate and a knight fork. Each can be opened on the
  board for practice or loaded into Analysis.
- Saved-game library stored locally (Room), with open, analyse and delete
  actions.

**Interface and platform**

- Five destinations: Home, Analysis, Board, Review and Settings.
- English, French and Arabic resources, with Android per-app language support
  and right-to-left support for Arabic.
- Settings for theme, board colours, legal-move hints, last-move highlight,
  coordinates, reduced motion, engine depth, time limit and language.
- No permissions in the manifest and no network code. Everything runs offline.

### Partially implemented

- **External UCI engine integration.** `analysis/uci/UciProtocol.kt` contains
  pure text helpers for the UCI protocol (`uci`, `isready`, `setoption`,
  `position`, `go`, `info` parsing and `bestmove` parsing) and unit tests for
  them. No engine binary is bundled, no engine process is started and the
  Analysis screen does **not** use UCI. This layer is architecture only.
- **Opening identification.** `OpeningBook` is a small pattern list of about
  30 common opening lines, not a full ECO/opening database. It only knows the
  exact SAN sequences in the list.
- **Move explanations.** Explanations come from rule-based board facts and
  engine scores. The app does not generate free-form natural-language
  commentary.
- **Game review.** The review uses the local engine at fixed depth 2 and
  350 ms per move for speed, compares the played move with the engine's best
  move and derives an accuracy estimate from score loss. It is a training
  guide, not an official or grandmaster-level review.
- **Piece graphics.** Pieces use Unicode chess glyphs rendered with the
  system serif font, coloured for White and Black. They do not use custom
  drawn piece artwork.

### Planned (not implemented)

- Connecting a real external UCI engine (for example Stockfish) through the
  existing protocol helpers. Stockfish is GPLv3 software and is not bundled.
- A larger opening database with names, ECO codes and transposition handling.
- More training positions and interactive tactical puzzles with validation
  against the expected solution.
- Saving and reloading full review reports (only the game PGN is saved today).
- Share-sheet for PGN export (copy to clipboard is implemented).
- Tablets/foldables layout with a side-by-side board and analysis panel.

---

## How it works

1. **The user enters or loads a position.** The user plays moves on the
   board, loads a FEN string, imports a PGN game, opens a saved game or picks
   a training position.
2. **The position is stored as structured chess data.** `Position` holds a
   64-square board, side to move, castling rights, en passant square,
   half-move clock and full-move number. It converts to and from FEN.
3. **The rules layer validates moves and the board state.**
   `MoveGenerator` creates pseudo-legal moves, filters them by applying each
   move and checking whether the own king is attacked, and handles castling
   legality. `MoveMaker` applies a move and updates castling rights, en
   passant and move counters. `San` and `Pgn` translate between moves and
   text.
4. **The analysis engine evaluates the position.** `LocalEngine` calls
   `SearchEngine`, which runs iterative-deepening negamax with alpha-beta
   pruning, capture-first move ordering and a quiescence search. Leaf
   positions are scored by `Evaluation` (material, piece-square tables,
   bishop pair, pawn structure).
5. **Scores and candidate moves are returned.** Every legal root move is
   searched with a full window at the completed depth, then ranked. Scores
   are returned in White's point of view. Mate scores are converted to a mate
   distance in moves. The search respects the configured depth and time
   limit; if the time limit stops a deeper iteration, the result of the last
   completed depth is used and marked as truncated.
6. **The interface shows analysis and explanations.** The Analysis screen
   displays the evaluation bar, best move, candidate list, principal
   variation, search statistics and the opening name. `MoveExplainer` turns
   board facts into localised sentences. The Review screen uses the same
   engine once per played move to compare the played move with the best move
   and to classify mistakes.

All of this runs on the device. No move, position or evaluation is sent over
a network.

---

## Architecture

ChessSolver keeps the chess logic, analysis and Android interface separate.

```
app/src/main/java/com/chesssolver/app/
├── ChessSolverApplication.kt     Application: database, settings, repository
├── MainActivity.kt               Single-Activity host, applies saved language
├── chess/                        Pure Kotlin chess domain (no Android imports)
│   ├── Piece.kt                  Color, PieceType, Piece, square helpers
│   ├── Move.kt                   Move, UCI text, GameResult
│   ├── Position.kt               Board state, FEN, MoveMaker.applyMove
│   ├── MoveGenerator.kt          Legal moves, attacks, check/mate/stalemate
│   ├── San.kt                    SAN formatting and parsing
│   ├── Pgn.kt                    PGN import and export
│   └── GameState.kt              Snapshots, cursor, undo/redo/redo branching
├── analysis/                     Evaluation, search, review (pure Kotlin)
│   ├── Evaluation.kt             Static evaluation in centipawns
│   ├── SearchEngine.kt           Negamax, alpha-beta, quiescence, ranking
│   ├── AnalysisModels.kt         AnalysisResult, CandidateMove, score helpers
│   ├── LocalEngine.kt            Public local engine entry point
│   ├── OpeningBook.kt            Small SAN-sequence opening identifier
│   ├── MoveExplainer.kt          Factual explanations for moves/positions
│   ├── ReviewModels.kt           MoveQuality, MoveReview, GameReview
│   ├── GameReviewer.kt           Move-by-move review and accuracy estimate
│   ├── TrainingPositions.kt      Built-in training FEN positions
│   └── uci/UciProtocol.kt        UCI text helpers (not connected)
├── data/                         Local persistence
│   ├── SettingsStore.kt          Preferences DataStore settings
│   ├── SavedGames.kt             Room entity, DAO and database
│   └── GameRepository.kt         Save, delete, load saved PGN games
└── ui/                           Jetpack Compose interface
    ├── ChessSolverApp.kt         Theme, Scaffold, bottom navigation
    ├── ChessViewModel.kt         Screen state and coroutine jobs
    ├── BoardUiState.kt           Board presentation state and BoardInteraction
    ├── theme/Theme.kt            Material 3 colour schemes, typography, board themes
    ├── components/               ChessBoard, promotion dialog, cards, eval bar,
    │                             move history, explanation list, shared widgets
    └── screens/                  Home, Analysis, Board, Review, Settings
```

### Layers and data flow

- **Rules layer (`chess`)** has no Android dependencies. It is deterministic
  and covered by unit tests, including perft counts for the start position,
  Kiwipete and an en passant position.
- **Analysis layer (`analysis`)** depends only on `chess` (and coroutines for
  the cancellable review loop). `Evaluation` scores positions,
  `SearchEngine` searches, `LocalEngine` produces `AnalysisResult`, and
  `GameReviewer` produces `GameReview`.
- **Data layer (`data`)** stores settings in DataStore and saved games as PGN
  in Room. Games stay on the device.
- **Interface layer (`ui`)** contains no chess rules. `ChessViewModel` owns the
  state (`board`, `analysisBoard`, `analysisState`, `reviewState`, `settings`,
  `savedGames`) and runs engine work on `Dispatchers.Default`. Screens call
  view-model functions and render immutable state. `BoardInteraction` holds
  the pure tap/selection/promotion logic for a board.
- **Engine integration.** `LocalEngine` is the only engine used by the UI. A
  UCI text layer exists for a future external engine, clearly separated and
  not connected. Engine descriptions include an `available` flag so the
  interface can show planned engines as unavailable without pretending they
  work.

### Engine details and limits

- Search: iterative deepening from depth 1 to the configured depth (2, 3 or
  4 in Settings), negamax with alpha-beta pruning, MVV-LVA capture ordering,
  promotions first, and a six-ply quiescence search on captures, promotions
  and check evasions. There is no transposition table, no endgame tablebase
  and no pawn hash.
- Evaluation: material values (pawn 100, knight 320, bishop 330, rook 500,
  queen 900), piece-square tables, bishop pair (+30), doubled pawns (-12 per
  extra pawn) and isolated pawns (-15). The piece-square tables are the
  widely published simplified evaluation tables by Tomasz Michniewski, a
  public chess-programming reference; they are credited in the source file.
- Mate scores use a large sentinel value minus the ply distance and are
  shown as `#N`.
- Strength: the engine plays reasonable club-level tactics at depth 3–4 and
  finds short mates and simple captures. It is not Stockfish and does not
  play at master level.

---

## Installation and development

### Requirements

- Android Studio with Android SDK Platform 36 and Build Tools installed.
- JDK 17 or newer (JDK 21 is suitable).
- Network access for the first Gradle synchronisation to download Android
  Gradle Plugin, Kotlin and AndroidX artifacts.

### Open the project

1. Open Android Studio and choose **Open**.
2. Select this project folder (the folder that contains `settings.gradle.kts`).
3. Let Gradle synchronise. The project uses Gradle 8.13, Android Gradle
   Plugin 8.13.0, Kotlin 2.3.0, Compose BOM 2026.04.01, compile SDK 36 and
   minimum SDK 26.
4. Choose the `app` run configuration and a device or emulator with Android
   8.0 (API 26) or newer.

You do not need to edit the package name, application ID or manifest. They are
already set to `com.chesssolver.app` (debug builds use `com.chesssolver.app.debug`).

### Build and test from a terminal

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

On Windows use `gradlew.bat` with the same task names. Building an APK is an
optional developer action. This project is delivered as source code and no
APK is published.

### About the Gradle launcher

The repository includes `gradlew` and `gradlew.bat` bootstrap scripts instead
of the official Gradle Wrapper JAR. The scripts use a local Gradle 8.13 if it
is available, otherwise they download the official Gradle 8.13 distribution
and run it. Android Studio can import and build the project normally. To add
the official wrapper on a machine with Gradle installed, run
`gradle wrapper --gradle-version 8.13`.

### Tests

Unit tests live in `app/src/test/java/com/chesssolver/app/`:

- `chess/ChessRulesTest.kt`: perft counts, FEN round trip and validation,
  castling, en passant, promotion, checkmate/stalemate, SAN disambiguation,
  undo/redo branching, PGN round trip, PGN comments/variations/NAGs and
  illegal PGN handling.
- `analysis/EngineTest.kt`: evaluation symmetry and material, mate-in-one
  detection for training positions, knight fork search, candidate legality,
  opening book, evaluation text, explanation facts, UCI text parsing and a
  Scholar's mate review that checks the blunder classification.

Instrumentation test dependencies are declared, but no device or emulator
tests were written.

Verified during the transformation: `gradle :app:testDebugUnitTest` passed
(26 tests, 0 failures) and `gradle :app:assembleDebug` built a debug APK on a
Linux machine with Temurin JDK 21, Gradle 8.13 and Android SDK Platform 36.
The app was not launched on a device or emulator, so the interface was not
observed at runtime. The debug APK produced by that check is a local,
git-ignored build output and is not part of this repository or any release.

---

## Contributors and acknowledgements

### Project Creator & Developer

**Houjix**

- Instagram: [https://instagram.com/houjix_/](https://instagram.com/houjix_/)

Houjix is the creator and maintainer of the project and is responsible for
its design, direction and final code.

### AI Development Assistance

**Freebuff**

Freebuff assisted with providing development sources, technical references
and building/testing an APK during an earlier experimental phase. Coding
assistance was used for the ChessSolver transformation as well, including
the chess rules layer, the local engine, the Compose interface, unit tests
and documentation.

AI assistance is not human authorship. Project ownership, creative
direction and final responsibility stay with Houjix.

### Technical references and third-party components

- Piece-square tables: simplified evaluation function tables by Tomasz
  Michniewski, a widely published chess-programming reference. The
  implementation was rewritten for this project.
- Chess piece symbols: Unicode chess glyphs (U+265A–U+265F), rendered with
  the device font.
- AndroidX, Jetpack Compose, Material 3, Room, DataStore: Apache License 2.0.
- Material Icons (extended): Apache License 2.0.
- Kotlin and the Kotlin Gradle plugin: Apache License 2.0.
- JUnit 4: Eclipse Public License 1.0.

### Original project history

ChessSolver was built by transforming an earlier Android Studio project
named **CINEMA TV** that was created in November 2026. The Git commit dates
and history of that project were kept unchanged. The cinema, streaming and
TV catalogue features, dependencies and resources were removed and replaced
by the chess application described here. The original MIT copyright notice is
kept in `LICENSE`.

---

## Development status and distribution

ChessSolver has undergone experimental development and source-code
restructuring. An earlier experimental APK was built for testing purposes.
However, it is not currently being distributed. The experimental release was
deleted, and no public APK release is available.

The project is currently focused on source-code development and
documentation. The current source tree builds a debug APK when compiled, but
no APK or app bundle is part of this repository and no release is published.
Do not treat this repository as a published or supported binary release.

---

## Legal and licensing information

- **Project license:** MIT License. See [LICENSE](LICENSE). The original
  `Copyright (c) 2026 CINEMA TV contributors` notice is preserved, and a
  ChessSolver copyright line was added for the transformed work.
- **Original engine code:** the chess rules, search, evaluation and review
  code in this repository was written for ChessSolver. No Stockfish, Lc0 or
  other engine code or binary is included.
- **Stockfish / UCI engines:** not bundled. Stockfish is distributed under
  the GNU General Public License v3. Any future integration must respect that
  license and ship the required notices and source offer.
- **No copyrighted media:** the streaming catalogue, TVmaze and Internet
  Archive integrations and all streaming code from the earlier project were
  removed.
- **No live-game cheating features:** ChessSolver does not connect to online
  games, does not read other apps, does not draw overlays and does not
  bypass platform rules.

---

## Privacy

See [PRIVACY.md](PRIVACY.md). In short: no permissions, no network, no
account, no ads, no analytics. Settings and saved games stay on the device.

---

## Build verification status

See [BUILD-REPORT.txt](BUILD-REPORT.txt) for the exact checks that were run,
their results, and what could not be checked in the build environment.
