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

## Mastering: one scale for all of it

The game adds up the stems of a fight, so loudness belongs to a **state** (what sounds together), never to a file. `tools/mastering.py` adds the stems as the game does and names what is out of
this scale; run it over the round (`--takes`) before the judge has it, and over what ships after `ship.py`. In 2026-12 it found a phase quieter than the scale and two states over it,
though no file had a flag for it. **A state is what the fight's reader (`td.sound.listen`) can bring about**, never all that a row of `MusicSets` lists: a fight was first mastered against a king and his Knights
together, who are never heard at once, and its last phase was made too small for it.

| | LUFS, the whole state |
|---|---|
| A level's music, all of them alike | -24.6 |
| The main theme | -20.4 |
| A fight: its first phase, about; its fullest, at most | -20.4; -17.5 |
| Once-played pieces | as they were kept; new ones 2 to 5 dB under the phase they join |

- What the owner said of a piece overrules the scale: the Keeper's stand is as loud as his walk, his last 2 dB louder. So does the plan of a fight, but no phase is quieter than the one it grows out of without a reason.
- **True peak at most -1.5 dBTP a state, by balance, never by a limiter:** a limiter would break the sum of the stems. `balance.py` names the parts that make the highest samples; what lands together is
  shortened or moved apart in range before anything is turned down. Tracks that never fall in step may pass it for a few beats of a long fight, since the game's own master is 6 dB down; the recipe says so.
- **A fight that is too loud comes down whole.** Where a track tells the player something, such as a Knight who lives, measure what each adds when it joins, old against new: turned down alone, five
  tracks added half of what they had, and the message was nearly gone. Lower ground, king and tracks together, and the steps stay.
- **The master is one tone for the whole set** (`Score.master`): a highpass at 24 to 30 Hz, where nothing is heard and headroom is lost, and at most one gentle shelf. It is linear, so the stems still add up.
- **Compare tunes at equal loudness and with the master on both sides.** What is laid over a pad for air covers a tune sooner than its level tells: `--over` after each such change.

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

And in the round that lifted all the rest (round 50):

- **A rolling bass had only some 20 ms of silence between its sixteenths**, as each note's release and its space reached the next. Notes some three quarters as long (`shortened`) gave 45 to 50 ms, and no pitch or
  time moved. Music that is to flow gets less of that.
- **A row of the table through a beat was misread:** one step of 32 is only some 20 ms, so a short gap is one low number between high ones. Look for the lowest, not at its neighbour.
- **The tune was lifted everywhere, so the full room no longer grew.** What makes a tune clear in the fullest bars belongs in those bars alone (`Part.gain`); compare the steps between the sections, not only each section.
- **A light laid over a pad for air was not heard at all**, 18 dB and more under the whole. A part that no table shows is taken out again; air comes from the tone of what is there.
- **A shelf that takes a range out of a part gives most of it back**, since the part's level is set after its tone: what was meant as 2 or 3 dB was often half of one. Measure what is left in the
  range before the recipe says that a part leaves it, or use `gain`, which is not given back.
- **A part whose new filter turned it against another** lost 4 dB of its strokes in four bars, though each of the two alone was as strong as before. Compare a drum's low end stroke by stroke, in the whole; a
  `lean_ms` of 2 cured it.
- **Every tune was measured but the ones that lead for eight bars.** A second cello, a call, a glass: name who leads in each section and measure that.
- **The corrected take was not judged again.** The second judge found a fault in five of ten pieces that the first had passed or that its cures had made. A take that was corrected goes to a fresh judge.
- **A figure compared the piece with itself, or with other bars.** `balance.py` without a key takes the first `Score` it finds in the module, so the old one gets no name there; and `--against <file>@<bar>` names the bar
  of the first stretch asked for: one stretch a run.

## The commands

```bash
cd docs/features/sound
PY=audition/.venv/Scripts/python
$PY -m recipes.M6.monolith_lift                      # its claims and questions: seconds, nothing rendered
$PY -m recipes.music.balance recipes.M6.monolith_lift night 77-92 --over "driving cellos" --against audition/set1/M6/r26/mus.monolith.open.wav@1
```

`recipes/music/lift.py` holds what every lift needs: `lifted` changes only what it is told to and adds the claim that every pitch stands where it did. Copy `recipes/M8/siege_lift.py` for a piece without a beat,
`recipes/M5/theme_lift.py` for one with a kick and a bass; `Part.gain` with `aside` makes any part step aside.

`balance.py` renders each part once, a process each, and keeps it in `audition/kept/`: the first run takes a minute or two, one that changes only levels some ten seconds. Its help says how each table is
read. The folder grows by 66 MB a part of three minutes: empty it when the piece is done. Never render beside `mvn verify`: the tests then run out of time.

## When the order is "lift this piece"

Do the eight steps above. Take what the owner has said of the piece from `verdicts/`, and the place in the game from the code. If the liked piece has no beat, "What makes it clear" and "What gives it depth" hold,
and of "What makes it pulse" only that something changes every few bars. Ship only on the owner's word, as in `SKILL.md`, steps 6 to 8.
