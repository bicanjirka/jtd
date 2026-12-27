# Player spells: questions for the owner

The request's own open questions come first, then every gap found while planning. Each has two options; ⭐ marks the
one this plan is written for. Answering "⭐ all" starts the build as written. An answer for the other option changes
only the part named.

**Answered by the owner on 2026-12-21:** ⭐ for every question but Q8, which is B (the bar as wide as its tiles).
Q15 confirmed as A.

**Answered by the owner on 2026-12-22:** ⭐ A for Q31, Q32 and Q33 (the Menhir's burst, its shoved and its crowd stay as
written); the Menhir stays at twice its Obelisk's cut; a stone's end at a wave's end or a sale stays in `TODO.md`.

**What a spell's hits use and feed (asked by the owner on 2026-12-21, answered: as it is today):** a player spell is cast
by its tower and does what it does today. Its hits charge no bar but for the Burst's two (an Arc's crit with Feedback,
the Static an Arc or a Storm Cloud's bolt leaves); a Sniper spell's shot counts for Steady Aim and the every-4th shot
and fires every proc, but never ricochets; the Ice Shockwave's freezes count for Release, Feeding and Shatter. Burst
and Aerie spells keep their flat damage; whether they should scale with the tower is for the balance iteration.

## Sequencing

| # | Question | A | B | Pick and why |
|---|---|---|---|---|
| Q1 | `polish-aerie` and `polish-obelisk` are not on main. Start now? | Start phases 1 to 4 and 6 to 9 now; phase 5 waits for the Aerie's branch, phases 10 and 13's stone for the Obelisk's | Wait for both before anything | ⭐ A. Only the Aerie's `castReady` call site and the Obelisk's turn and stone overlap; the rest touches neither tower. |

## The request's open questions

| # | Question | A | B | Pick and why |
|---|---|---|---|---|
| Q2 | Menhir on a lane's first or last cell | Refused within the crowd's spread (2 cells) of a lane's start; allowed up to the last cell | Allowed on every path cell | ⭐ A. The crowd needs board to wait on; a stone at the exit is the play the spell is for. |
| Q3 | Enemies born, shoved or carried past a Menhir | The stone stops walking only: whatever is born past it, shoved, thrown, carried or flown lands where it lands and walks on | The stone also stops shoves and throws at its edge | ⭐ A. Boss fights move enemies by these; one rule, no exception list. |
| Q4 | A lane turned over, where "behind" flips | The stone stops whoever walks into it, from either side; the crowd waits on the side it came from | A stone falls when its lane turns | ⭐ A. Nothing is coded for it, and it reads right on the board. |
| Q5 | The Menhir's Obelisk is sold while the stone stands | The stone falls at once, without its Toll burst | It stands to its end; the burst is nobody's | ⭐ A. A sold tower's grounds go with it today. |
| Q6 | Breach: does damage over time tick while an enemy is away? | No: everything on it stands still and goes on as it returns | Yes: it can die while away | ⭐ A. It is the engine's rule for every enemy that is away; "keeps its health and every effect". |
| Q7 | How the bench's caster plays the new spells | By five fixed rules (`values.md`) | Not at all until the balance iteration | ⭐ A. A node no bench ever casts measures as worth nothing. |

Spells for the other levels stay out of scope, as the request says; nothing is built for them but the empty slot rule.

## Toolbar and input

