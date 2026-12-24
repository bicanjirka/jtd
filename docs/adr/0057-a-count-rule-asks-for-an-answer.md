# 0057. A count rule asks for an answer, not for a split

- Status: Accepted
- Date: 2026-12-24

## Context
Three Checkstyle rules count: a file's length, the types a class knows, an interface's methods. Each was a hard
stop with one legal answer, a split in the same commit: no line could be added to `checkstyle-debts.xml` and no
limit raised. The stop fell on whichever change crossed the number, mostly at the end of a feature, and what got
through was whatever moved the number:

- `Tower` and `EnemyMob` had been split into parts of at most five methods. They then held 66 and 64 methods over
  twenty interfaces each, and thirty of the parts were named nowhere but an `extends` list. Later features added
  parts of one method because a neighbour was full.
- Sixteen classes knew exactly thirty types. Commit bodies gave the count as the reason a draw joined one sealed
  family and not another, a thing went to one owner and not another, and two of seven tower kinds got a factory.
  A painter that is one exhaustive switch over a sealed family stood at the limit by its shape.
- Three files stood within two lines of six hundred over several commits. In one a comment was joined into one
  line to let a statement in; in another most methods only forward, so its length was its interface's width.

## Decision
- **The numbers and the stop stay.** A count that trips still fails the build.
- **It is answered in one of three ways** (`docs/DESIGN.md` §6): a split along a real seam; a line in
  `checkstyle-debts.xml` with a `TODO.md` entry that names the seam, when the split is not that change's work; or,
  for a unit that is wide by its shape, an exemption by name beside the rule in `checkstyle.xml`, with its reason.
  The change that adds a debt or an exemption names it in its report, where the owner confirms or overrules it.
  Only a count rule's debt may be added; every other rule keeps "fix the code".
- **Code moved only to pass is never an answer**, and each rule's message says which moves those are.
- **A part of an interface is a split only when something takes it alone.** The consumers that use only that part
  are changed to take it; a part that still has no taker is folded back into what extended it.
- **A file is measured in statements**, so comments, blank lines and line breaks cost nothing.
- **The frame's draw records are not counted as known types**: they are one sealed family, and a class that
  switches over it knows one thing.

## Consequences
- A debt is seen in one file and in `TODO.md`, where a distortion was spread through the code unseen. The list of
  debts can grow, so it is the owner's to watch: each added line is named in the report of the change that adds it.
- An exemption is the change's to add and the owner's to overrule. Work that runs unattended does not stop on it,
  and none is added unseen.
- A frame builder is no longer charged for the kinds of draw it emits; its statements and its collaborators still
  count.
- `Tower` and `EnemyMob` are as wide as the actor and say so. Of the twenty-two parts nothing took, seven had
  consumers that used nothing else and now take them; fifteen went back into the whole, which is exempt by name.
  That both are held whole, and that their classes forward, has a `TODO.md` entry.

## Rejected
- *Keeping the hard stop with one answer*: it produced the above.
- *A warning in place of the error*: it passes the build as a line in the middle of the log, among every standing
  one. The stop is what makes a change look; what made it split badly was having one exit.
- *Raising the limits*: the same stop a little later.
- *Keeping a part because it reads as one role*: nothing can check a reading. A taker can be checked.
- *Folding every part nothing took, unlooked at*: seven had consumers that used nothing else of the actor and
  only had to say so.
