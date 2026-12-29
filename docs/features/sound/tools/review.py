"""Builds the page on which the owner judges the sound as the game plays it: python docs/features/sound/tools/review.py [--keep-renders | --only <id>[,<id>]]

It renders every moment of review/questions.json through the game's own mixer (td.SoundPreview, nothing is heard), films the board of
those that are real plays and cuts a short clip for each sound that shows on it, takes the shipped files with the levels the game gives
them, and lays the page into target/sound-review. Needs a JDK, Maven, ffmpeg with libmp3lame and libx264 and the libraries of requirements.txt. --keep-renders takes the last renders as they are, for work on the page alone, --only renders the
moments named and takes the others as they are: right only where nothing changed that the others play or show.
Exit code 1 means that something is missing.
"""
import argparse
import base64
import hashlib
import io
import json
import re
import shutil
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import soundfile

import catalogue

SOUND = Path(__file__).resolve().parent.parent
ROOT = SOUND.parents[2]
SHIPPED = ROOT / "src/main/resources/sound"
JAVA = ROOT / "src/main/java/td/sound"
PREVIEW = ROOT / ".claude/skills/jtd-sound/td"
CLASSES = ROOT / "target/sound-preview"
RENDERS = ROOT / "target/sound"
SITE = ROOT / "target/sound-review"
AT_ONCE = 8
RENDER_SECONDS = 600
MOST_BYTES = 256 * catalogue.MIB  # of one version of the page
# Long files, one by one. The rest go in one file a group, since a publish takes few files.
SINGLY = {"music", "ambience"}
# What sounds while the board shows nothing of it.
NOT_SEEN = ("amb.", "mus.", "ui.refuse", "sig.bonus")
# A clip begins at a full second, where its film can be cut, and at least so long before its sound.
CLIP_LEAD, CLIP_SECONDS, LOOP_CLIP_SECONDS = 0.7, 5, 7


def main():
    options = argparse.ArgumentParser(description=__doc__)
    options.add_argument("--keep-renders", action="store_true")
    options.add_argument("--only", default="", metavar="IDS")
    options = options.parse_args()
    questions = json.loads((SOUND / "review/questions.json").read_text(encoding="utf-8"))
    problems = []

    only = set(filter(None, options.only.split(",")))
    if unknown := only - {moment["id"] for moment in questions["moments"]}:
        sys.exit(f"No moment is called {', '.join(sorted(unknown))}")
    if not options.keep_renders:
        render([moment for moment in questions["moments"] if not only or moment["id"] in only], problems)
    if SITE.exists():
        shutil.rmtree(SITE)
    for folder in ("audio", "moments", "clips", "data"):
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
    with ThreadPoolExecutor(AT_ONCE) as pool:
        for sound, clip in zip(sounds, pool.map(lambda sound: clipped(sound, moments, problems), sounds)):
            sound["clip"] = clip
    share_clips(sounds)
    write_lines("moments.json", moments)
    write_lines("sounds.json", sounds)
    write_lines("checks.json", questions["checks"])
    write_lines("missing.json", questions["missing"])

    size = sum(path.stat().st_size for path in SITE.rglob("*") if path.is_file())
    print(f"{len(moments)} moments of {sum(each['seconds'] for each in moments) / 60:.0f} min, {sum(bool(each['film']) for each in moments)} of them "
          f"filmed, and {len(sounds)} sounds, {sum(bool(each['clip']) for each in sounds)} of them with a clip, "
          f"{size / catalogue.MIB:.1f} MiB in {SITE}")
    if size > MOST_BYTES:
        problems.append(f"room on the page: it may hold {MOST_BYTES / catalogue.MIB:.0f} MiB")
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

    # The longest first, by the render before, so that none is left to run alone at the end.
    lengths = {moment["id"]: wave_of(moment).stat().st_size if wave_of(moment).exists() else sys.maxsize for moment in moments}

    def one(moment):
        wave_of(moment).unlink(missing_ok=True)
        film_of(moment).unlink(missing_ok=True)
        run = subprocess.run(["java", "-Xmx1500m", "-cp", f"{CLASSES};{classpath}", "td.SoundPreview", *moment["args"], "film", f"name=review-{moment['id']}"],
                             cwd=ROOT, capture_output=True, text=True, timeout=RENDER_SECONDS)
        if run.returncode:
            wave_of(moment).unlink(missing_ok=True)
            film_of(moment).unlink(missing_ok=True)
            problems.append(f"{moment['id']} was not rendered: {run.stderr.strip()[-300:]}")
        told = re.search(r"^.*?: (.*lines .*)$\n^(Samples the soft clip bent: \d+)", run.stdout, re.MULTILINE)
        print(moment["id"], "|", " | ".join(told.groups()) if told else "no figures", flush=True)

    with ThreadPoolExecutor(AT_ONCE) as pool:
        list(pool.map(one, sorted(moments, key=lambda moment: -lengths[moment["id"]])))


def wave_of(moment):
    return RENDERS / f"review-{moment['id']}.wav"


def film_of(moment):
    """Only a real play has one: a script of scenes built by hand has no board."""
    return RENDERS / f"review-{moment['id']}.film.mp4"


