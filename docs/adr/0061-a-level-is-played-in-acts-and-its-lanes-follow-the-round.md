# 0061. A level is played in acts, and its lanes follow the round

- Status: Accepted
- Date: 2026-12-28
- Amends: 0044

## Context
A level had one list of lanes, all of them open from its first round to its last. A level whose story turns needs other
roads in its second half, and roads that open one by one: at most a few of many are walked in any round.

Some forty places ask the loaded level for its lanes and mean the lanes enemies walk now: towers, selectors, spells, the
frame. A wave, a save's breach, a panel row and a meter name a lane by its number. The round is assigned in eight places
of the engine. Records 0006 and 0044 hold that no cell changes its use and that what measures the board once measures it
as authored, or a loaded game differs from the one saved.

## Decision
- **A level's lanes belong to acts.** An act (`ActDefinition`, built as `ActRuntime`) lists its lanes in the order they
  open, each with the round it opens in (`LaneOpening`), and the constructor refuses another order. The act in play in a
  round is the last that has begun. So the lanes of any round are the first few of one act's list, and a lane keeps its
  number for the whole act. A level written without acts is one act, whole from round 1.
- **`LoadedLevel.paths()` stays "the lanes enemies walk now"** and is always the lanes of the rounds past: of the round
  that comes while the board waits, of the round out while one runs, of the last once the level is won. Every lane of
  every act is `roads()`; the lanes of another round are `lanesAt(round)`. `LevelDefinition` has no `paths()`: a caller
  chooses `roads()` or `lanesIn(round)`.
- **The round has one door.** `GameEngine.stand` alone assigns the round and republishes the lanes for it through
  `GameWorld.changeRound`, on the game loop or while it is stopped, as one `LoadedLevel` behind the same `volatile`. A
  level lost keeps the lanes it was lost on.
- **Within an act the lanes in play stay as a fight left them,** walls and all; a lane that opens and the lanes of an act
  that begins come as authored (`Acts.after`).
- **Waves are kept by round,** one for each lane open in it (`LoadedLevel.wavesAt`), and a round names one script, its
  file one line, per open lane. A lane has no wave for a round it is closed in, so there is none to represent.
- **Every act's roads close their cells from the load on,** and so does a landmark of the ground (`BoardGround.landmarks`).
  What reads the board once (`TowerSite`'s rest heading) reads `roads()`.
- **One round is taken out of its level with its lanes** by `LevelDefinition.fromRound`: every act and opening comes as
  many rounds sooner and none is dropped, so the board stays the same.
- **Lanes of an act that end on one corner share a measure,** the longest of them (`Lane.rankedOn`), so enemies bound
  for one exit rank by the way they have left. A lane with an exit of its own measures itself, as before.

## Consequences
- The lanes change only as a round ends, is skipped or jumped to, or a game is loaded: with no enemy alive. A body that
  lies on from the round before does nothing more once its lane is out of play (`DefinedEnemyMob.lanePlayed`).
- A save's `breach <lane>` names a lane of the save's round. A restore stands the round first, then makes its lanes whole
  and forward, then replays the breaches. A save of a level in one act reads as it did.
- A jump back within an act keeps its walls as they are; by way of another act they stand again.
- `LoadedLevel.inRound` returns the same instance while act and open lanes stay, so what is made once per level instance
  (`LaneSketch`) is made again only when the lanes change.
- What shows or measures a round other than the present one asks for that round's lanes: a panel's colours, the sign's
  boss lane, the earlier rounds' XP, a balance tool's survey (`BoardSurvey.inRound`).

## Rejected
- *One act for each set of open lanes*: the halves' names, "an opened road stays open" and a wall kept across an opening
  would each need a rule on top.
- *Every lane in one list, with an open flag*: each of the forty readers would filter.
- *The first act's lane turned over for the second half*: a turned lane belongs to a fight and runs forward again with
  each wave (0048).
- *Openings read from the wave file's line counts*: a missing line could not be told from a closed road.
- *`LevelDefinition.paths()` kept as the first act's lanes*: every tool that reads it would be right on a level in one
  act and silently wrong on one in two.
- *A listener on the round, or the lanes derived at every read*: the order of listeners would decide what a frame sees,
  and `paths()` is read every tick by every tower.
- *A wave list on each lane*: a lane that opens late would need a wave that is none for every round before.
- *The rest heading from the lanes in play*: a tower would rest differently by the round it was built in, and a load
  would have to know that round.
