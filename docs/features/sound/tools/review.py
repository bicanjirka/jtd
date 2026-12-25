"""Builds the page on which the owner judges the sound as the game plays it: python docs/features/sound/tools/review.py [--keep-renders]

It renders every moment of review/questions.json through the game's own mixer (td.SoundPreview, nothing is heard), takes the
shipped files with the levels the game gives them, and lays the page into target/sound-review. Needs a JDK, Maven, ffmpeg with
libmp3lame and the libraries of requirements.txt. --keep-renders takes the last renders as they are, for work on the page alone.
Exit code 1 means that something is missing.
"""
import argparse
import base64
import hashlib
import json
import re
import shutil
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import catalogue

SOUND = Path(__file__).resolve().parent.parent
ROOT = SOUND.parents[2]
SHIPPED = ROOT / "src/main/resources/sound"
JAVA = ROOT / "src/main/java/td/sound"
PREVIEW = ROOT / ".claude/skills/jtd-sound/td"
CLASSES = ROOT / "target/sound-preview"
RENDERS = ROOT / "target/sound"
SITE = ROOT / "target/sound-review"
AT_ONCE = 4
RENDER_SECONDS = 170
# Long files, one by one. The rest go in one file a group, since a publish takes few files.
SINGLY = {"music", "ambience"}


def main():
    options = argparse.ArgumentParser(description=__doc__)
    options.add_argument("--keep-renders", action="store_true")
    options = options.parse_args()
    questions = json.loads((SOUND / "review/questions.json").read_text(encoding="utf-8"))
    problems = []

    if not options.keep_renders:
        render(questions["moments"], problems)
    if SITE.exists():
        shutil.rmtree(SITE)
    for folder in ("audio", "moments", "data"):
        (SITE / folder).mkdir(parents=True)
    for page in ("index.html", "review.css", "review.js"):
        shutil.copyfile(SOUND / "review" / page, SITE / page)
    shutil.copyfile(SOUND / "catalogue/catalogue.css", SITE / "catalogue.css")

    with ThreadPoolExecutor(AT_ONCE) as pool:
        moments = [each for each in pool.map(lambda moment: packed(moment, problems), questions["moments"]) if each]
    sounds = shipped(questions["doubts"], questions["changed"], problems)
    heard = {line[1] for moment in moments for line in moment["lines"]}
    for sound in sounds:
        if sound["id"] not in heard:
            problems.append(f"{sound['id']} is heard in no moment")
    write_lines("moments.json", moments)
    write_lines("sounds.json", sounds)
    write_lines("checks.json", questions["checks"])
    write_lines("missing.json", questions["missing"])

    size = sum(path.stat().st_size for path in SITE.rglob("*") if path.is_file())
    print(f"{len(moments)} moments of {sum(each['seconds'] for each in moments) / 60:.0f} min and {len(sounds)} sounds, "
          f"{size / catalogue.MIB:.1f} MiB in {SITE}")
    for problem in problems:
        print("MISSING:", problem)
    return 1 if problems else 0


def render(moments, problems):
    maven = shutil.which("mvn")
    path_file = ROOT / "target/runtime-classpath.txt"
    subprocess.run([maven, "-q", "compile", "dependency:build-classpath", f"-Dmdep.outputFile={path_file}"], cwd=ROOT, check=True)
    classpath = f"{ROOT / 'target/classes'};{path_file.read_text().strip()}"
    CLASSES.mkdir(parents=True, exist_ok=True)
    subprocess.run(["javac", "-proc:none", "-cp", classpath, "-d", CLASSES, *PREVIEW.glob("*.java"), *PREVIEW.glob("scripts/*.java")], check=True)

    def one(moment):
        wave_of(moment).unlink(missing_ok=True)
        run = subprocess.run(["java", "-Xmx1500m", "-cp", f"{CLASSES};{classpath}", "td.SoundPreview", *moment["args"], f"name=review-{moment['id']}"],
                             cwd=ROOT, capture_output=True, text=True, timeout=RENDER_SECONDS)
        if run.returncode:
            problems.append(f"{moment['id']} was not rendered: {run.stderr.strip()[-300:]}")
        told = re.search(r"^.*?: (.*lines .*)$\n^(Samples the soft clip bent: \d+)", run.stdout, re.MULTILINE)
        print(moment["id"], "|", " | ".join(told.groups()) if told else "no figures", flush=True)

    with ThreadPoolExecutor(AT_ONCE) as pool:
        list(pool.map(one, moments))


def wave_of(moment):
    return RENDERS / f"review-{moment['id']}.wav"


