# What only making new sounds needs

For step 2 of a round (`SKILL.md`, "The round"). `ledger.md` and `recipes/` lie in `docs/features/sound/`. The instruments and the model lie in its
`audition/`: they are not in git, and measuring needs none of them. What is there already is left alone.

- **The soundfont** MuseScore_General 0.2 (MIT) in `soundfonts/MuseScore_General/`, and **FluidSynth** 2.6.4 in `tools/fluidsynth/`: only for
  scores. Their addresses are in `ledger.md`; the exact paths in `recipes/music/sampler.py`.
- **A recorded drum kit**, Big Rusty Drums (CC0), in `drums/big-rusty/`, only the strokes a score uses: `recipes/M10/kit.py` names its address and plays it by strength.
- **The local model**, Stable Audio 3 Small SFX, from <https://huggingface.co/stabilityai/stable-audio-3-small-sfx>, in `models/sa3-small-sfx/`. The download
  is gated: the owner accepts its licences with their own account, and an agent never does. Its code and the further
  libraries are named at the top of `recipes/L1/local_model.py`. Its outputs carry a licence term of their own, which the script writes into each record.

**The model runs on the slow cores at low priority, and never beside a join or a timed run.** One process has it at a time; another waits for its turn. Without `--round` it makes a draft,
which writes no record and no ledger line. An id is matched by its start, as in `render.py`: `sp.menhir` also runs `sp.menhir.end`.
A render of 3 s takes about 15 s (the first about 30 s) and 3 to 6 GB of memory.

Most of the work is the wording and the seed: draft four or five seeds a wording (`--seeds`), `stats` and one `sheet`, then the
chosen seeds go into the cue. `raw/` keeps every render, so a change of the cut alone (`--cut`) needs no model. The model's
decoder leaves steady thin lines at multiples of 172.27 Hz, which `readout` lists among its tones: they are the model's, not the
sound's, and the script takes them out of a new take. The kept sounds of the first three rounds still have them, as the owner
kept them. Below 1.7 kHz it leaves them in: look there for a bare line. What a wording names cannot be filtered out later, such as the crickets of an evening: word it anew.

```bash
cmd //c "start /b /wait /low /affinity FF000 docs\features\sound\audition\.venv\Scripts\python.exe -I docs\features\sound\recipes\L1\local_model.py ui.sell --round 4"
```
