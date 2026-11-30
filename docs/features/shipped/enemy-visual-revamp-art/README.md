# Enemy visual revamp: concept art and what shipped

Concepts for [`FEATURE-enemy-visual-revamp.md`](../FEATURE-enemy-visual-revamp.md): six pilot beings, drawn by lab
code, not by the game. Two concepts, the second made after the first was reviewed:

- `painted-*`: soft, round little beings with faces, painted as gouache (the current concept).
- `figures-*`: standing figures built from flat-toned solids (the first concept).

| File | Shows |
|---|---|
| `*-pilots.png` | Each pilot beside today's body at 1x and 3x, a wave on a lane, the Knight at every rank |
| `*-turning.png` | Eight facings of the pilots; the figures under two lightings |
| `*-motion.png` | One stride in six poses, a cast winding up, a death by material |
| `*-walk.gif` | The pilots walking a ring at 2.5x and 1x: gait and turning together |
| `shipped-roster.png` | What shipped: every enemy as Grunt and Boss at 1x and 2x, at its real body size, on its level's floor |
| `shipped-walk.gif` | What shipped: eight of the beings walking a ring |

These PNGs are history: the lab code that drew them is gone, and the painted beings are now the game's own
(`src/main/java/td/ui/enemy`). The game's beings are rendered by the roster sheet tool, `EnemyRosterSheets` in
`.claude/skills/run-jtd`; its command is in run-jtd's `SKILL.md`.
