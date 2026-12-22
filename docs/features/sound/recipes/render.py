"""Renders recipes to files: python docs/features/sound/recipes/render.py <package or start of an id>... [--round N]

Without --round it writes a draft, which nobody listens to: audition/set1/<package>/draft/, over the last one. With it,
the sounds go into r<N>/, their records into the package's manifest.json and their ids into ledger.md. A round's file is
never replaced by a different one: --again does it, for a round the owner has not been given yet.
"""
import argparse
import importlib.util
import json
import re
import sys
from pathlib import Path

import soundfile

sys.dont_write_bytecode = True
import kernel  # noqa: E402
import sounds  # noqa: E402

RECIPES = Path(__file__).resolve().parent
SOUND = RECIPES.parent
SET = SOUND / "audition" / "set1"
# A loop's start runs on into the loop and its end takes over from it, so neither begins and ends in silence.
JOINED = ("CUT HEAD", "CUT TAIL")
CATEGORIES = {"amb": "ambience", "sig": "signal", "boss": "boss", "tw": "tower", "sp": "spell", "en": "enemy", "ui": "ui"}


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("wanted", nargs="+")
    options.add_argument("--round", type=int)
    options.add_argument("--again", action="store_true")
    options = options.parse_args()
    chosen = [(path, spec) for path, spec in recipes()
              if any(path.parent.name == word or spec["id"].startswith(word) for word in options.wanted)]
    if not chosen:
        sys.exit(f"no recipe of {' '.join(options.wanted)}")
    for path, spec in chosen:
        render(path, spec, options.round, options.again)


def recipes():
    for path in sorted(RECIPES.glob("E*/*.py")):
        module = importlib.util.module_from_spec(importlib.util.spec_from_file_location(path.stem, path))
        module.__spec__.loader.exec_module(module)
        yield from ((path, spec) for spec in module.SOUNDS)


def render(path, spec, number, again):
    package = SET / path.parent.name
    folder = package / (f"r{number}" if number else "draft")
    folder.mkdir(parents=True, exist_ok=True)
    takes, held = kernel.family(spec)
    names = []
    for variant, take in enumerate(takes, 1):
        for part in sorted(take, key=("start", "", "end").index):
            words = [spec["id"], spec["version"], part, str(variant) if len(takes) > 1 else None]
            names.append(folder / (".".join(filter(None, words)) + ".wav"))
            save(names[-1], take[part], number and not again)

    measured = [sounds.measure(str(name), kind_of(spec, name), kernel.RATE) for name in names]
    if not spec["order"]:
        sounds.flag_siblings(measured)
    whole = [m for m in measured if not is_edge(spec, m["path"])]
    measure, target = kernel.aim(spec)
    levels = [kernel.level_of(m["x"], measure, m["looped"]) for m in whole]
    for m in measured:
        print(sounds.line(m))
    print(f"    {spec['id']}{' ' + spec['version'] if spec['version'] else ''}: {measure} {min(levels):.2f} to {max(levels):.2f},"
          f" target {target:g}")
    flags = [f"{m['name']}: {explained(flag, spec)}" for m in measured for flag in m["flags"]
             if not (is_edge(spec, m["path"]) and flag.startswith(JOINED))]
    if held > 0.05:
        flags.append(explained(f"HELD {held:.1f} dB under its target by the true-peak ceiling", spec))
    if number:
        record(package, ({"order": spec["order"]} if spec["order"] else {}) | {
            "id": spec["id"], "package": path.parent.name, "round": number, "category": CATEGORIES[spec["id"].split(".")[0]],
            "heard": spec["heard"], "kind": "loop" if spec["loop"] else "one-shot", "way": spec["way"],
            "files": [name.relative_to(package).as_posix() for name in names],
            "seconds": round(max(m["seconds"] for m in whole), 3), "level": round(sum(levels) / len(levels), 1),
            "measure": measure, "true_peak": round(max(m["true_peak"] for m in measured), 1),
            "source": path.relative_to(SOUND).as_posix(), "licence": "Apache-2.0", "author": "jTD",
            "listen_for": spec["listen_for"], "flags": flags})
        enter(path, spec)


def kind_of(spec, name):
    """The kind sounds.py judges by: none for the edges of a loop, which are checked for faults only."""
    if is_edge(spec, name):
        return None
    if spec["loop"]:
        return "ambience" if spec["id"].startswith("amb.") else "loop"
    if spec["id"].startswith("ui."):
        return "interface"
    return "frequent" if spec["heard"] == "m" else "rare"


def is_edge(spec, name):
    return spec["loop"] is not None and re.search(r"\.(start|end)(\.\d+)?\.wav$", str(name)) is not None


def save(name, x, keep):
    fresh = name.with_suffix(".new")
    soundfile.write(fresh, x, kernel.RATE, subtype="PCM_16", format="WAV")
    if keep and name.exists() and name.read_bytes() != fresh.read_bytes():
        fresh.unlink()
        sys.exit(f"{name} holds another sound, which the owner may have heard: take the next round, or --again")
    fresh.replace(name)


def explained(flag, spec):
    reason = next((why for word, why in (spec["standing"] or {}).items() if flag.startswith(word)), None)
    if not reason:
        print(f"    !! NO REASON GIVEN in standing= for: {flag}")
    return f"{flag}: {reason or 'no reason given'}"


def record(package, entry):
    path = package / "manifest.json"
    known = json.loads(path.read_text(encoding="utf-8")) if path.exists() else []
    same = lambda other: all(other[key] == entry[key] for key in ("id", "round", "way"))
    lines = [json.dumps(each, ensure_ascii=False) for each in [other for other in known if not same(other)] + [entry]]
    path.write_text("[\n" + ",\n".join(lines) + "\n]\n", encoding="utf-8", newline="\n")


def enter(path, spec):
    ledger = SOUND / "ledger.md"
    line = f"| `set1/{path.parent.name}/r*/{spec['id']}*` | `{path.relative_to(SOUND).as_posix()}` | Apache-2.0 | jTD |\n"
    text = ledger.read_text(encoding="utf-8")
    if line not in text:
        with ledger.open("a", encoding="utf-8", newline="\n") as out:
            out.write(("" if text.endswith("\n") else "\n") + line)


if __name__ == "__main__":
    main()
