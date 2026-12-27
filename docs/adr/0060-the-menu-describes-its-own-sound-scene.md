# 0060. The menu describes its own sound scene, on the EDT

- Status: Accepted
- Date: 2026-12-27
- Amends: [0055](0055-a-sound-scene-is-described-then-played.md)

## Context
0055 has the game loop describe every sound scene, at each render pulse. The menu is heard too: it has a theme, and the place
whose card the pointer is on sounds. While it shows, no game loop runs and there is no world to read. What moves in the menu
is Swing's, on the EDT.

## Decision
- **The menu's scene is made on the EDT**, by `MenuSoundings`, of the places the menu shows, as plain values. It crosses to the
  sound thread as a game's does: `GameSound` holds the one scene that is heard behind one `volatile`, and hands on either the menu's or
  the level's, never both.
- **It is made as something in the menu moves, not by a pulse.** So a menu's scene stays as it is however old it is, where a
  game's that no longer comes is taken for one that is over.
- **From the click on a level until that level is heard**, the scene is of the way there (`MenuSoundings.leavingFor`), and the menu
  is not listened to, though it may still move.

## Consequences
- The sound thread knows nothing of who described a scene.
- What 0055 refuses stands: a level's scene is never built on the EDT, since that would read live state.

## Rejected
- *A render pulse that runs in the menu too*: a game loop with no game, only for sound.
- *Requests to start and stop the theme*: what a restart, a mute or a lost device leaves sounding would have to be handled at each of
  them, which 0055 spares.
