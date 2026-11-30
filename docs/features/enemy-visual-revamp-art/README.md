# Enemy visual revamp: concept art

Concept for [`FEATURE-enemy-visual-revamp.md`](../FEATURE-enemy-visual-revamp.md): six pilot beings, drawn by lab code,
not by the game.

| File | Shows |
|---|---|
| `pilots.png` | Each pilot beside today's body at 1x and 3x, a wave on a lane, the Knight at every rank |
| `turning.png` | Eight facings of four pilots, lit as bodies are today (upper rows) and by the way a face faces (lower) |
| `motion.png` | One stride in six poses, a cast winding up, a death by material |
| `walk.gif` | The pilots walking a ring at 2.5x and 1x: gait and turning together |

The lab is `.claude/skills/run-jtd/td/ui/enemy/EnemyConcepts.java` (the beings and their painter) and
`.claude/skills/run-jtd/EnemyConceptSheets.java` (the sheets). From the repository root, after `mvn -q compile` and
with `target/runtime-classpath.txt` in place (run-jtd's `SKILL.md`):

```bash
CP="target/classes;.claude/skills/run-jtd;$(cat target/runtime-classpath.txt)"
javac -cp "$CP" -d target/enemy-lab .claude/skills/run-jtd/td/ui/enemy/EnemyConcepts.java .claude/skills/run-jtd/Film.java .claude/skills/run-jtd/EnemyConceptSheets.java
java -Djava.awt.headless=true -cp "target/enemy-lab;$CP" EnemyConceptSheets docs/features/enemy-visual-revamp-art gif
```
