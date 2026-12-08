# Feature Request: Tower gauges

**Status: implemented** (2026-12-08). Every product and look call is under "Decisions made". The setting is a header
switch beside the damage numbers' (no settings menu), kept as they keep theirs (`PlayerSettings`). The mock-ups the looks were chosen on are local only, in
`.claude/skills/run-jtd/shots/tower-gauges/` (gitignored).

Still wanted later: the Scorcher's fuel gauge, once fuel is a mechanic (`TODO.md`, "Feature ideas").

## Summary

A tower shows on the board the inner state the player now reads only in the Info pane, one tower at a time: the
Sniper's Steady Aim stacks, the Burst's abilities charging, the Mortar's next shells. Each shows as a small gauge
at the tower's foot, the tower's counterpart to the enemy belt. One new setting with a key switches the gauges and
the enemy belt together, between On, Selected only and Off.

## Current state (what exists today)

**What towers hold that the board doesn't show**
- **Steady Aim** (Sniper): each shot adds a stack, kept across targets and kills; 3 s after the last shot a stack
  fades, then the next. Its cap comes from nodes, a few stacks per node, so it reaches the low teens on a full
  build. Today the Info pane shows the stacks for the selected tower only.
- **Abilities** (Burst forks): the Stormcaller's Arc, Shockwave and Thunderstrike charge from Spark; the Hexer's
  hexes charge from Soul. Every owned ability fills at once from one currency, and casts when it is full and finds a
  target. The Info pane shows each ability's bar for the selected tower.
- **Magazine** (Mortar): the shells it has ready, front first, five queued behind the ones one firing loads, each
  kind drawn by lot. The Info pane shows them, with a pie of the odds of the next draw.
- **Fuel** (Scorcher): not a mechanic yet. Today the Scorcher's stream is timed, not fuelled.

**What towers already show on the board**
- The tower visual revamp already puts most of this state into the towers' art, as mood rather than as a count:
  - Sniper: the scope's lens lights a step per Steady Aim stack; from a few stacks it shows focus, and each few more
    add a Deep Breath ring, up to a last ring.
  - Burst forks: each Spark or Soul held is one more mote in the glass; a full ability waiting fills the glass with
    a pale light.
  - Mortar: the loaded kind's top in the bore, the shells a reload loads, the shell carried from the rack into the
    muzzle; the rack at its feet holds every kind it *can* load, not the queue.
  - Aerie: the nest of eggs at its foot shows how many missiles it holds, which are empty and which are hatching.
- At 3.5x in a fight these read as "it holds something", not "how much" (`fight35.png` in the mock-ups).
- Also on a tower: the frenzy embers, muzzle smoke and casing; Tier IV's lit ring in the footing; a jammed tower's
  look; the green upgrade arrow over it; the refund coin at the footing's lower right.

**The enemy belt**
- The row of signs before an enemy's feet: weaknesses and marks in one fixed order, three in a row and the rest
  piled, the selected tower's own first and the rest dimmed; at 1x on a crowded lane, coloured beads
  (`docs/GAMEPLAY.md` "Status effects", `docs/features/shipped/FEATURE-effects-visual-revamp.md`).
- It is always on. Nothing turns it off.

**Look**
- Board signals are symbols: flat, facing the viewer, one fixed light, a crisp dark edge, the same on every level;
  no camera angle, no level light (`docs/features/shipped/FEATURE-effects-visual-revamp.md`). Belt signs are 10 px tall at 1x and a fifth of a cell from about 2x.
- The board is the quietest surface (`docs/UI.md` §3.1). Colour is never the only signal (§3.3).

**Settings and keys**
- The floating damage numbers (`FEATURE-floating-damage-numbers.md`) brought the first setting: a header switch
  beside the speed buttons with the `n` key on its chip, kept in `saves/settings.properties` (`PlayerSettings`). Their Q2
  put a settings menu off until a second setting says what one has to hold.
- `b` is free (`docs/GAMEPLAY.md` "Controls").

**Performance**
- Paint ≤ 12 ms at 1x and ≤ 16 ms at 2x, on the level with the most buildable cells, every one a tower
  (`CLAUDE.md`). The harness board has every tower kind with every node, so every gauge would draw there at once.

## What this feature adds

- **Gauges at a tower's foot.** A strip along the front edge of the tower's footing, flat like the belt's signs.
  Three shapes in v1, a fourth reserved:

  | Gauge | Shows | Tower |
  |---|---|---|
  | **Tally** | a count up to a cap: crisp strokes in gates of five, a stroke struck across each full five | Sniper, Steady Aim |
  | **Charge** | a pip per ability, filling until it is ready | Burst forks, their abilities |
  | **Queue** | every shell in the magazine, front first, as small glyphs in their kinds' colours | Mortar, the magazine after the carried shell |
  | **Fill** | a bar | reserved for the Scorcher's fuel, when fuel exists |

- **Only when it tells something.** A gauge is hidden while its tower has nothing to say: no Steady Aim stacks,
  every ability charged and no enemy in range, a magazine of plain shells. It appears when that changes.
- **Tally detail.** The stack that fades next dims over its fade, so the player sees the stacks running down. At 1x
  each full five is one pip and the stacks past it strokes. From 1.5x it is strokes in gates of five, and past the
  width a gauge may take, the same pip form replaces them. No digits at any zoom: no text on the board.
