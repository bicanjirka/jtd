# Player spells: UI design

## The toolbar

- `td.ui.hud.PanelSpellBar` is new: built once, its tiles made once (nine, hidden until used), `show(SpellBar)` to
  update, `onSpell(Consumer<SpellSource>)` to talk upward. It never reads the engine.
- A tile is a tower tile: `HudToggleButton`, `BuyTileLook.SIZE` square plus the tag's overhang,
  `ControlFace.tile(accent).withChip(key)`, a `PaintedIcon` from `SpellTileMarks`, a tooltip through
  `TooltipLayer.watchButton`.
  - The accent is the casting tower's look colour (`TowerLooks.color`), so a Stormcaller's tile is blue and a Hexer's
    violet; a level spell wears its level's colour (the Rift's `#A05AE6`).
  - Where a tower tile hangs its price, a spell tile hangs its count of ready charges (`BuyTileLook.paintTag`); with
    none ready the tile is dimmed (`ControlFace.withDimmed`). `LOCKED` and `EMPTY` are dimmed with no count.
  - A flash is the tile's border in the warning role for 300 ms, driven by a Swing timer; it runs when `refusals` rose
    or the player pressed a spell that is not ready.
- **Layout** (Q8): row 3 of `GameScreen`'s grid holds a row panel: `PanelSpellBar`, a gap, `PanelTowerSelector`, the
  same gap. The spell bar is as wide as its tiles, so the tower tiles shift right as a spell appears (the owner's
  answer to Q8); with no spell tile the gap goes too.
- **Room:** a tile takes 46 px (40, plus 6 between). Sixteen tiles take 736 px, the two borders about 30; the board's
  column is 850 px at the window's opening size on every board, the 9×9 one too. So about 40 px is left for each gap.
  A window narrowed below that clips the row at its right end, as it clips the tower tiles today.
- Slots stand in the bar's order (first appearance), not in key order. Each tile's chip tells its key.

## Spell tiles' marks

- `td.ui.paint.SpellTileMarks`: one row per `SpellLook`, three layers each (`SHADE`, `BODY`, `LIGHT`), parsed by
  `PictogramPath` on the 40-unit grid, painted by the code `TowerMarks` paints with.
- That code (the `Layer` record, the `Tone` enum, the paint loop) moves from `TowerMarks` into a package-private
  helper both use. `TowerMarks`' pictures must not change by a pixel.
