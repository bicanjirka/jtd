# Music: the standard, and how a piece is lifted to it

**The Monolith's fight (`mus.monolith`, round 44) is the owner's measure for boss music**, and for how clean any music of jTD sounds (2026-12-30: far clearer, pure, full of
energy). Its recipe is `recipes/M6/monolith_lift.py`, version `night`; what it was lifted from is `recipes/M6/monolith.py`. Read both before a boss's music is written or lifted.

The standard is how clear, deep and alive a piece is, **not its style**. Another boss keeps its own genre, tempo and instruments, by its lore and the owner's order: no psytrance
kick for a tavern, no acid where none was asked for.

## The thinking, in the order it was done

1. **Settle what must not change.** The owner liked the track, so tune, riffs, tempo, bars, stem lengths and the growth from phase to phase stayed, and claims in the score prove it
   (`same_tune`). It also meant no change in the game's code. "Lift it" is an order about sound, groove and depth, not a leave to compose anew.
2. **Measure the old piece before having an idea.** The wish was "clear" and "pulsing"; the figures said what that lacked here: the level between two bass notes hardly fell, the kick had
   nothing on top, all over 1 kHz lay 22 to 31 dB under the whole, and the cellos and the acid did not move with the beat. Every change answers one of these or a wish of the owner's.
3. **Read how the style is made**, and take from it what several sources agree on and what answers a measured fault. Guides contradict each other in their numbers: a number is a start
   for the measuring, not a rule. Where the sources were silent, that was said and decided here.
4. **Foundation first, ornament last:** kick and bass, then what steps aside for them, then hats and hands, then the new voices, then what leads over between the parts.
5. **Two versions that share all but one named direction**, at equal loudness (within 0.1 LU), beside the old piece joined the same way. The louder one always seems the better.
6. **Balance by figures, in seconds,** with `recipes/music/balance.py`, not by rendering the whole again for each level.
7. **Hear it where it plays:** the stems in a real fight through the game's mixer (`PREVIEW.md`, "To try a take in the game's mix").
8. **A blind judge, then all of its findings worked in**, measured again by the judge's own yardstick and not by a kinder one.

## What makes it clear

- **Everything has a place and leaves the others theirs.** Only kick and bass live under 100 Hz, in the middle; each other part has a highpass (110 to 330 Hz here). Before a part is made
  louder, look for what covers it.
- **Silence between notes is what clarity and pulse are made of.** A bass note closes before the next begins (`made.roller`, its `daylight_ms`), the kick fades out as the first of them
  comes (`made.punch`, its `gone`).
- **What repeats is the same each time:** a kick and a bass note draw nothing at random and begin at the same point of their wave, so every one of them hits alike.
- **Drive only what lies over the bass.** The tone under some 160 Hz stays a clean sine; the harmonics over it are driven, so the bass is heard on a small speaker too.
- **Harmonics that all start together stand up as a spike** once a cycle: heard as a crackle, flagged as CLICK, and it eats headroom. Give each a fixed phase of its own
  (`made.bite`, its `spread`). Less drive did not cure it.
- **Clear is not thin.** What rose is the range from 0.5 to 5 kHz and the air over 9 kHz, from a bite on the bass, brighter acid and open hats, while the owner's dislike of high and thin sounds held: nothing bare up there.

## What makes it pulse

- **All but kick and bass step aside for the kick** (`everywhere`, `Aside`, `made.Ducked`), each by its own depth: pads much, the riffs that must stay heard little.
- **The bass line moves:** an octave or a passing note at the end of every second or fourth bar, a run at the end of eight, each sixteenth of a beat a little louder than the one before.
- **Something changes every four to eight bars**, and a filter opens through the whole phase: a loop that stands still tires.
- **Hands and hats lean forward**: soft on the kick, louder after it, left and right in turn; a fill in triplets where the kick leaves a beat out.

## What gives it depth

Three planes: kick, bass and tune near and nearly dry; the answers to the sides with crossing echoes; far things in much space and little level. A call has an answer on the other side.
A crash, a run of the acid line or a wind leads over every border between two parts.

## The figures of the benchmark

The last phase (`open`), as it shipped before and now, taken with the functions of `balance.py`. For a piece with a driving beat; to compare with, never a proof that a piece is good.

| | Before | Now |
|---|---|---|
| 30 to 130 Hz between two bass notes, under its loudest | 7 to 8 dB | 14 dB, 20 before the kick |
| 0.5 to 5 kHz, at equal loudness | | 3 to 4 dB more |
| 9 to 16 kHz, at equal loudness | | 3 dB more |
| 60 to 120 Hz, at equal loudness | | 1 dB less, the price of the shorter notes |
| Highest sample | 0.62 | 0.64: no limiter, none needed |
| Loudness of the three phases, LUFS | -20.2, -18.7, -17.5 | -20.4, -18.7, -17.5 |

## What went wrong first, so look for it

The first take had no flag of `sounds.py` at all, and the judge still found eight faults, these among them:

- **The bass had lost weight** (2 to 4 dB under 130 Hz) while everybody looked at the top. Compare the low bands with the old piece after every change.
- **The best new idea came too late to be heard.** The lead began at bar 9 of a phase, and in the scripted fight the phase lasted seven. Ask how long a phase really lasts, and let what is new
  in it be heard by its second bar.
- **The new layers covered the cello riffs**, though their own level had not changed. `--over` measures it.
- **The kick's click was taller than its body**, and **left a bare tick where the game cuts from one phase to the next.** Put something that begins on that beat, such as a crash.
- **High bass notes were louder than low ones**, as their lowest tone fell into another band.

## The commands

```bash
cd docs/features/sound
PY=audition/.venv/Scripts/python
$PY -m recipes.M6.monolith_lift                      # its claims and questions: seconds, nothing rendered
$PY -m recipes.music.balance recipes.M6.monolith_lift night 77-92 --over "driving cellos" --against audition/set1/M6/r26/mus.monolith.open.wav@1
```

`balance.py` renders each part once, a process each, and keeps it in `audition/kept/`: the first run takes a minute or two, one that changes only levels some ten seconds. Its help says how each table is
read. The folder grows by 66 MB a part of three minutes: empty it when the piece is done. Never render beside `mvn verify`: the tests then run out of time.

## When the order is "lift this piece"

Do the eight steps above. Take what the owner has said of the piece from `verdicts/`, and the place in the game from the code. If the liked piece has no beat, "What makes it clear" and "What gives it depth" hold,
and of "What makes it pulse" only that something changes every few bars. Ship only on the owner's word, as in `SKILL.md`, steps 6 to 8.
