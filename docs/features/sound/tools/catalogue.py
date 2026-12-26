"""Builds the sound catalogue's site from the makers' manifests: python docs/features/sound/tools/catalogue.py

Needs ffmpeg on the path and the libraries of requirements.txt, which measure the loudness of rival takes. Exit code 1 means
that something listed was left out or that the site is larger than the page may be. One update of the page takes 256 files and 64 MiB,
so a round goes there in several, `data/` last.
"""
import argparse
import contextlib
import json
import re
import shutil
import subprocess
import sys
import wave
from collections import Counter
from pathlib import Path

import sounds

SOUND = Path(__file__).resolve().parent.parent
AUDITION = SOUND / "audition"
SET = AUDITION / "set1"
SOURCE = SOUND / "catalogue"
SITE = AUDITION / "catalogue" / "site"
FIXTURE = "fixture"
LONGEST_WAV_SECONDS = 2.0
LOUDEST_STRETCH_SECONDS = 0.4
MIB = 1024 * 1024
MOST_FILES, MOST_FILE_BYTES = 512, 32 * MIB  # of one version of the page
NEEDED = ("id", "package", "round", "category", "heard", "kind", "way", "files")
COPIED = ("id", "way", "package", "round", "category", "heard", "kind", "set", "stem", "bars", "bpm", "key",
          "level", "order", "listen_for", "source", "licence", "author")


SOUND_COLUMNS = {"Id": None, "What it must say": "say", "Heard": "heard", "Kind": "kind", "R": "first_round"}
STEM_COLUMNS = {"Set": None, "Stem": None, "What it carries": "say", "When the game plays it": "when"}
BOSSES = "bosses.md"
BRIEFS = ("first-set.md", BOSSES)  # a boss's sounds stand on the page under its own name
PREFIXES = {"amb": "ambience", "sig": "signal", "boss": "boss", "tw": "tower", "sp": "spell", "en": "enemy", "ui": "ui",
            "loop": "loop"}


def main():
    options = argparse.ArgumentParser(description=__doc__)
    options.add_argument("--fixture", action="store_true", help="show the test tones instead of the makers' sounds")
    options = options.parse_args()

    problems = []
    made = read_manifests(options.fixture, problems)
    records = without_settled(newest_with_before(made, problems))
    # Emptied, not removed: Windows keeps a folder that a local web server stands in.
    for old in SITE.iterdir() if SITE.exists() else ():
        shutil.rmtree(old) if old.is_dir() else old.unlink()
    shutil.copytree(SOURCE, SITE, dirs_exist_ok=True)
    audio = Audio(problems)
    plan = read_plan(problems)
    entries = [entry for entry in (page_entry(new, old, plan, audio) for new, old in records) if entry]
    ways = Counter(entry["id"] for entry in entries)
    for entry in entries:
        entry["second_way_coming"] = entry.pop("first_round", "").endswith("+") and ways[entry["id"]] == 1
    match_loudness(entries, audio.masters)
    waiting = list(unmade(plan, made))
    write_lines("catalogue.json", entries)
    write_lines("unmade.json", waiting)
    write_lines("fights.json", list(serve_fights()))

    print(f"{len(entries)} records and {len(waiting)} not made yet in {SITE}")
    for problem in problems:
        print("LEFT OUT:", problem)
    publishable = within_limits()
    return 0 if publishable and not problems else 1


def serve_fights():
    """The films that fights.py left, each with the bosses it shows and when each of their sounds begins in it: [second, sound]."""
    import fights  # which itself builds on this file
    for script, bosses in fights.SCRIPTS.items():
        film = fights.FIGHTS / f"{script}.mp4"
        if not film.exists():
            continue
        (SITE / "fights").mkdir(exist_ok=True)
        shutil.copyfile(film, SITE / "fights" / film.name)
        lines = [line.split("\t") for line in film.with_suffix(".cues.tsv").read_text(encoding="utf-8").splitlines()[1:]]
        yield {"bosses": bosses, "src": f"fights/{film.name}",
               "lines": [[float(at), name] for at, _, name, _, outcome in lines if outcome == "played" and name.startswith("boss.")]}


def write_lines(name, records):
    lines = ",\n".join(json.dumps(record, ensure_ascii=False) for record in records)
    (SITE / "data" / name).write_text(f"[\n{lines}\n]\n", encoding="utf-8", newline="\n")


def read_manifests(fixture, problems):
    paths = sorted(SET.glob("*/manifest.json"))
    made = [path for path in paths if path.parent.name != FIXTURE]
    chosen = made if made and not fixture else [path for path in paths if path.parent.name == FIXTURE]
    records = []
    for path in chosen:
        try:
            listed = json.loads(path.read_text(encoding="utf-8"))
        except ValueError as fault:
            problems.append(f"{path}: not readable as JSON ({fault})")
            continue
        for record in listed:
            missing = [field for field in NEEDED if field not in record]
            if missing:
                problems.append(f"{path}: {record.get('id', 'a record')} lacks {', '.join(missing)}")
            else:
                records.append({**record, "folder": path.parent})
    print("Read", ", ".join(path.parent.name for path in chosen) or "no manifest")
    return records


