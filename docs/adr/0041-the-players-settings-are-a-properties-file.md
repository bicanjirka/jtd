# 0041. The player's settings are a properties file beside the saves

- Status: Retired 2026-12-08: one class's reason and one feature's wiring; `PlayerSettings`' Javadoc holds
  where the settings are kept and why, `docs/features/shipped/FEATURE-floating-damage-numbers.md` the switch
- Date: 2026-12-07

## Context
Floating damage numbers bring the game's first setting: Off, Auto or All, switched by a header button and the `n`
key, and kept between runs (`docs/features/shipped/FEATURE-floating-damage-numbers.md`, Q1 and Q2). Nothing was kept before
but dev saves, which go to `saves/` beside where the game was started (`DevSession`); their failures are logged and
shown, never fatal. The mode decides nothing in the game, and the UI is its only consumer: the board's frame build
reads it. `TowerDefense` is an accepted fan-out exception that should not grow, and the root package may not import
`td.ui` outside the files the layer map lists.

## Decision
- The header's `DamageNumbersSwitch` owns the current mode: its button and the `n` key both call `cycle()`, which
  reports the new mode through `onChoice`. `restore` shows and reports a kept choice the same way. It is a class of its
  own, beside `PanelHeader`, which lays it out and hands it out, so the header knows no more types than it did.
- The listener `TowerDefense` wires sets `DamageNumbers.setMode`, a bare `volatile` (an independent scalar), and keeps
  the mode's word.
- `td.PlayerSettings`, on the EDT, keeps string values in `saves/settings.properties` with `java.util.Properties`. A
  missing file keeps nothing, so the mode is Auto. A file that cannot be read or written is logged and play goes on;
  never a `GameStartupException`. A value already kept writes nothing.

## Consequences
- The choice follows the folder the game is started from, as dev saves do; `saves/` is already ignored by git.
- The second setting reuses `PlayerSettings`, and a settings menu, when it comes, shows the same values.
- `TowerDefense` names one more type, `PlayerSettings`, which names its own file (`inSaveFolder()`).

## Rejected
- *An owner beside `TransportControl` in the root package*: it could not name the mode's type, and the speed has an
  owner there because the game loop consumes it; the numbers' mode is consumed by the UI only.
- *The user's home folder*: the first file outside the game's folder, and a Driver pass would share and overwrite the
  player's real choice.
- *`java.util.prefs`*: the registry on Windows, not isolable in a test or a Driver pass.
- *The mode in a save*: it belongs to the player, not to a saved game.
- *A request the next tick consumes (ADR 0019)*: that is for commands that change game state; this changes none.
