"""Films each boss's fight with the takes that wait for the owner's word: python docs/features/sound/tools/fights.py [--code <checkout>] [<script>...]

A preview script of td/scripts/ plays the fight, and the newest takes of each boss.* sound, and of all else the last round made, are heard in the place of the game's own files. The films go into
audition/fights, from where catalogue.py lays them over the boss's sounds on its page. Needs a JDK, Maven and ffmpeg. --code names another checkout, for sounds whose code is on a branch.
Exit code 1 means that a film is missing, or that a boss's sound is heard in none.
"""
import argparse
import json
import re
import shutil
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import catalogue

ROOT = catalogue.SOUND.parents[2]
FIGHTS = catalogue.AUDITION / "fights"
AT_ONCE = 5
RENDER_SECONDS = 600
# The bosses as bosses.md heads them, by the script that plays their fight.
SCRIPTS = {
    "WardenSealsHerself": ["The Warden"], "KeeperTurnsTheHour": ["The Keeper of Hours"], "ColossusOpensItsDoor": ["The Iron Colossus", "The Molten Core"],
    "MonolithGoesHome": ["The Monolith"], "TalosThrowsItsShell": ["Talos"], "MinotaurRunsAtTheWalls": ["The Minotaur"], "HauntingLeavesItsMist": ["The Haunting"],
    "PilgrimageRingsItsBell": ["The Pilgrimage"], "LastLapChasesItsShadow": ["The Last Lap"], "GrandmasterMovesHisPieces": ["The Grandmaster"],
    "BlackoutTakesTheLight": ["The Blackout"], "CitadelIsBreached": ["The Citadel"], "ImmaculateIsSoiled": ["The Immaculate"], "VigilKeepsWatch": ["The Vigil"],
    "WinterWalksIn": ["The Long Winter"], "CalderaOpensAndShuts": ["The Caldera"], "LandslideComesApart": ["The Landslide"],
    "UntouchableIsTouched": ["The Untouchable"], "RegrowthThrowsItsTails": ["The Regrowth"],
}


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("--code", type=Path, default=ROOT)
    options.add_argument("scripts", nargs="*", metavar="script")
    options = options.parse_args()
    if unknown := set(options.scripts) - set(SCRIPTS):
        sys.exit(f"No fight is called {', '.join(sorted(unknown))}")
    FIGHTS.mkdir(parents=True, exist_ok=True)
    tried = lay_out(FIGHTS / "tried")
    java = compiled(options.code.resolve())
    with ThreadPoolExecutor(AT_ONCE) as pool:
        missing = [fault for fault in pool.map(lambda script: film(script, java, options.code.resolve()), options.scripts or SCRIPTS) if fault]
    heard = {line.split("\t")[2] for told in FIGHTS.glob("*.cues.tsv") for line in told.read_text(encoding="utf-8").splitlines()[1:]
             if line.endswith("\tplayed")}
    if not options.scripts:
        filmed = {name for name, told in catalogue.read_plan([]).items() if "group" in told}
        missing += [f"{name} is heard in no fight" for name in sorted(tried & filmed - heard)]
    for fault in missing:
        print("MISSING:", fault)
    return 1 if missing else 0


def lay_out(folder):
    """The newest takes of every boss's sound and of all else the last round made, the first way where there are two, under the names the game asks for."""
    shutil.rmtree(folder, ignore_errors=True)
    folder.mkdir()
    chosen = {}
    takes = [(manifest.parent, record) for manifest in sorted(catalogue.SET.glob("*/manifest.json")) for record in json.loads(manifest.read_text(encoding="utf-8"))]
    last = max(record["round"] for _, record in takes)
    for package, record in takes:
        if (record["id"].startswith("boss.") or record["round"] == last) and record["round"] > chosen.get(record["id"], (0,))[0]:
            chosen[record["id"]] = record["round"], package, record["files"]
    for name, (_, package, files) in chosen.items():
        for part in ("", ".start", ".end"):
            own = [file for file in files if (found := re.search(r"\.(start|end)(\.\d+)?\.wav$", file)) and part == "." + found[1] or not found and not part]
            for number, file in enumerate(own, 1):
                shutil.copyfile(package / file, folder / f"{name}{part}.{number}.wav")
    return set(chosen)


def compiled(code):
    target = code / "target"
    subprocess.run([shutil.which("mvn"), "-q", "compile", "dependency:build-classpath", f"-Dmdep.outputFile={target / 'runtime-classpath.txt'}"], cwd=code, check=True)
    path, classes = f"{target / 'classes'};{(target / 'runtime-classpath.txt').read_text().strip()}", target / "sound-preview"
    classes.mkdir(exist_ok=True)
    preview = code / ".claude/skills/jtd-sound/td"
    subprocess.run(["javac", "-proc:none", "-cp", path, "-d", classes, *preview.glob("*.java"), *preview.glob("scripts/*.java")], check=True)
    return ["java", "-Xmx1500m", f"-Djtd.sound.folder={FIGHTS / 'tried'}", "-cp", f"{classes};{path}", "td.SoundPreview"]


def film(script, java, code):
    name, made = f"fight-{script}", code / "target/sound"
    for old in made.glob(f"{name}.*"):
        old.unlink()
    run = subprocess.run([*java, f"scene={script}", "film", f"name={name}"], cwd=code, capture_output=True, text=True, timeout=RENDER_SECONDS)
    if run.returncode or not (made / f"{name}.film.mp4").exists():
        return f"{script} was not filmed: {(run.stderr or run.stdout).strip()[-300:]}"
    (FIGHTS / f"{script}.told.txt").write_text(run.stdout, encoding="utf-8")
    shutil.copyfile(made / f"{name}.cues.tsv", FIGHTS / f"{script}.cues.tsv")
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", made / f"{name}.film.mp4", "-i", made / f"{name}.wav", "-map", "0:v", "-map", "1:a", "-map_metadata", "-1",
                    "-c:v", "copy", "-c:a", "aac", "-b:a", "160k", "-movflags", "+faststart", FIGHTS / f"{script}.mp4"], check=True)
    print(script, f"{(FIGHTS / f'{script}.mp4').stat().st_size / catalogue.MIB:.1f} MiB", flush=True)
    return None


if __name__ == "__main__":
    sys.exit(main())
