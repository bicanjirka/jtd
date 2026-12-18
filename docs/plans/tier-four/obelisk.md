# Tier IV: Obelisk

Read `../tier-four.md` § Rules for every builder first. Values: `values.md` § Obelisk. `O` = `src/main/java/td/tower/obelisk`.
Line numbers were read at `59b606a9c`: verify them.

**Card.** Old stone; near it time gets heavy. Everything in its field is slower and weaker, hidden enemies too.
**Weakness kept: tiny range, magic resist, little alone.** Called for by long mixed, armored or hidden columns.

**Lore.** For everyone near the stone the sun circles in seconds, and the days they lose weigh on them: that weight is
Toll. A rune on the stone says what that time does to them. **Player texts say seconds, never "a day".**

## Tree

| Tier | Node | Id | Shape | Price | Link, cluster |
|---|---|---|---|---|---|
| 0 | Drag | `tier.0` | free | - | built in T3 |
| 0 | Wide Field | range id, as today | round | 20 | |
| 0 | Hum | `obelisk.hum` | round | 10 | |
| I | Toll | `tier.1` | free | - | as today |
| I | Sundial | `obelisk.sundial` | square | 25 | |
| I | Hush | `obelisk.hush` | square | 5 | |
| I | Quick Toll | `obelisk.quick_toll` | round | 5 | |
| I | Deep Pull | `obelisk.deep_pull` | round | 20 | |
| II | +5 damage | `tier.2` | free | - | as today |
| II | Rune of Stillness | `obelisk.rune_of_stillness` | square | 25 | cluster Runestone |
| II | Rune of Ages | `obelisk.rune_of_ages` | square | 25 | cluster Runestone |
| II | Rune of Shadow | `obelisk.rune_of_shadow` | square | 25 | cluster Runestone |
| III | +10% Drag | `tier.3` | free | - | as today |
| III | Moon Shadow | `obelisk.moon_shadow` | square | 20 | after Sundial; OB2 |
| III | Wide Field II | second range id, as today | round | 30 | was Tier II |
| IV | Slow Fade (working name) | `tier.4` | free | - | |
| IV | Deep Toll / Knell | as today | square | 35 | cluster Payoff, each needs any rune |
| IV | Yesterday | `obelisk.yesterday` | square | 30 | after Sundial; OB2 |

Gone: Burden, Gravity, Umbra, Deep Shadow, Swift Shadow, the 60% Drag limit. Whole: 240, as today.

## OB1: clock, Sundial, runes, payoff (Phase 2)

| Part | Rule |
|---|---|
| One clock | a day lasts `V-OB-DAY` and is one full turn of the Sundial's shadow. The angle comes from the wave's tick by modulo, so all stones are in step and a frozen stone does not drift; noon starts a day. Attack speed and jams do not change the shadow's pace |
| Toll | the field builds a stack every `V-OB-TOLL-PACE`; Quick Toll takes `V-OB-QUICK-TOLL` off |
| Sundial | turns all the time once bought. Every enemy its shadow passes within `V-OB-SHADOW-REACH`, **hidden ones too**, takes `V-OB-SHADOW-DAMAGE` Shadow damage and one Toll. It reveals nobody and **cannot be dodged**. A frozen stone's shadow hits nobody |
| One sky | however many stones, an enemy takes at most one Toll from the sun and one from the moon in a day. Each stone's shadow still deals its damage |
| Runestone | every `V-OB-RUNE-EVERY`th Toll an enemy takes (the enemy's tally from Z1; any source, any stone, also beyond full Toll) strikes the rune of every stone whose field or shadow reaches the enemy at that moment (the shadow reaches everywhere within `V-OB-SHADOW-REACH`, R25), **the same rune once**. A strike takes no Toll away. A sign over the enemy fills in that many parts |
| Rune of Stillness | strike: Daze for `V-OB-STILL-DAZE` |
| Rune of Ages | strike: for `V-OB-AGES-TIME` what is put on the enemy lasts `V-OB-AGES` longer, and fuel and poison come in that much stronger: one new timed effect that lowers Tenacity. **It is the only thing in the game that lowers Tenacity.** Besides, this stone's Drag stays `V-OB-AGES-LINGER` after an enemy leaves its field |
| Rune of Shadow | strike: `V-OB-RUNE-SHADOW` Shadow damage, and `V-OB-RUNE-STACKS` Crack and as many Singe for `V-OB-RUNE-STACK-TIME` |
| Drag | one limit for every build, `V-OB-DRAG-CAP` |
| Deep Toll | Toll builds to `V-OB-DEEP-TOLL`. Past the Drag limit more stacks only weaken |
| Knell | at every noon the rune strikes everyone in the field, outside the count, **the same rune once** however many knelling stones' fields hold the enemy (R25); no damage of its own |
| Slow Fade | outside the field Toll loses a stack every `V-OB-FADE` instead of every second. The fade step is a constant in two paths today (`MobEffects.holdStacks`, `Effect.counting`): make it one |

What stones share lives in one collaborator of the world, handed to each stone as `DaylightField` is to Beacons (R5):
which rune already answered a strike, whether the sun or the moon gave an enemy its Toll this day, and (OB2) the last
backward day. It ends with the wave and keeps a fixed order. The node's glyph is the rune drawn on the stone; Ages
needs a new rune. The sign over the enemy is a flat symbol.

**Owns:** `O/`, the shared collaborator and its hand-out in the world, the new effect row for Ages with its text and
marker, the Obelisk's frame builder, ground art and sign. **Base:** Phase 1 (Z1's tally). **Size:** L.