def joined(moment, target, start=0, seconds=None):
    """The film of the moment and its sound as one MP4, whole or a part that begins at a full second."""
    part = [*(["-ss", str(start)] if start else []), *(["-t", str(seconds)] if seconds else [])]
    subprocess.run(["ffmpeg", "-v", "error", "-y", *part, "-i", film_of(moment), *part, "-i", wave_of(moment), "-map", "0:v", "-map", "1:a", "-map_metadata", "-1",
                    "-c:v", "copy", "-c:a", "aac", "-b:a", "128k", "-movflags", "+faststart", target], check=True)


def clipped(sound, moments, problems):
    """The sound where the board shows it with the fewest others about, as a short film; None where no board shows it."""
    name = sound["id"]
    if name.startswith(NOT_SEEN):
        return None
    places = []
    for order, moment in enumerate(moments):
        if not moment["film"]:
            continue
        begun = [(at, heard) for at, heard, begins in moment["lines"] if begins]
        for at, heard in begun:
            if heard == name and at >= CLIP_LEAD:
                near = [other for when, other in begun if -0.3 <= when - at <= 1.5]
                # At super fast the picture jumps.
                places.append((len(near) - near.count(name) / 2 + 100 * ("speed=superfast" in moment["args"]), order, at))
    if not places:
        print("No clip, as no filmed moment holds it:", name)
        return None
    _, order, at = min(places)
    moment, start = moments[order], int(at - CLIP_LEAD)
    target = SITE / "clips" / f"{name}.mp4"
    joined(moment, target, start, LOOP_CLIP_SECONDS if sound["loop"] else CLIP_SECONDS)
    return {"src": f"clips/{target.name}", "moment": moment["id"], "at": round(at - start, 2)}


def share_clips(sounds):
    """Leaves one file of the clips that are the same cut of a film: sounds that begin within the same second."""
    first = {}
    for clip in filter(None, (sound["clip"] for sound in sounds)):
        path = SITE / clip["src"]
        kept = first.setdefault(digest([path]), clip["src"])
        if kept != clip["src"]:
            path.unlink()
            clip["src"] = kept


def packed(moment, problems):
    """The moment as its film, or as an MP3 where it has none, and the list of what was heard in it: [second, sound, 1 as it begins and 0 as a loop ends]."""
    master = wave_of(moment)
    if not master.exists():
        problems.append(f"{moment['id']} has no render")
        return None
    film = film_of(moment).exists()
    target = SITE / "moments" / f"{moment['id']}.{'mp4' if film else 'mp3'}"
    if film:
        joined(moment, target)
    else:
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", master, "-map_metadata", "-1", "-c:a", "libmp3lame", "-b:a", "128k", target], check=True)
    lines, left_out = [], 0
    for line in master.with_suffix(".cues.tsv").read_text(encoding="utf-8").splitlines()[1:]:
        seconds, _, name, _, outcome = line.split("\t")
        if outcome in ("played", "ended"):
            lines.append([float(seconds), name, int(outcome == "played")])
        else:
            left_out += 1
    return {"id": moment["id"], "group": moment["group"], "name": moment["name"], "shows": moment["shows"], "ask": moment["ask"],
            "src": f"moments/{target.name}", "film": f"moments/{target.name}" if film else "", "args": moment["args"], "seconds": round((master.stat().st_size - 44) / 4 / 44100, 2),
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
        # What the player hears once is small enough for a pack, whatever its group.
        packed_too = group not in SINGLY or all(path.suffix == ".wav" for path, _ in own)
        for path, _ in own:
            if not packed_too:
                shutil.copyfile(path, SITE / "audio" / path.name)
            else:
                packs.setdefault(group, []).append({"src": path.name, "data": base64.b64encode(lossless(path)).decode()})
        listed.append({"id": name, "group": group, "say": told.get("say", ""),
                       "when": told.get("when", ""), "heard": told.get("heard", ""), "music": music,
                       "loop": name in loops or music and name not in ("mus.twins.intro", "mus.twins.end", "mus.menu.theme.out.bed", "mus.monolith.intro",
                                                                              "mus.monolith.breaks", "mus.monolith.opens", "mus.monolith.end",
                                                                              "mus.haunting.intro", "mus.haunting.graves", "mus.haunting.wakes", "mus.haunting.end",
                                                                              "mus.grandmaster.intro", "mus.grandmaster.breaks", "mus.grandmaster.gathers", "mus.grandmaster.end",
                                                                              "mus.warden.intro", "mus.warden.breaks", "mus.warden.end"),
                       "level": level, "master": float(master[1]) if master else 0.0, "doubt": doubts.get(name, ""), "changed": changed.get(name, ""),
                       "said": said.get(name, []), "version": f"{digest(path for path, _ in own)}{level:+g}",
                       "files": [{"src": path.name, "part": part} for path, part in own], "pack": packed_too})
    for group, packed_files in packs.items():
        write_lines(f"audio-{group}.json", packed_files)
    return listed


def lossless(path):
    """The very samples of the file in a third of its room, which every browser decodes; an Ogg as it is."""
    if path.suffix != ".wav":
        return path.read_bytes()
    samples, rate = soundfile.read(path, dtype="int16")
    packed_file = io.BytesIO()
    soundfile.write(packed_file, samples, rate, format="FLAC", subtype="PCM_16")
    return packed_file.getvalue()


def said_before():
    """What the owner said of each sound in the rounds, in short."""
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