- **One setting, "Board readouts"**, with three modes the `b` key cycles through:
  - **On**: every enemy's belt and every tower's gauge;
  - **Selected only**: the belt of the selected enemy and the gauge of the selected tower, nothing else;
  - **Off**: no belt and no gauge on the board.
  The Info pane keeps everything in every mode. The setting is a header switch beside the damage numbers', showing
  its mode with the `b` key on its chip, and is kept between runs beside theirs.

Out of scope for v1:
- the Aerie (its nest already shows this), the Beacon and the Obelisk;
- the Scorcher's fuel bar, until fuel is a mechanic ("Feature ideas" in `TODO.md`);
- tower statuses and conditions (Frenzy, Lit, Jammed) as gauges;
- any gauge in the panels.

## Interconnections

- **Floating damage numbers** (`FEATURE-floating-damage-numbers.md`): the second setting, in the same shape as
  theirs: one header switch and one key (`b` here, `n` there), kept in the same file.
- **The enemy belt**: shares the setting and the key, and the gauges borrow its look (flat symbols, crisp edge, the
  zoom rule). The belt's own rules (order, cap, pile, focus) don't change.
- **The tower visual revamp** (`docs/features/shipped/FEATURE-tower-visual-revamp.md`): the art already carries
  stacks, charges and the loaded shell as mood. A gauge says the same thing exactly; the two must agree, and the
  art's signals stay (Q6).
- **Aerie nest and Mortar carried shell**: the gauges must not repeat what these already show.
- **A Scorcher fuel rework**, if one comes, picks up the reserved Fill gauge.

## Constraints and open risks

- **Hidden information.** A gauge shows only what the Info pane already shows for that tower. The Mortar's queue
  shows the shells already drawn, never the odds of what comes next.
- **The setting decides nothing.** It changes what is drawn, never what the game decides. The belt being off must
  not change targeting, focus or any rule.
- **Performance.** The harness board puts a gauge on every Sniper, Burst and Mortar at once, at 1x and 2x. The
  hide-when-idle rule helps live but not in the harness, which is the worst case the budget is set on.
- **Zoom.** At 1x a gauge has a few pixels. The belt solved that with beads; the gauges need their own answer per
  shape (Q2).
- **Crowding at the foot.** The footing already carries the tier ring, the Aerie's nest and the Mortar's rack; an
  enemy walking past a tower brings its belt close.
- **Threading.** The setting is changed on the EDT and read where the frame is built, by the rules in `CLAUDE.md`
  "Threading".
- **Tests (ADR 0025).** What a gauge counts is a figure the player decides on, so a test proves it equals the
  tower's state (stacks, charges, queued shells). The mode's filter (what Selected only shows) gets a test. Looks
  get a `PreviewBoard` check and no test.

## Decisions made

- ✅ The tower's display is not called a belt: it is a **gauge**, its own signal, sharing only the setting, the key
  and the look.
- ✅ **One setting** for the enemy belt and the tower gauges together.
- ✅ **Three modes**, On / Selected only / Off; the key cycles through them.
- ✅ The key is **`b`**.
- ✅ **No gauge for the Aerie**: its nest already shows its missiles and hatching.
- ✅ **The Scorcher's fuel** is a one-line feature idea; the Fill shape is reserved for it.
- ✅ A gauge shows **only when it tells something**; an idle tower draws none.
- ✅ The gauge sits along the **front edge of the footing**.
- ✅ The tally is **crisp strokes in gates of five**, the fading stack dimmed, Q7's pip form past the width limit; at 1x
  its form is Q7's. **No digits at any zoom**: no text on the board.
- ✅ **No settings menu**: the setting is a header switch beside the damage numbers', both kept in the same file
  (decided 2026-12-08). A menu was first built, then dropped: it overturned the damage numbers' Q2, which keeps a
  menu off until settings need one, and its own file in the home folder went against where `PlayerSettings` keeps them.
- ✅ Q1: the setting starts **On**.
- ✅ Q2: at 1x the gauges keep **their shapes, smaller**; no beads.
- ✅ Q3: a full charge pip **lights and holds steady**, and empties the moment it casts; no pulse.
- ✅ Q4: the queue shows **the whole magazine**: the shells the next firing loads and every one queued behind them,
  in firing order. Chosen over a shorter queue: exact beats compact.
- ✅ Q5: the queue shows **only while it holds a special shell**, from when one is drawn until it is fired.
- ✅ Q6: **gauges and art both**. The art keeps its signals as mood; the gauge gives the exact count. The setting's Off
  leaves the art alone.
- ✅ Q7: at 1x the tally is **a pip per full five and a stroke per stack past it**, the fading one dimmed; no digits
  at 1x. Chosen over a number: no text on the board.
- ✅ Q8: at 1x the queue's **front shells keep their shell shape and the queued ones behind them are dots** in their
  kinds' colours, so the whole magazine fits under the tower.

## What the mock-ups showed

- At 2x and 1.5x every gauge reads: the charge pips and the shells most plainly.
- At 1x the tally is the weakest: seven strokes in a few pixels blur into a smudge, and thirteen are wider than the
  footing. The other gauges hold up at 1x. Pips per five fix it (Q7).
- The beads at 1x (Q2 B) read as "this tower holds something" and nothing more, like the art does today.
- The gauge sits clear of the upgrade arrow and the range ring, close beside the refund coin.
- Even at 2x, thirteen strokes are cramped; the pip form past the width limit takes them.
- The whole magazine as dots behind the front shell fits under a Mortar at 1x; as shells at 2x it is about the
  footing's width.