**Tests (harm)**
- The rune strikes on every counted Toll of the stated step, from any source, also when Toll is full; a strike
  removes no Toll.
- Two stones with one rune strike once; with two runes both strike; a stone that does not reach the enemy does not.
- One sky: two stones' suns give one Toll in a day and both deal damage.
- The shadow hits a hidden enemy, reveals nobody and ignores Agility.
- The shadow's angle depends only on the wave's tick: a stone frozen for a while is in step afterwards.
- Knell strikes at noon and leaves the count as it was.
- Under Ages an effect put on the enemy lasts longer by the stated share; Drag never passes its limit at any Toll.

**Verify:** `td.PerformanceHarness only=OBELISK` (the shadow now turns all the time); one `PreviewBoard` render with
the three runes and the sign.
**Stop and ask** if Tenacity cannot express both "lasts longer" and "fuel and poison stronger" without a second rule.

## OB2: Moon Shadow and Yesterday (Phase 3)

| Node | Rule |
|---|---|
| Moon Shadow | a second shadow opposite the first. It hits like the sun's; an enemy that carries Revealed takes `V-OB-MOON-TOLL` Toll instead of one. Every stack counts (R8), so that pass strikes its rune. "Revealed" is the effect: a burning enemy is visible, not Revealed; the text says so |
| Yesterday | every `V-OB-YESTERDAY-EVERY`th day the sun runs backward. Each enemy its shadow passes that day is put back along its lane by `V-OB-YESTERDAY-STEP` for each Toll it carries, at most `V-OB-YESTERDAY-MOST`; once that day, however many stones; never a Boss. The stone shows that many notches; `V-OB-YESTERDAY-START` are full when a wave starts |

`PathMotion.turnBack` (356-366) moves an enemy to where it stood earlier; soon after another turn back that can be
ahead of where it is. Yesterday never moves an enemy forward. Bosses are left out by `Rank.swayedByOthers`.

**Owns:** `O/`, the backward step in `PathMotion` if it needs one. **Base:** OB1. **Size:** M.

**Tests (harm)**
- The moon gives its larger Toll only to an enemy that carries Revealed; the moon's Toll obeys the one sky.
- Yesterday puts an enemy back by its Toll, never more than the most, never forward, once a day with two stones,
  never a Boss.

**Verify:** `td.PerformanceHarness only=OBELISK`; one render of the stone with notches.
**Moment of play** (for W3): one stone with a rune, the Sundial and the Moon beside a Beacon; a column of enemies
with full Toll on a backward day.
