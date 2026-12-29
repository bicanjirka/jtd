# Recipes: every effect and ambience as text

`kernel.py` makes the sounds, `render.py` writes the files, `E1/` and `E2/` hold the recipes, `B1/` to `B4/` those of the bosses (`../bosses.md`), a file a boss.
`L1/` holds the first takes asked of the local model, `F1/` the recordings found, `M1/` to `M9/` the scores, `music/` what renders a score and
what balances one by figures (`balance.py`).
In such a file `SOUNDS` are the kernel's recipes and `CUES` what is asked of the local model, written with `shot`, `loop`, `part` and `bed` of `model.py`. Run from the
repository's root:

```bash
PY=docs/features/sound/audition/.venv/Scripts/python
$PY docs/features/sound/recipes/render.py ui.build            # a draft: a package (E2) or the start of an id
$PY docs/features/sound/recipes/render.py E2 --round 1        # a round: files, manifest.json, a ledger line
```

A round never replaces a file by a different one; `--again` does, only for a round the owner has not been given. A score goes the
same way, from `docs/features/sound`: `python -m recipes.M1.ridge_b` asks its questions, `... draft` and `... 1` render it.
After a change of the limits, `tools/sounds.py refresh <manifest.json>` brings the records' figures and flags in step.

## Writing one

A recipe is a `sound(id, layers..., values)` in its file's `SOUNDS`; copy `E2/ui.py`. A layer is a source (`tone`, `noise`,
`strike`, `grains`, `arc`, `impulse`), a time (`at`, `attack`, `hold`, `fall`), a colour (`above`, `below`, `around`) and a `gain`.
Any of these that moves takes points `[(seconds, value), ...]` or `wander(low, high, hold)`.

- `gain` is measured after all shaping: 0 for the main layer, the others under it. The sound's own level is its class's.
- `fall` is the way down by 60 dB: about a third of it is heard, so a body of 60 ms needs a `fall` near 0.18, or a `hold`.
- Variant 1 is the recipe as written; `vary` spreads the others. Its `time` moves `at` too: layers that must land together drift
  apart with it, so a sound with a late landing keeps `time` small. A pitched signal leaves `pitch` out, so it stays in key.
- Every random number hangs on the id, the variant and the layer's name (a named `wander`: on its name). Change one layer and
  the others stay; rename it and it is drawn anew.
- Detuned `voices` start at chance phases and can cancel a note's lowest partial for its whole length: a signal takes one voice.
- A layer without `fall` in a loop is a bed. Detuned `voices` in a loop beat in a regular cycle: use one voice whose pitch wanders.
- Two wanderers with the same name and hold move together: a gust's `level` and its `below`.
- `version(SOUND, "heavier", low=dict(gain=0))` is the second take to offer; `sequence(id, [layers, layers...])` is played in order.
- `lead` is silence before a one-shot, exact to the sample and outside `seconds`.
- A loop's `start` and `end` are `(seconds, [layers])`; the bed fades in and out by itself.
- A flag stays only with its reason in `standing`, by its whole name. A sound HELD by the ceiling is too spiky: a longer body, or
  some `drive`. One CUT SHORT still sounds where `seconds` ends: give it more of them, or its longest layer a shorter `fall`.

## Correcting one

| The owner says | Change |
|---|---|
| shorter, longer | `fall` or `hold` of the longest layer |
| less bright, harsh | `below` of the top layers, or their `gain` |
| more weight; lost on the laptop | `gain` of the low layer; its `drive`, or a quiet layer over 250 Hz |
| too sharp, clicks | `attack` 0.002 to 0.005, `gain` of the transient |
| too far, too near | `air`, in dB |
| louder, softer | `trim`, in dB |
