# Art sheets

The living sheets of the board's art: every tower, enemy, mark and ground as the game paints it today, in the raised
view. What the look must keep (palette, light, values, saturation, motion) is in `docs/UI.md`, "The board's look".
The sheets under `docs/features/shipped/` are the record of what each feature shipped and are never rendered again.

Every tower, shot, enemy and ground on a sheet is painted by the game: a tower by its family's work
(`td.ui.tower.TowerWorks` names the family that draws each look) through `td.ui.tower.WorkSprites`, the rest by the
game's own painters. A sheet's own pen draws only its frame: tiles, captions and, on `icons.png`, the panel's rows. So a
sheet cannot show a thing the game would draw differently. What needs a tower at work (a tracer, a bolt, a blast, a
spell, a hex, a rune's field, the Sundial) is on no sheet, but for the Mortar's blasts: record it.

| Sheet | Shows |
|---|---|
| `board.png` | All seven towers at every tier and most identity looks on Iron Crossing, over the game's own frame, at 0.5x, 1x and 2.5x |
| `catalogue.png` | Every tower and identity at each tier it can stand at: 2.5x, 1x and 0.5x, with its mass count |
| `heads.png` | Moving parts: idle, firing, reloading and what else shows on them; then the tier unlock, a placed tower settling and the life between waves, frame by frame |
| `shots.png` | Every Mortar shell and every Aerie missile in flight |
| `blasts.png` | Every blast of the Mortar over its drawing, a row each: each shell's, the Nuke's, and the tremor and the Aftershock that follows it |
| `marks.png` | What an enemy wears under each effect, but for the hexes and the Effigy, which the casting Hexer paints |
| `icons.png` | Toolbar icons, the upgrade arrow, the panel's tier thumbnails, the tier colours |
| `theme.png` | What the game itself paints in the same look: every enemy look, every ground zone, the towers at Tier I |
| `benchmark-blasts.png` | Seven of the Mortar's blasts over their lives, a row each, as they were when they became the bar every new look is held to (`docs/UI.md`, "The flat style"). Not written by the tool |
| `benchmark-tower.png` | The Mortar at every tier, its three Loading picks, at 5x and at true size: the bar for a tower's body. Not written by the tool |
| `numbers.png` | The damage numbers' digits in every tint and size, at 1x, 2x and 3.5x, over the darkest and the lightest floor |

Motion is judged from a recording, not a sheet: `PreviewBoard`'s `record` (jtd-run `SKILL.md`).

## Rendering them again

From the repository root, after `mvn -q compile` and with `target/runtime-classpath.txt` in place (jtd-run's
`SKILL.md`):

```bash
CP="target/classes;.claude/skills/jtd-run;$(cat target/runtime-classpath.txt)"
javac -cp "$CP" -d .claude/skills/jtd-run .claude/skills/jtd-run/td/ui/tower/TowerArtGame.java .claude/skills/jtd-run/td/ui/LookChecks.java .claude/skills/jtd-run/TowerArt*.java
java -Djava.awt.headless=true -cp "$CP" TowerArtSheets docs/art            # every sheet
java -Djava.awt.headless=true -cp "$CP" TowerArtSheets docs/art heads shots # some of them
java -Djava.awt.headless=true -cp "$CP" TowerArtSheets docs/art looks       # the look checks only
```

Every run first prints the look checks (`docs/UI.md` section 8: readability under each level's light, the saturation band, sibling distance). Each sheet written prints the share of its pixels that changed from the one it replaced and writes a diff image
(changed pixels bright over the dimmed new sheet) to `target/art-diff/`. Every sheet that changed must be one the
change explains; read the diff images, not `git diff --stat`.
