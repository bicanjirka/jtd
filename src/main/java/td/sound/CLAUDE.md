# `td.sound`

- Sound decides nothing: it writes nothing the game reads. Whatever is to be heard leaves a mark or a count in the
  world, never a call to sound, but for a request in its queue: a refused payment, and what the dev panel asks for (a sound
  played, the files read again).
- A cue is a value in `Cue`, one read in `td.sound.listen`, a row in `CueRules` and its files in
  `src/main/resources/sound`; it never comes without its files.
- What is timed for the ear (a gap, a fade) is counted in samples, never in ticks.

## Listening

- `td.sound.listen` runs in the render pulse, right after the frame build, and keeps the rules of `td/ui/CLAUDE.md`,
  "Frames". Checkstyle finds a stream, a `forEach` or an `Optional.map`. Nothing finds these:
  - any other lambda or method reference;
  - a field that outlives the pulse: a reader is made anew for each;
  - an accessor that is not the game loop's to read. The import map lets a reader see the whole world.
- An enemy that has not entered, or is unborn, gives no entry: sound tells no more than the board shows.