def newest_with_before(records, problems):
    takes = {}
    for record in records:
        rounds = takes.setdefault((record["id"], record.get("stem"), record["way"]), {})
        if record["round"] in rounds:
            problems.append(f"{record['folder'].name}: {record['id']}, way '{record['way']}', round {record['round']} "
                            "is listed twice; two versions of one sound need two values of 'way'")
        else:
            rounds[record["round"]] = record
    pairs = []
    for rounds in takes.values():
        newest = sorted(rounds, reverse=True)
        pairs.append((rounds[newest[0]], rounds[newest[1]] if len(newest) > 1 else None))
    return pairs


def without_settled(pairs):
    """Of a sound the owner has judged in an earlier round, only the take that ships: its rivals and what stood before it have done their
    work, and the page has no room for them. One that does not ship at all stays only where a scene of the page plays it. The newest
    round, the music and what is not judged yet stay whole."""
    import records
    import ship
    takes = [take for path in sorted(SET.glob("*/manifest.json")) if path.parent.name != FIXTURE for take in records.read(path)]
    ratings = [rating["data"] for path in sorted((SOUND / "verdicts").glob("*.json")) for rating in records.read(path)["ratings"]]
    open_still = []
    with contextlib.redirect_stdout(None):
        picked = {(take["id"], take["way"], take["round"]) for _, take, _ in ship.picks(takes, ratings, open_still)}
    unjudged, shipped = {line.split(":")[0] for line in open_still}, {id for id, _, _ in picked}
    played = (SOURCE / "data" / "scenes.json").read_text(encoding="utf-8")
    latest = max((new["round"] for new, _ in pairs), default=0)
    for new, old in pairs:
        if new["round"] == latest or new["id"].startswith("mus.") or new["id"] in unjudged:
            yield new, old
        elif new["id"] not in shipped:
            if f'"{new["id"]}"' in played:
                yield new, None
        elif found := next((take for take in (new, old) if take and (take["id"], take["way"], take["round"]) in picked), None):
            yield found, None


def read_plan(problems):
    """The whole set from the briefs' tables: {sound id or (set, stem): what the page says of it}."""
    plan = {}
    for brief, heading, header, rows in ((brief, *table) for brief in BRIEFS for table in tables((SOUND / brief).read_text(encoding="utf-8"))):
        columns = SOUND_COLUMNS if "Id" in header else STEM_COLUMNS if "Stem" in header else {}
        missing = [name for name in columns if name not in header]
        if missing:
            problems.append(f"{brief}, {heading}: the table | {' | '.join(header)} | lacks {', '.join(missing)}")
            continue
        sets = []
        for row in rows if columns else ():
            cells = dict(zip(header, row))
            told = {field: cells[name].replace("`", "") for name, field in columns.items() if field}
            if "Id" in header:
                plan[cells["Id"].strip("`")] = told | ({"group": heading.split(" (")[0]} if brief == BOSSES else {})
            else:
                sets = re.findall(r"`(mus\.[^`]+)`", cells["Set"]) or sets
                plan |= {(name, cells["Stem"].strip("`")): told for name in sets}
    return plan


def tables(text):
    """Each table: the heading it stands under, its header and its rows."""
    block, heading = [], ""
    for line in [*text.splitlines(), ""]:
        if line.startswith("|"):
            block.append([cell.strip() for cell in line.strip("|").split("|")])
        elif block:
            yield heading, block[0], block[2:]
            block = []
        if line.startswith("#"):
            heading = line.lstrip("# ")


def unmade(plan, entries):
    """What the plan names and no manifest holds yet."""
    made = {entry["id"] for entry in entries} | {(entry.get("set"), entry.get("stem")) for entry in entries}
    categories = PREFIXES | {entry["id"].split(".")[0]: entry["category"] for entry in entries}
    for key, told in plan.items():
        if key in made:
            continue
        if isinstance(key, tuple):
            yield {"set": key[0], "stem": key[1], **told}
        else:
            prefix = key.split(".")[0]
            yield {"id": key, "category": categories.get(prefix, prefix), **told}