| # | Question | A | B | Pick and why |
|---|---|---|---|---|
| Q8 | The spell bar's width | Always nine slots wide; tiles fill from the left; the tower tiles never move | As wide as its tiles; the tower tiles shift right as spells appear | ⭐ A. A button that moves under a hand that learned it is worse than an empty space. With nine tiles the gaps are as the request says. |
| Q9 | A click on an invalid spot while aiming | The tile flashes and the aim stays | The aim ends | ⭐ A. A miss by a pixel should not cost the aim. A held key released on an invalid spot ends the aim either way. |
| Q10 | After a cast by click | The aim ends | The aim stays while the type has charges | ⭐ A. One press, one cast; the key again is quick. |
| Q11 | A free line with the key held | Where the cursor is as the key goes down is the start, where it is on release the direction | A held key only shows the aim; the line is always drawn with the mouse | ⭐ A. It is the request's "press where it starts and drag" with the key as the press. |
| Q12 | Effigy and Soul Hunt on a lone enemy | Valid: any visible enemy without an Effigy | Refused unless another enemy is near, as the tower chose | ⭐ A. "Near another" was the tower avoiding waste, not a rule of the spell. |
| Q13 | The Tether on a tower that never attacks (a Beacon) | Refused, shown red | Allowed, and does nothing | ⭐ A. A stock of two should not be spent on nothing. |
| Q14 | Frenzy today is "the next few shots"; the Tether's lasts a time | One term, Frenzy, with either measure; its sentence says both | A new term for the timed one | ⭐ A. The request names it Frenzy. |
| Q18 | The ready mark and the `b` key | The mark is the gauge's lit pip, hidden with the gauges; the bar's count always tells | A mark of its own that `b` never hides | ⭐ A for the draft. Phase 11 may bring a better mark to the owner. |
| Q20 | Numpad digits | Cast too | Only the digit row | ⭐ A. It costs nothing. |

## The new spells

| # | Question | A | B | Pick and why |
|---|---|---|---|---|
| Q15 | Lightfall "clears jam once". Jam from a living enemy is worked out anew every tick, so there is nothing lasting to clear but what lingers on a tower | As it lands, each tower it lights has its lingering jam and blinding cut to the share the light lets through (none with Sanctuary) | No one-off: being Lit while the light stands is all | ⭐ A. It is the nearest thing in the code to the request's sentence. **Needs the owner's yes**, since it is a reading. |
| Q16 | Which of the Beacon's nodes work in the thrown light | Lit, Reveal, Prism, less jam, and the light's edge (Daylight or Glare) | Everything, the Spotlight, the Watchman, Kinship and the Lessons too | ⭐ A. The request lists the first four; the others are the lantern's long watch and would hand out XP for a throw. |
| Q25 | What charges the Menhir | The Toll that enemies gain while in the Obelisk's field, whichever stone built it | Only the stacks this stone's own hold built | ⭐ A. A stone never counts whom it touched (`td/tower/obelisk/CLAUDE.md`); the tally is already read once a tick. |
| Q26 | What charges Lightfall | Hits that land from Lit towers; damage over time and field ticks do not count | Every shot fired by a Lit tower | ⭐ A. "Hits", and a Scorcher or an Obelisk would otherwise fill it in seconds. |
| Q27 | The Breach over nobody it can take | Refused, shown red | Cast, and spent | ⭐ A. It is once a wave. |
| Q28 | Where an enemy born mid-lane returns | At the start of the lane it walks | Where it was born | ⭐ A. "The start of its own path". |

## Found while building

The phases ship ⭐; an answer for B changes only the part named.

| # | Question | A | B | Pick and why |
|---|---|---|---|---|
| Q31 | The Menhir's burst reaches 2 cells round the stone, and its crowd waits up to 2 cells behind the stone's edge, so the back of the crowd gains no burst | Keep the reach round the stone, as written | The burst reaches everyone waiting, and everyone within 2 cells of the stone's edge | ⭐ A, as planned. B makes the burst what the crowd is for: worth the owner's look in play. |
| Q32 | Those a falling Menhir shoves back all stand on one spot just outside it | Keep, as written | Each goes to its own place in the crowd, as one that walked up would | ⭐ A, as planned. B is small and looks looser in play. |
| Q33 | Seen in the live pass: a wave that came in single file waits behind a Menhir in one column two cells long, its bodies overlapping, so it reads as a stack, not a loose crowd | Keep: the crowd spreads along the lane only, and each keeps the offset across the lane it walked with, as written | Spread the waiting crowd across the lane as well | ⭐ A, as planned. B moves who a splash hits, so it is the owner's rule; worth a look in play with a real wave. |

## What the hand-over changes for measurement

| # | Question | A | B | Pick and why |
|---|---|---|---|---|
| Q29 | The house caster casts just before the towers' turns, and a bar no longer banks past its cost. Bench and `PlayCheck` numbers move a little | Accept; the balance iteration re-measures | Keep the old timing exactly with a second path in every tower | ⭐ A. A second path is the self-casting this feature removes. |
| Q30 | A dev panel checkbox "Spells cast themselves" | Yes | No, tools only | ⭐ A. It lets each phase be checked by hand, and is not the player's autocast the request rules out. |
