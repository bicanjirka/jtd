---
name: jtd-dead-code-sweep
description: Find jTD production code that only tests call, or nothing calls - methods, constructors, fields, classes and inlined constants - from the compiled classes, past what kept.txt keeps on purpose. Use when asked for a dead-code sweep or check, or to find unused or test-only code in src/main/java.
---

No build check finds production code only tests call, and the IDE's on-the-fly inspection counts a test's call as a
use. `sweep.py` reads the bytecode instead (`javap`), so it needs no IDE.

```bash
mvn -q test-compile
python .claude/skills/jtd-dead-code-sweep/sweep.py            # new candidates only
python .claude/skills/jtd-dead-code-sweep/sweep.py --all      # with what kept.txt keeps
python .claude/skills/jtd-dead-code-sweep/sweep.py --records  # with record accessors only tests read
```

Each line is `kind`, the member (`td/pkg/Class.name` and its JVM descriptor) and what calls it: `nothing` or `tests
only`. `skill?` means the name occurs in a `.claude/skills` source: those tools compile against `target/classes` by
hand, so the bytecode cannot see them. Read the hit before deleting. `stale` names a `kept.txt` line whose member is
now used or gone: delete that line.

The checks and what each cannot see (the docstring of `sweep.py` has the detail):

- **Methods and constructors**: the name and descriptor must occur in a production constant pool. An override
  counts as used when any call of that name and descriptor exists, so a dead override is missed, never invented.
  Swing and AWT callbacks are skipped by name, anonymous classes whole.
- **Fields**: no production `Fieldref` reads them. A compile-time constant is inlined, so it is left to the next check.
- **Constants**: a `static final` whose name occurs nowhere in `src/main/java` and `.claude/skills` besides its
  declarations. Two classes declaring the same name hide each other.
- **Classes**: no other production class names them in a descriptor, supertype, annotation, instruction or method
  handle. A class used only through its constants or nested types shows up here.

## Acting on a candidate

1. `nothing`: delete it, then run the sweep again, since a deletion can orphan what only it called.
2. `tests only`: delete it with the test that alone calls it, unless it is a read-only seam a test watches the game
   through, a catalogue walk, vocabulary a planned node needs (`TODO.md`) or a fixture many tests build on. Before
   deleting a test, make sure the harm it guarded has a test of its own (`src/test/java/td/CLAUDE.md`).
3. Keeping one: add it to `kept.txt` under the reason that fits, in the commit that decides it.
4. Afterwards, `mvn verify`, then compile the skill tools as `jtd-run` builds them, plus
   `.claude/skills/jtd-balance-tools/td/ui/tower/BalanceBook.java` and `.claude/skills/jtd-tower-retune/DpsProbe.java`:
   a name grep misses the overload one of them calls.
