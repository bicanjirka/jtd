# `td.ui.hud`

- Components are built once and shown, hidden or refreshed, never rebuilt per level (a `CardLayout` for menu and
  board, overlays toggled by visibility, `PanelWaveInfo` and `PanelUpgradeTree` toggled in one cell).
- A panel talks upward through a `Runnable` or `Consumer` setter with a no-op default (`ResultsOverlay.onBackToMenu`),
  never by reaching for the frame or a sibling panel.
- A `Panel*` preview reuses the board's painters (`PanelEnemy` → `EnemyPainter.paintEnemies`), never a copy of its own.
- The board zooms only in the view: board pixels never change with the window, and a pointer becomes a board pixel
  only through `GameBoard.boardPixelAt`. The board begins `GameBoard.headroom()` down its component.
- An overlay's translucency is painted in `paintComponent`: an alpha background on an opaque component doesn't blend.
