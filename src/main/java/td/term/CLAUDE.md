# `td.term`

- Every player-facing name is a `Term` owned by a domain enum (`EffectKind`, `TowerTerm`). Player text is
  `TermText`, never a `String` that names a term.
- A number in a text comes from the constant or rule that holds it, written with `TermNumbers`.
