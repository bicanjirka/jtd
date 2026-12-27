# `td.sound`

- Sound decides nothing: it writes nothing the game reads. Whatever is to be heard leaves a mark or a count in the
  world, never a call to sound, but for a request in its queue: a refused payment, and what the dev panel asks for (a sound
  played, the files read again).
- The menu has no world and no pulse: its scene is made on the EDT of the places it shows (`MenuSoundings`, ADR 0060).
- A cue is a value in `Cue`, one read in `td.sound.listen`, a row in `CueRules` and its files in
  `src/main/resources/sound`; it never comes without its files.
- What is timed for the ear (a gap, a fade) is counted in samples, never in ticks.

## Listening

- `td.sound.listen` runs in the render pulse, right after the frame build, and keeps the rules of `td/ui/CLAUDE.md`,
  "Frames". Checkstyle finds a stream, a `forEach` or an `Optional.map`. Nothing finds these:
  - any other lambda or method reference;
  - a field that outlives the pulse: a reader is made anew for each;
  - an accessor that is not the game loop's to read. The import map lets a reader see the whole world.
- An enemy that has not entered, or is unborn, gives no entry: sound tells no more than the board shows. The one exception is a
  boss whose approach is heard (`BossMoment.APPROACH`).

### A boss's own sounds

- What every boss has (its arrival, a phase by its number, its end) is a line in `BossCues`. What only one has is a line in a
  `BossReader` of its own, named in `BossReaders` for each body it reads. No boss is named in `BossSoundings`
  but the one whose fight goes on in another body. The rows of every table stand by the alphabet.
- What they replace falls silent in that body's row of `EnemyVoices`, in the same commit: a moment is told once.
- A wind-up is a loop that stands while the cast is wound up, so that it stops as the cast is broken.
- A mark told while the game may turn into the next phase is told for the phase that shows: `MobPhase.reached()` is ahead of the
  board until the break.
- Its moments are brought about by a script of its own over `PlayedBoss` (the skill `jtd-sound`), and its list is read cue by cue.
