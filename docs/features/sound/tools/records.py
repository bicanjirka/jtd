"""The files of a sound and its record in the package's manifest.json: what is never replaced, what is measured, what is
the maker's. render.py, found.py and score.py write through Take; sounds.py refresh measures a manifest's files again."""
import json
import os
import re
import sys
from dataclasses import dataclass
from pathlib import Path

import soundfile

import sounds

SOUND = Path(__file__).resolve().parent.parent
# The takes lie in one checkout and in no commit: another worktree is told where.
AUDITION = Path(os.environ.get("JTD_AUDITION") or SOUND / "audition")
SET = AUDITION / "set1"
UNEXPLAINED = "no reason given"
# A loop's start runs on into the loop and its end takes over from it, so neither begins and ends in silence.
JOINED = ("CUT HEAD", "CUT TAIL")
ORDER = ("id", "package", "round", "category", "heard", "kind", "way", "order", "files", "seconds", "level", "measure", "true_peak",
         "set", "stem", "bars", "bpm", "key", "source", "licence", "author", "listen_for", "flags")


@dataclass(frozen=True)
class Take:
    """What one run makes of a package: a round, or with no number a draft, which nobody listens to and which has no record."""
    package: str
    number: int | None = None
    again: bool = False

    @property
    def folder(self):
        return SET / self.package / (f"r{self.number}" if self.number else "draft")

    def save(self, files, rate, family=None):
        """Writes {name: samples}: all of them, or none where a round holds other sounds. `family` is the start its variants'
        names share: those the family no longer has are removed."""
        fresh = {}
        for name, samples in files.items():
            path = self.folder / name
            path.parent.mkdir(parents=True, exist_ok=True)
            fresh[path] = path.with_suffix(".new")
            soundfile.write(fresh[path], samples, rate, subtype="PCM_16", format="WAV")
        manifest = self.folder.parent / "manifest.json"
        # A sound whose id only adds ".start" or ".end" to this one is another sound, and keeps its files.
        others = {record["id"] for record in (read(manifest) if manifest.exists() else [])}
        parts = "|".join(part for part in ("start", "end") if f"{family}.{part}" not in others)
        stale = [path for path in self.folder.glob("*.wav") if family and path not in fresh
                 and re.fullmatch(re.escape(family) + rf"(\.({parts}))?(\.\d+)?\.wav", path.name)]
        other = [path for path, new in fresh.items() if path.exists() and path.read_bytes() != new.read_bytes()]
        if self.number and not self.again and other + stale:
            for new in fresh.values():
                new.unlink()
            sys.exit(f"{(other + stale)[0]} holds another sound, which the owner may have heard: take the next round, or --again")
        for path, new in fresh.items():
            new.replace(path)
        for path in stale:
            path.unlink()
            print(f"    removed {path.name}, which the family no longer has")

    def record(self, entry, standing=None, notes=()):
        """Measures the files that `entry` names, prints what was found and, in a round, puts the record into the manifest.
        `standing` is the reason for each flag left standing, by its name; `notes` are the maker's own flags."""
        entry = entry | {"package": self.package, "round": self.number, "flags": list(notes),
                         "files": [f"{self.folder.name}/{name}" for name in entry["files"]]}
        found, entry = measured(self.folder.parent, entry, standing or {})
        for m in found:
            print(sounds.line(m))
        for flag in entry["flags"]:
            if flag.endswith(f": {UNEXPLAINED}"):
                print(f"    !! NO REASON GIVEN for: {flag}")
        if self.number:
            path = self.folder.parent / "manifest.json"
            known = read(path) if path.exists() else []
            place = next((i for i, other in enumerate(known) if all(other[key] == entry[key] for key in ("id", "round", "way"))), len(known))
            known[place:place + 1] = [entry]
            write(path, known)
        return found


def explained(flag, standing):
    return f"{flag}: {standing.get(sounds.fault(flag)) or UNEXPLAINED}"


def measured(package, record, standing):
    """The files as sounds.py finds them, and the record with what is measured renewed. A flag with a file's name before it was
    measured; one without is the maker's own and stays."""
    looped = record["kind"] == "loop"
    kind = sounds.kind_for(record["id"], record["heard"], looped)
    found = [sounds.measure(str(package / file), "any" if looped and sounds.is_edge(file) else kind) for file in record["files"]]
    if "order" not in record:
        sounds.flag_siblings(found)
    whole = [m for m in found if m["kind"] != "any"]
    measure = record.get("measure", "I")
    levels = [level_of(m, measure) for m in whole]
    flags = [f"{m['name']}: {explained(flag, standing)}" for m in found for flag in m["flags"]
             if not (m["kind"] == "any" and sounds.fault(flag) in JOINED)]
    record = record | {
        "seconds": round(max(m["seconds"] for m in whole), 3), "level": round(sum(levels) / len(levels), 1), "measure": measure,
        "true_peak": round(max(m.get("true_peak", -120.0) for m in found), 1),
        "flags": flags + [flag for flag in record["flags"] if not parted(flag)[0]]}
    return found, {key: record[key] for key in sorted(record, key=lambda key: ORDER.index(key) if key in ORDER else len(ORDER))}


def level_of(m, measure):
    return m.get({"peak": "true_peak", "L200": "l200", "I": "integrated"}[measure], -120.0)


def parted(flag):
    """A flag's file (None for the maker's own), its text and its reason."""
    return re.fullmatch(r"(?:(\S+\.wav): )?(.*?)(?:: (.*))?", flag).groups()


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def write(path, records):
    path.write_text("[\n" + ",\n".join(json.dumps(each, ensure_ascii=False) for each in records) + "\n]\n", encoding="utf-8", newline="\n")


def refresh(manifests):
    """Keeps a maker's reason for a flag that still stands, drops a flag that does not and marks a new one as unexplained."""
    if not manifests:
        sys.exit("refresh <manifest.json>...")
    for path in map(Path, manifests):
        records = read(path)
        for i, old in enumerate(records):
            had = {(file, sounds.fault(text)): (text, reason) for file, text, reason in map(parted, old["flags"]) if file}
            standing = {name: reason for (_, name), (_, reason) in had.items() if reason != UNEXPLAINED}
            _, records[i] = measured(path.parent, old, standing)
            has = {(file, sounds.fault(text)): text for file, text, _ in map(parted, records[i]["flags"]) if file}
            said = [f"GONE {file}: {had[file, name][0]}" for file, name in had if (file, name) not in has]
            said += [f"NEW {file}: {text}" for (file, name), text in has.items() if (file, name) not in had]
            said += [f"{key} {old.get(key)} -> {records[i][key]}" for key in ("seconds", "level", "true_peak") if old.get(key) != records[i][key]]
            print(f"{old['package']} r{old['round']} {old['id']} ({old['way']}): {'in step' if not said else ''}", *said, sep="\n    ")
        write(path, records)
