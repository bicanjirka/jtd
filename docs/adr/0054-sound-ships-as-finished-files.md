# 0054. Sound ships as finished files beside their recipes; the build renders none

- Status: Accepted
- Date: 2026-12-23

## Context
All art is computed from vectors in the game ([0003](0003-frames-are-described-then-painted.md)), so sound computed the same
way looks like the consistent choice. The sounds come from three makers: effects and ambience from recipes in Python, music
from scores played by sampled instruments, and some sounds from a local model that takes text and a seed. What was found:

- Only the effects could be computed in the game. One sound ported to Java took 437 lines, about 380 of them a kernel that
  would have to keep in step with the Python one, which changes with every round of listening. The port draws other random
  numbers, so it plays another take than the one the owner approved. Computing 156 sounds was estimated at 9 minutes of one
  core, so a first start would need a cache on disk.
- The music needs its instruments (38 MB), and the model is a gated download. Neither is in the repository.
- A recipe from code and a score give the same bytes again, where that was tried. Of the model's 33 files of one round, 12
  were rendered again and came out sample for sample; the others were not tried. An Ogg encode gives other bytes each time.
- Encoding a short sound as Vorbis put a step at its start. The first set with its music is 15.2 MiB as shipped, in 152
  files; its music alone would take ten times its size as WAV.

## Decision
- **The finished files are committed** in `src/main/resources/sound`, beside the recipes in `docs/features/sound/recipes`.
  Neither the game nor the build renders a sound. Only what the owner kept by ear is committed.
- **`docs/features/sound/tools/ship.py` is the only way in.** It picks the kept take, names it, writes it, reads it back
  and writes the notices. Nobody copies, encodes or edits a file there by hand.
- **The committed file is the original** for every sound the model made and for every Ogg. It is never encoded or made anew
  from its recipe unless the owner kept a new take. `NOTICES.txt` keeps the checksum of each Ogg's source for that.
- **What sounds once is WAV**, 16 bit and mono, byte for byte the take that was approved. **Loops, ambience and music are Ogg
  Vorbis** at quality 5, and so are a long stereo sound that plays once, such as far thunder, and a boss's own sound of more
  than 2 s: the owner heard and kept those as that same Ogg.
- **Takes are found by name**, `<name>.<take>.<wav or ogg>`, numbered from 1 without a gap. No count stands in Java.
- **Not all audio is under the code's licence alone.** `NOTICES.txt` beside the files names the model's sounds and the sampled instruments
  with their terms; `NOTICE` and `README.md` point to it. `ship.py` refuses a licence it has no notice for.
- **The budget is 80 MiB** (the owner, 2026-12-26; it was 40). Think again when the committed sound passes 100 MiB, replaced versions counted, or when one level
  needs more than 25 MiB of its own.

0003 stands as it is: there are still no image files.

## Consequences
- What the owner approved is what plays, and a build needs only the JDK and Maven, as before.
- These are the game's first binary files. A change to one cannot be read in a diff, and every replaced version stays in the
  history for good.
- A sound is changed by changing its recipe, having the new take kept and shipping it, never in the committed file.
- `ship.py` needs the takes themselves, which only the worktree they were made in has. Every other worktree has the shipped
  files alone.

## Rejected
- *Computing the effects in the game, as the art is drawn*: the figures above; and the music and the model's sounds would be
  files with a decoder all the same. It could win if the kernel stood still over a whole level's rounds, the full port
  rendered in a few seconds and the owner approved Java's takes by ear.
- *Rendering in the build*: every build would need Python, FluidSynth, the instruments and the gated model, and gives the
  same sound only with identical tools. It could win if the renderer became a Maven dependency.
- *Everything as WAV*: ten times the size for the music.
- *FLAC*: 26.0 MB against 8.9 as Ogg for the six stems tried, and it needs a decoder of our own.
- *MP3*: gaps in loops.
- *Git LFS*: another tool for every clone.
- *A count of takes in Java*: it goes stale with every take that is kept.
