# Privacy notes

ChessSolver is an offline chess analysis and learning app. This document
describes the actual behaviour of the current source code.

- The app declares **no Android permissions**. It has no `INTERNET` permission,
  so it cannot send or receive network data on its own.
- No account, sign-in, cloud sync or analytics SDK is included.
- No advertising SDK is included.
- Saved games are stored as PGN text in a local Room database
  (`chesssolver.db`) on the device.
- Settings (theme, board colours, language, board hints, engine depth, time
  limit) are stored locally with Preferences DataStore
  (`chesssolver_settings`).
- All chess analysis, game review and opening identification runs on the
  device with the built-in engine. Positions, games and analysis results are
  not uploaded anywhere.
- The clipboard is used only when the user taps a copy action (copy FEN or
  copy PGN). The app does not read the clipboard on its own.
- Text that the user pastes into the PGN field stays in the app's memory and
  is only parsed locally.
- Local data is removed when the user clears the app's storage or uninstalls
  the app.

External UCI engines (for example Stockfish) are not bundled and not
connected, so no external engine process is started and no engine data leaves
the device.
