# 0039. Balance is measured in stages on one scale, then checked in play

- Status: Accepted
- Date: 2026-12-08 (recorded; the stages replaced 0010's tools from 2026-11-15 to 2026-11-28)
- Supersedes: [0010](0010-balance-is-measured-by-players.md)

## Context
Record 0010 measured balance with headless players on the real level: players valued a purchase by the enemy health
it turned from leaking to dying, `td.PurchaseHarness` priced each purchase by playing it to the end on many seeds, and
a lab ranked kinds and nodes by duels. That gave a level its verdict, but no scale to tune content against:

- A price came from one army on one level, at about fifteen seconds per tower type, and an effect worth less than
  about a life was lost in the noise (0010's own figures).
- Enemies and waves were tuned against paper models of the towers (scripts and a reference tower beside the balance
  skill), a second copy of every tree that drifted from the code. An agent that loaded the skill tuned with that
  stale yardstick.
- A tower retune needed starting prices, node prices, XP gates and role checks (which tower is the top single target,
  which the weakest area damage), and none of the players answered those.

The stages below were built from 2026-11-15, and `2890d296` (2026-11-28) deleted the players, the lab, the
purchase and build harnesses and the paper tools. No record said so until this one.

## Decision
- **Stages in a fixed order**, each storing a sheet in `target/balance/` that the next reads: enemies, towers, waves,
  then play. `docs/BALANCE.md` has the tools and how to read them.
- **One scale, the Walker.** Enemies are measured against a tower-free probe rig that hits them through the calls a
  tower's hit makes. Towers are measured on a bench: one build beside a test lane in the real engine, and the
  health of a fixed wave searched for the most the build lets nothing through. A wave's strength is counted in the
  same Walkers. Each measure is a threshold found by search over a few seeds, never a win rate.
- **Prices are computed from the measures.** A build's worth is the Walkers it adds to fixed partners, at the rate a
  credit buys of a bare tower (`TowerReport`); `TowerPriceWriter` writes the prices into the towers.
- **A counter's price is set by hand** (amended 2026-12-19). A node that only answers what a few enemies do (heal,
  shield, jam, shake off effects) is worth its full effect on a level that sends them and nothing elsewhere, and the
  bench cannot know which level that is. The bench fights it against one such enemy of a champion's and a boss's health;
  the report shows the effect, calls out one without bound, and suggests no price.
- **The bench's enemies are its own** (amended 2026-12-19): Walkers with one property each, their strengths written by
  hand near the game's. They are a yardstick like the Walker itself, not a model of the content.
- **Play checks a level; it does not price.** `PlayCheck` plays a level round by round from saves with a player that
  knows no prices and tries each purchase in a replay of the round before it buys. The best effort must clear with
  no leak; players held to bare towers or to one tower must lose. Lives never run out, so a lost level shows by how
  much.
- **Kept from 0010:** a play observes only the engine's public state after each tick; the engine and the player draw
  from separate seeded sources; towers are placed through the real input path (`startPlacing`, `mouseClicked`) and
  the grid read afterwards; a play's purchases are stored in words a script replays. Engine changes for the tools
  are playtest rules and hooks, never paths of their own.
- **No paper models.** A number the tools need about the game's content is measured in the game's code or not used.

## Consequences
- A tower retune runs the bench and the report, then the waves, then a play. A content change still adds no test.
- A new tier, node or tower needs no change to the tools: the bench reads builds off the tree, the player buys off
  the shop.
- The bench knows only its scenarios. A node that moves nothing they stage is listed as unmeasured or as a counter, and
  the play check is where a level answers.
- How hard a level is for a person, and how many leaks it forgives, stay unmeasured.
- 0010's dev-panel paragraphs need no record of their own: its cheats queue for the game loop (0019), its selection
  crosses as a snapshot (0007), and its keys are engine rules (0002).

## Rejected
- *Players as the pricing tool (0010).* A price from one army on one level, slow per tower and blind below about a
  life.
- *Paper models of the trees.* A second copy of every tower to keep in step; tuning followed the copy.
- *The game's own enemies on the tower bench.* Each carries several properties at once, so a column showed none of them,
  and tuning one enemy moved every tower's price.
- *A counter priced by the share of waves that send its enemy.* An average over all waves prices it at almost nothing
  and the share is a guess.
- *A win rate as the measure.* With a deterministic player it is 0% or 100%, as 0010 found.