def match_loudness(entries, masters):
    """Gives every file of a sound made in several ways the gain that brings it to the quietest file's loudness.

    A loop is matched by its integrated loudness, what is played once by its loudest stretch: a long quiet tail lowers
    the integrated figure of a clap, and matching that would leave its strike the louder one.
    """
    rivals = {}
    for entry in entries:
        rivals.setdefault(entry["id"], []).append(entry)
    for name, ways in rivals.items():
        if len(ways) < 2:
            continue
        by_loop = all(way["kind"] == "loop" for way in ways)
        measured = [(way, file, *both_loudnesses(masters[file["src"]], way["kind"] == "loop"))
                    for way in ways for file in way["files"] if "part" not in file]
        rule = [integrated if by_loop and integrated is not None else stretch for _, _, stretch, integrated in measured]
        print(f"{name}, matched by {'integrated loudness' if by_loop else 'the loudest 400 ms'} at {min(rule):.1f} LUFS")
        print("  gain dB | after it: loudest 400 ms | integrated | file")
        for (way, file, stretch, integrated), level in zip(measured, rule):
            file["match_db"] = gain = round(min(rule) - level, 1) + 0.0  # never "-0.0"
            whole = "     -" if integrated is None else f"{integrated + gain:6.1f}"
            print(f"  {gain:7.1f} | {stretch + gain:24.1f} | {whole:>10} | {file['src']} ({way['way']})")


def both_loudnesses(master, looped):
    samples, rate = sounds.load(str(master))
    window = round(LOUDEST_STRETCH_SECONDS * rate)
    heard = sounds.k_weighted(sounds.around(samples, window, window, looped), rate)
    stretch = float(sounds.lufs(sounds.window_power(heard, window, max(1, rate // 200)).max()))
    return stretch, sounds.loudness(samples, rate, looped)[1]


def page_entry(record, before, plan, audio):
    files = audio.serve(record)
    if not files:
        return None
    told = plan.get((record.get("set"), record.get("stem"))) or plan.get(record["id"]) or {}
    entry = told | {field: record[field] for field in COPIED if field in record}
    entry["flags"] = [flag if isinstance(flag, str) else json.dumps(flag, ensure_ascii=False)
                      for flag in record.get("flags", [])]
    entry["files"] = files
    entry["links"] = re.findall(r"https://[^\s;]+", record.get("source", ""))
    earlier = audio.serve(before) if before else []
    if earlier:
        entry["before"] = {"round": before["round"], "files": earlier,
                           **{field: before[field] for field in ("level", "bars", "bpm", "key") if field in before}}
    return entry


class Audio:
    def __init__(self, problems):
        self.problems = problems
        self.served, self.masters = {}, {}

    def serve(self, record):
        files = [self.serve_file(record, name) for name in record["files"]]
        return [file for file in files if file]

    def serve_file(self, record, name):
        master = (record["folder"] / name).resolve()
        try:
            with wave.open(str(master), "rb") as sound:
                rate, seconds = sound.getframerate(), sound.getnframes() / sound.getframerate()
        except (OSError, EOFError, wave.Error) as fault:
            self.problems.append(f"{record['id']}: {master} ({fault})")
            return None
        packed = record["kind"] == "loop" or "stem" in record or seconds > LONGEST_WAV_SECONDS
        inside = master.relative_to(SET if master.is_relative_to(SET) else AUDITION)
        served = Path("audio") / (inside.with_suffix(".ogg") if packed else inside)
        if served not in self.served:
            self.served[served] = self.write(master, SITE / served, packed)
        if not self.served[served]:
            return None
        self.masters[served.as_posix()] = master
        # The page takes a loop's end from the master, not from what the decoder returns.
        file = {"src": served.as_posix(), "seconds": round(seconds, 6), "rate": rate}
        part = re.search(r"\.(start|end)(\.\d+)?$", master.stem)
        return file | ({"part": part[1]} if part and record["kind"] == "loop" else {})

    def write(self, master, target, packed):
        target.parent.mkdir(parents=True, exist_ok=True)
        if not packed:
            shutil.copyfile(master, target)
            return True
        run = subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", str(master), "-map_metadata", "-1",
                              "-c:a", "libvorbis", "-q:a", "5", str(target)], capture_output=True, text=True)
        if run.returncode:
            self.problems.append(f"ffmpeg could not convert {master}: {run.stderr.strip()}")
        return run.returncode == 0


def within_limits():
    """Prints the site's size, and says whether one version of the page can hold it."""
    sizes = {path: path.stat().st_size for path in SITE.rglob("*") if path.is_file()}
    largest = max(sizes, key=sizes.get)
    print(f"{len(sizes)} files of {MOST_FILES}, {sum(sizes.values()) / MIB:.2f} MiB, "
          f"largest {largest.relative_to(SITE).as_posix()} with {sizes[largest] / MIB:.2f} MiB of {MOST_FILE_BYTES // MIB}")
    over = [what for what, used, most in (("file count", len(sizes), MOST_FILES), ("largest file", sizes[largest], MOST_FILE_BYTES)) if used > most]
    for what in over:
        print(f"TOO LARGE: the {what} is over the limit of one version of the page")
    return not over


if __name__ == "__main__":
    sys.exit(main())