- `SpellLook` gains what the bar needs and the gauge then also has: `SOUL_HUNT`, `DRAGON_FLIGHT`, `WHITEOUT` (the
  Unchained button shows its captive's spell), `AIR_STRIKE`, `MENHIR`, `LIGHTFALL`, `TETHER`, `BREACH`. `SpellLooks`
  (the pip) gets a row for each, since its table is checked complete.
- The name `SpellMarks` is taken (`td.tower.aerie`); do not use it.

## Keys

| Key | Today | After phase 1 | After phase 4 |
|---|---|---|---|
| `0`–`4` typed, in play | buy the tier's singles | nothing | - |
| `a s d f g` typed, in play | - (`d f g` are speeds) | buy tier 0 to 4's singles | same |
| `d f g` pressed | speeds | - | - |
| `h j k` pressed | - | normal, fast, super fast | same |
| `1`–`9` on the menu | start a level | same | same |
| `1`–`9` in play | `1`–`4` buy | nothing | spells |

- `GameKey`: `PLAY("H", VK_H)`, `FAST("J", VK_J)`, `SUPER_FAST("K", VK_K)`; `singlesKey(tier)` answers
  `"asdfg".charAt(tier)`, so the numeral strip's foot and the sheet text follow by themselves.
- `KeyInterpreter.typed`: in play the five letters give `BuySingles`; digits give nothing. The dev panel's shortcuts
  use Alt, so none clashes; a letter typed with Alt held stays the dev panel's.
- **Spell keys are read as key codes, pressed and released**, not as typed characters: `VK_1`–`VK_9` and
  `VK_NUMPAD1`–`VK_NUMPAD9` (Q20). A typed digit needs Shift on some layouts; a key code does not.
  - `KeyEventRouter` gains a third callback beside `Typed` and `Pressed`: a spell key with its `Phase`
    (`PRESSED`, `RELEASED`). It is offered to the dev panel first, as typed keys are, so a digit typed into a dev field
    stays there.
  - `KeyInterpreter.spell(int digit, Phase, Modifiers, KeyContext)` answers a new `KeyCommand.SpellKey(digit, phase)`
    only while the level is playing and no modifier is held.
  - `KeyCommandRunner` gets a `SpellKeys` record of callbacks, as it has `ShopKeys`.

## The aiming state machine

- `td.SpellAimMachine`: a pure value with transitions; no Swing, no clock of its own (every event carries
  `nowMillis`). Its inputs: key down, key up, button click, board press, board release, cursor moved, secondary
  click, cancel, tower key, focus lost, and the latest `SpellBar`. Its outputs: the next state, at most one
  `CastRequest`, at most one slot to flash, and whether placing is cancelled.
- `td.SpellInput`: EDT-confined, beside `TowerPlacement`. It holds the machine's state, publishes
  `volatile SpellAiming aiming` (`SpellAiming.none()` while idle) and posts requests to `PlayerSpells.request`.

Rules beyond the diagram in the main file:

- **Tap** is a release within `V-TAP` of the press. On a tap, a spell of shape `ENEMY` or `UNIT` whose slot says
  `castsOnSelection` posts `AtSelection`; anything else latches.
- **Hold:** the release posts `AtPoint(cursor)`; for `LINE_FREE`, `Drawn(cursor at press, cursor at release)` (Q11).
  A release over nothing valid is refused by the engine and the aim ends.
- **Latched:** a board click posts `AtPoint`; for `LINE_FREE` the mouse's press is the start and its release the end.
  An invalid click flashes and the aim stays (Q9). A cast that the engine accepts ends the aim (Q10): the machine
  leaves `Latched` as it posts, and does not wait for the answer.
- **Same key or same button while latched:** `skip` goes up by one. **Another spell's key:** the aim moves to it.
- **Global:** a press casts; there is no aim. The release is ignored.
- **Not ready:** nothing but the flash.
- A spell key cancels placing. A tower key cancels the aim and starts placing. `Esc` cancels the aim before it does
  anything else. Restart, level end and the window losing focus cancel it.
- While a slot's `ready` falls to 0 under a latched aim (its tower froze), the aim stays and shows red.

## Mouse

- `GameScreen` forwards from `boardPanel`, besides today's click and move: pressed, dragged, released, and the
  secondary button. Each pointer goes through `GameBoard.boardPixelAt`.
- `BoardPointer` gains `press`, `drag`, `release`, `secondary`. While `SpellInput` is aiming, a click is the
  spell's and does nothing else.
- **A casting click must not change the selection.** Today `TowerDefense.onBoardClicked` calls `unSelectTower()`
  before `pointer.click`. That un-select moves into `BoardPointer.click`, after it has asked `SpellInput` whether the
  click is its own.
- **`TowerDefense`'s fan-out may not grow** (`checkstyle-debts.xml`: its line stays, nothing is added). `SpellInput`
  is created and held by `BoardPointer`; `TowerDefense` passes method references it already can. Check with
  `mvn -q checkstyle:check` after wiring.

## Threads

| Thing | Written by | Read by | How |
|---|---|---|---|
| `SpellInput`'s machine state | EDT | EDT | confined |
| `SpellAiming` | EDT | frame build | one immutable value behind one `volatile`, as `CellHighlight` |
| The request queue | EDT | game loop, in `castDue` | `ConcurrentLinkedQueue` |
| `SpellBar` | game loop, at the render pulse | EDT, in `repaintPublishedFrame` | one immutable value behind one `volatile`; the EDT hands it to the panel and the machine only when the reference changed |
| `AimSight` | game loop, at frame build | game loop | never leaves the frame build |
| The aim's draw records | game loop | EDT paint | inside `RenderFrame` |

The bar is built at the render pulse, not in the tick, because the selection changes while paused and the pulse runs
then too.

## The frame

- `BoardRenderer` takes a `Supplier<SpellAiming>` beside its `Supplier<CellHighlight>`, asks `PlayerSpells.sight`,
  and a new AWT-free `td.ui.board.AimFrameBuilder` turns the `AimSight` into two records:
  - `AimGroundDraw` (height `GROUND`): rings, lanes, cells and stretches, with `valid`.
  - `AimSignDraw` (height `SIGNAL`): the ring round the unit under the cursor, its label, the casting tower's mark.
- Both join the sealed families, `DrawHeight.of` and `PaintFamily.of`; `DrawHeight` is in the debts file for its
  fan-out and may grow only by what its job needs (two cases).
- The label is the enemy's rank and name, or the tower's name. A hidden enemy is labelled only where a click may
  select it (the Tether); nothing is shown that the board does not already show.
- New standing things come later, each as one record of its tower's family: `ThrownLightDraw` (or the Beacon's
  existing light record with a second centre), `PlaneDraw`, `MenhirDraw`, `TetherDraw`, `BreachDraw`.
- **Ready marks** (Q18): `TowerGaugeFrameBuilder.charges` hides the pips of a tower whose spells are all ready and
  that sees no enemy. A ready pip of a player's spell is always shown. That is the draft; phase 11 decides the final
  mark.
- The frame build keeps nothing new between frames.
