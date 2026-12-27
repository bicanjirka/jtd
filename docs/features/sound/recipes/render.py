"""Renders recipes to files: python docs/features/sound/recipes/render.py <package or start of an id>... [--round N]

Without --round it writes a draft, which nobody listens to: audition/set1/<package>/draft/, over the last one. With it,
the sounds go into r<N>/, their records into the package's manifest.json and their ids into ledger.md. A round's file is
never replaced by a different one, nor taken away: --again does it, for a round the owner has not been given yet.
"""
import argparse
import importlib.util
import sys
from pathlib import Path

sys.dont_write_bytecode = True
import kernel  # noqa: E402
from records import SOUND, Take, explained, level_of  # noqa: E402

RECIPES = Path(__file__).resolve().parent
CATEGORIES = {"amb": "ambience", "sig": "signal", "boss": "boss", "tw": "tower", "sp": "spell", "en": "enemy", "ui": "ui",
              "loop": "loop"}


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("wanted", nargs="+")
    options.add_argument("--round", type=int)
    options.add_argument("--again", action="store_true")
    options = options.parse_args()
    chosen = [(path, spec) for path, spec in recipes("SOUNDS")
              if any(path.parent.name == word or spec["id"].startswith(word) for word in options.wanted)]
    if not chosen:
        sys.exit(f"no recipe of {' '.join(options.wanted)}")
    for path, spec in chosen:
        render(path, spec, Take(path.parent.name, options.round, options.again))


def recipes(kind):
    """Every recipe of a kind with its file: SOUNDS are the kernel's, CUES the local model's. A file that cannot be read stops no other."""
    for path in sorted(RECIPES.glob("[BE]*/*.py")):
        module = importlib.util.module_from_spec(importlib.util.spec_from_file_location(path.stem, path))
        try:
            module.__spec__.loader.exec_module(module)
        except Exception as fault:
            print(f"!! LEFT OUT {path.parent.name}/{path.name}: {type(fault).__name__}: {fault}", file=sys.stderr)
            continue
        yield from ((path, spec) for spec in getattr(module, kind, ()))


def render(path, spec, take):
    variants, said = kernel.family(spec)
    family, files = ".".join(filter(None, (spec["id"], spec["version"]))), {}
    for number, parts in enumerate(variants, 1):
        for part in sorted(parts, key=("start", "", "end").index):
            words = [family, part, str(number) if len(variants) > 1 else None]
            files[".".join(filter(None, words)) + ".wav"] = parts[part]
    take.save(files, kernel.RATE, family)

    measure, target = kernel.aim(spec)
    found = take.record(({"order": spec["order"]} if spec["order"] else {}) | {
        "id": spec["id"], "category": CATEGORIES[spec["id"].split(".")[0]], "heard": spec["heard"],
        "kind": "loop" if spec["loop"] else "one-shot", "way": spec["way"], "files": list(files), "measure": measure,
        "source": path.relative_to(SOUND).as_posix(), "licence": "PolyForm-Noncommercial-1.0.0", "author": "jTD", "listen_for": spec["listen_for"]},
        spec["standing"], [explained(flag, spec["standing"] or {}) for flag in said])
    levels = [level_of(m, measure) for m in found if m["kind"] != "any"]
    print(f"    {family}: {measure} {min(levels):.2f} to {max(levels):.2f}, target {target:g}")
    if take.number:
        enter(path, spec)


def enter(path, spec):
    ledger = SOUND / "ledger.md"
    line = f"| `set1/{path.parent.name}/r*/{spec['id']}*` | `{path.relative_to(SOUND).as_posix()}` | PolyForm-Noncommercial-1.0.0 | jTD |\n"
    text = ledger.read_text(encoding="utf-8")
    if line not in text:
        with ledger.open("a", encoding="utf-8", newline="\n") as out:
            out.write(("" if text.endswith("\n") else "\n") + line)


if __name__ == "__main__":
    main()
