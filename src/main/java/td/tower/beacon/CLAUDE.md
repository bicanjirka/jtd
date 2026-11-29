# `td.tower.beacon`

- What a Lit tower receives (`buffFor`) is only a share of the jam and the blinding, never damage, range, fire rate or
  crit. A Beacon never lights another Beacon.
- The light's picture is read from what the tick published (`stirredAt`, `enemiesInLight`, `prismArcs`), never from a
  scan in the frame build.