def packed(moment, problems):
    """The moment as an MP3 and the list of what was heard in it: [second, sound, 1 as it begins and 0 as a loop ends]."""
    master = wave_of(moment)
    if not master.exists():
        problems.append(f"{moment['id']} has no render")
        return None
    target = SITE / "moments" / f"{moment['id']}.mp3"
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", master, "-map_metadata", "-1", "-c:a", "libmp3lame", "-b:a", "192k", target], check=True)
    lines, left_out = [], 0
    for line in master.with_suffix(".cues.tsv").read_text(encoding="utf-8").splitlines()[1:]:
        seconds, _, name, _, outcome = line.split("\t")
        if outcome in ("played", "ended"):
            lines.append([float(seconds), name, int(outcome == "played")])
        else:
            left_out += 1
    return {"id": moment["id"], "group": moment["group"], "name": moment["name"], "shows": moment["shows"], "ask": moment["ask"],
            "src": f"moments/{target.name}", "seconds": round((master.stat().st_size - 44) / 4 / 44100, 2),
            "version": digest([master]), "left_out": left_out, "lines": lines}


def shipped(doubts, changed, problems):
    cues = dict(re.findall(r'^\s+([A-Z_]+)\("([a-z.]+)", CueKind', (JAVA / "scene/Cue.java").read_text(encoding="utf-8"), re.MULTILINE))
    loops = set(re.findall(r'"([a-z.]+)", CueKind\.LOOP', (JAVA / "scene/Cue.java").read_text(encoding="utf-8")))
    levels = {}
    for cue, rule in re.findall(r"row\(Cue\.([A-Z_]+), (.*)\)[,)]", (JAVA / "mix/CueRules.java").read_text(encoding="utf-8")):
        louder = re.search(r"withDecibels\((-?[\d.]+)\)", rule)
        levels[cues[cue]] = float(louder[1]) if louder else 0.0
    for name in sorted(set(cues.values()) - set(levels)):
        problems.append(f"no level found for {name} in CueRules")
    master = re.search(r"MASTER = CueRule\.gain\((-?[\d.]+)\)", (JAVA / "mix/BusLevels.java").read_text(encoding="utf-8"))
    if not master:
        problems.append("no master level found in BusLevels")
    plan, said = catalogue.read_plan(problems), said_before()

    files = {}
    for path in sorted([*SHIPPED.glob("*.wav"), *SHIPPED.glob("*.ogg")], key=lambda path: (path.name.rsplit(".", 2)[0], int(path.stem.rsplit(".", 1)[1]))):
        name = path.name.rsplit(".", 2)[0]
        part = name.rsplit(".", 1)[-1]
        whole = name.removesuffix("." + part) if part in ("start", "end") and name not in cues.values() and not name.startswith("mus.") else name
        files.setdefault(whole, []).append((path, part if whole != name else ""))
    problems += [f"{name} has no file" for name in cues.values() if name not in files]

    listed, packs = [], {}
    for name, own in files.items():
        music = name.startswith("mus.")
        told = plan.get(name) or next((row for key, row in plan.items() if isinstance(key, tuple) and music
                                      and key[0].startswith(name.rsplit(".", 1)[0]) and key[1] == name.rsplit(".", 1)[1]), {})
        level = levels.get(name, 0.0)
        group = "music" if music else catalogue.PREFIXES[name.split(".")[0]]
        for path, _ in own:
            if group in SINGLY:
                shutil.copyfile(path, SITE / "audio" / path.name)
            else:
                packs.setdefault(group, []).append({"src": path.name, "data": base64.b64encode(path.read_bytes()).decode()})
        listed.append({"id": name, "group": group, "say": told.get("say", ""),
                       "when": told.get("when", ""), "heard": told.get("heard", ""), "music": music,
                       "loop": name in loops or music and name not in ("mus.twins.intro", "mus.twins.end"),
                       "level": level, "master": float(master[1]) if master else 0.0, "doubt": doubts.get(name, ""), "changed": changed.get(name, ""),
                       "said": said.get(name, []), "version": f"{digest(path for path, _ in own)}{level:+g}",
                       "files": [{"src": path.name, "part": part} for path, part in own], "pack": group not in SINGLY})
    for group, packed_files in packs.items():
        write_lines(f"audio-{group}.json", packed_files)
    return listed


def said_before():
    """What the owner wrote of each sound in the rounds, word for word."""
    notes = {}
    for path in sorted((SOUND / "verdicts").glob("*.json")):
        for rating in json.loads(path.read_text(encoding="utf-8"))["ratings"]:
            told = rating["data"]
            line = {"round": told.get("round"), "verdict": told.get("verdict"), "note": told.get("note", "").strip()}
            if line["note"] and line not in notes.setdefault(told.get("id"), []):
                notes[told["id"]].append(line)
    return notes


def digest(paths):
    """Which version of a sound an answer is about."""
    whole = hashlib.sha256()
    for path in paths:
        whole.update(path.read_bytes())
    return whole.hexdigest()[:10]


def write_lines(name, records):
    lines = ",\n".join(json.dumps(record, ensure_ascii=False, separators=(",", ":")) for record in records)
    (SITE / "data" / name).write_text(f"[\n{lines}\n]\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    sys.exit(main())
