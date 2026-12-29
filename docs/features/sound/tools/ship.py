"""The only way from a kept take into the game: puts the files of every sound the owner kept into src/main/resources/sound,
with NOTICES.txt beside them. It needs audition/, where the takes lie, and ffmpeg with libvorbis on the path.

    python docs/features/sound/tools/ship.py

What sounds once goes in as its WAV, byte for byte; loops, stems, what STREAMED names and the long sounds of the bosses are encoded
as Ogg Vorbis. A file whose
source has not changed is never written again. It writes nothing at all while anything is refused."""
import hashlib
import re
import subprocess
import sys
from collections import Counter
from dataclasses import dataclass
from fnmatch import fnmatchcase
from pathlib import Path

import soundfile

import records
import sounds

SHIPPED = records.SOUND.parents[2] / "src" / "main" / "resources" / "sound"
NOTICES = SHIPPED / "NOTICES.txt"
RATE = 44100
QUALITY = "5"
STREAMED = ("amb.thunder.far", "amb.hour.back", "amb.gust")  # sounds once, but long and in stereo
BOSSES = ("B1", "B2", "B3", "B4")
LONGEST_WAV_SECONDS = 2.0  # of a boss's sound: the catalogue served the longer ones as this same Ogg, so that is what the owner kept


@dataclass(frozen=True)
class Row:
    """A pick the ratings alone do not give. Without a way, nothing ships; `drops` is the part of the file's name that told
    the versions apart, `takes` the sound whose takes play under this name."""
    ids: str
    source: str
    way: str | None = None
    round: int = 0
    drops: str = ""
    takes: str = ""


# The first row that fits an id counts.
EXCEPTIONS = (
    Row("tw.burst.arc", "the owner in a popup, 2026-12-30: no sound for the Arc for now; rounds 51 and 52 refused"),
    Row("sp.stormcloud.bolt", "the owner in a popup, 2026-12-30: the cloud tells its bolts"),
    Row("loop.stormcloud", "the owner in a popup, 2026-12-30: chosen blind of two", "model", 52),
    Row("amb.rain", "no rating; the owner's answer to Q2, rain from code; blind, no difference", "code", 1),
    Row("ui.spell.ready.stormcloud", "kept in a question after the round: the export's notes, popup-2026-12-23", "code", 3),
    Row("ui.spell.ready", "kept, then replaced by one sound for each spell"),
    Row("mus.ridge.C.bed", "the owner's order in the session, 2026-12-30: lift every finished track but three; kept in the session, 2026-12-30, once heard beside the old; before, the owner's choice, round 2; B was kept too", "score", 50, ".C"),
    Row("mus.ridge.*", "the set not chosen, and the layers the owner's answer to Q2 leaves out"),
    Row("mus.twins.sketch.*", "sketches, made to choose a direction"),
    Row("mus.twins.*", "the owner's order in the session, 2026-12-30: lift every finished track but three; kept in the session, 2026-12-30, once heard beside the old; before, kept as a fight: rounds 1 and 2", "score", 50),
    Row("mus.keeper.walk", "the owner's order in the session, 2026-12-30: lift every finished track but three; kept in the session, 2026-12-30, once heard beside the old; before, round 12", "score", 50),
    Row("mus.keeper.stand", "the same", "score", 50),
    Row("mus.keeper.turned", "the same", "score", 50),
    Row("mus.keeper.*", "sketches, and the layers and bridges of the changes that were not chosen"),
    Row("mus.hour.bed", "the owner's order in the session, 2026-12-30: lift every finished track but three; kept in the session, 2026-12-30, once heard beside the old; before, the sketch memory, round 16, without a background sound", "score", 50),
    Row("mus.hour.sketch.*", "sketches, made to choose a direction"),
    Row("mus.menu.theme.bed", "the owner's order in the session, 2026-12-30: lift every finished track but three; kept in the session, 2026-12-30, once heard beside the old; before, the sketch octave, round 29", "score", 50),
    Row("mus.menu.theme.out.bed", "the same: its way out into a level", "score", 50),
    Row("mus.menu.*", "sketches, made to choose a direction"),
    Row("mus.siege.sketch.1.bed", "the owner's order in the session, 2026-12-30: lift every finished track but three; kept in the session, 2026-12-30, once heard beside the old; before, the sketch hearth, round 36", "score", 50, ".sketch.1"),
    Row("mus.siege.*", "sketches, made to choose a direction"),
    Row("mus.swarm.sketch.5.bed", "the owner's order in the session, 2026-12-30: lift every finished track but three; kept in the session, 2026-12-30, once heard beside the old; before, the direction flight, round 37", "score", 50, ".sketch.5"),
    Row("mus.swarm.*", "sketches, made to choose a direction"),
    Row("mus.grandmaster.sketch.*", "sketches, made to choose a direction"),
    Row("mus.grandmaster.*", "the owner's order in the session, 2026-12-30: lift every finished track but three; kept in the session, 2026-12-30, once heard beside the old; before, round 42, as a whole fight", "score", 50),
    Row("mus.rift.calls.bed", "the owner's order in the session, 2026-12-30: lift every finished track but three; kept in the session, 2026-12-30, once heard beside the old; before, the longer Calls, round 22", "score", 50, ".calls"),
    Row("mus.rift.*", "sketches, made to choose a direction"),
    Row("mus.monolith.intro", "the owner in a popup, 2026-12-30: the lifted version night", "score", 44),
    Row("mus.monolith.whole", "the same", "score", 44),
    Row("mus.monolith.breaks", "the same", "score", 44),
    Row("mus.monolith.broken", "the same", "score", 44),
    Row("mus.monolith.opens", "the same", "score", 44),
    Row("mus.monolith.open", "the same", "score", 44),
    Row("mus.monolith.end", "the same", "score", 44),
    Row("mus.monolith.*", "sketches, made to choose a direction"),
    Row("mus.haunting.bare.veil", "the owner's order in the session, 2026-12-30: lift every finished track but three; kept in the session, 2026-12-30, once heard beside the old; before, the bare version, round 33", "score", 50, ".bare"),
    Row("mus.haunting.bare.many", "the same", "score", 50, ".bare"),
    Row("mus.haunting.veil", "the version with the stroke and the acid line, not chosen"),
    Row("mus.haunting.many", "the same"),
    Row("mus.haunting.*", "the same; both versions shared these", "score", 50),
    Row("mus.caldera.sketch.*", "sketches, made to choose a direction"),
    Row("mus.caldera.*", "kept on the page of round 43: the sketch hall; the bars its loops add, unheard, by the owner's word in the session, 2026-12-30, once a review passed them", "score", 45),
    Row("mus.warden.sketch.*", "sketches, made to choose a direction"),
    Row("mus.warden.*", "kept on the page of round 53: the sketch 3 of round 48, cut into loops", "score", 53),
    Row("boss.haunting.held", "the same popup: kept", "code", 33),
    Row("boss.haunting.heals", "the same popup: kept", "code", 33),
    Row("amb.glassair", "the same answer: the level has no background sound"),
    Row("amb.sand", "the same"),
    Row("amb.thunder.near", "the owner in a popup, 2026-12-27: kept, no difference heard between the two", "model", 30),
    Row("amb.sand.worm", "the same: chosen of two", "model", 30),
    Row("amb.rift.opens", "the same: chosen of two", "code", 30),
    Row("amb.hour.back", "the same: kept", "code", 30),
    Row("amb.rift.ghost", "a later popup, 2026-12-27: the level has no background sound, its music is enough; the takes are kept"),
    Row("amb.rift.swell", "the same; of round 31 the pure version was the better one"),
    Row("tw.mortar.blast", "kept in its heavier take", "code, heavier", 1, ".heavier"),
    Row("sp.honey", "kept in its greater take, chosen blind of three", "model, greater", 35, ".greater"),
    Row("loop.blind", "kept in its hollow take", "code, hollow", 5, ".hollow"),
    Row("loop.jam", "kept in its growling take", "code, growl", 6, ".growl"),
    Row("sp.iceshockwave", "kept, then replaced by a loop for as long as the ring grows: loop.iceshockwave"),
    Row("tw.burst.backlash", "kept, then replaced by a loop for as long as it strikes: loop.backlash"),
    Row("loop.backlash", "kept in the take without the rub", "code, one", 7, ".one"),
    Row("boss.come", "the owner, 2026-12-25: every boss gets an entrance of its own"),
    Row("tw.aerie.launch", "the owner, 2026-12-25: the old hit of the obelisk's shadow, all its variants",
        "code", 4, takes="tw.obelisk.shadow"),
    Row("tw.obelisk.shadow", "the owner on the review, 2026-12-25: the shadow is silent"),
    Row("loop.sundial", "the shadow's too: the same answer"),
    Row("tw.obelisk.yesterday", "kept in its take with the wheel", "code, wheel", 4, ".wheel"),
    Row("mus.ref.*", "a finished piece by a person, to compare with"),
    Row("boss.haunting.wail", "won blind in round 8", "code", 8),
    Row("boss.pilgrim.toll", "won blind in round 8", "code, wood", 8, ".wood"),
    Row("boss.regrowth.fall", "won blind in round 8", "model", 8),
    Row("loop.zone.fire", "the owner in the session, 2026-12-26: Napalm keeps its burning ground; its drop meant Scorched Earth alone", "model", 5),
    Row("sp.longshot.shot", "kept in the session after the round: the export's notes, session-2026-12-23; blind, no difference", "code", 4),
)

CODE, MODEL, SAMPLED = "code", "model", "sampled"
MODEL_TERM = ("Output of a model under the Stability AI Community License, which leaves outputs to their maker (4.c.iii) and forbids "
              "using them to create or improve a foundational generative AI model (4.b)")
# What a record may say of its licence, and the notice that covers it.
# jTD's own work is recorded under the licence its code had when the take was made.
LICENCES = {MODEL_TERM: MODEL}
for own in ("PolyForm-Noncommercial-1.0.0", "Apache-2.0"):
    LICENCES |= {
        own: CODE,
        f"{MODEL_TERM}; its coded layer {own}": MODEL,
        f"{own}; its sampled instruments MIT (MuseScore_General)": SAMPLED,
        f"{own}; its sampled instruments MIT (MuseScore_General), its drum recordings CC0 1.0 (Big Rusty Drums, Karoryfer Samples)": SAMPLED,
    }

NOTICE_TEXT = """\
The sound of jTD: whose it is, and on what terms
================================================

Written by docs/features/sound/tools/ship.py. Do not edit it by hand.

Required Notice: Copyright Jiří Bican (https://github.com/bicanjirka/jtd)

Every audio file in this folder is under the PolyForm Noncommercial License 1.0.0, as the code is, except for what the two parts
below name. Its text: https://polyformproject.org/licenses/noncommercial/1.0.0


1. Made by a local model, wholly or in part
-------------------------------------------

{model}

Made with Stable Audio 3 Small SFX (stabilityai/stable-audio-3-small-sfx). Their term:

{term}.

What code added to them is under the PolyForm Noncommercial License 1.0.0. No part of the model is distributed here.


2. Music played by sampled instruments
--------------------------------------

{sampled}

The scores are under the PolyForm Noncommercial License 1.0.0. The drums of mus.warden are strokes of the recorded kit Big Rusty Drums
by Karoryfer Samples (https://github.com/sfzinstruments/karoryfer.big-rusty-drums), dedicated to the public domain under CC0 1.0. The instruments are those of the soundfont MuseScore_General 0.2,
under the MIT license. Its acknowledgements and notices:

FluidR3 (original version) by Frank Wen Copyright (c) 2000-02
Mono conversion (FluidR3Mono) by Michael Cowgill Copyright (c) 2014-17
Adaptation for MuseScore_General.sf2 by S. Christian Collins Copyright (c) 2018-19
Temple Blocks instrument provided by Ethan Winer Copyright (c) 2002
Drumline Cymbals provided by Michael Schorsch Copyright (c) 2016

Mono version:  Copyright (c) 2014-16 Michael Cowgill
Copyright (c) 2000-2002, 2008 Frank Wen <getfrank@gmail.com>

Permission is hereby granted, free of charge, to any person
obtaining a copy of this software and associated documentation
files (the "Software"), to deal in the Software without
restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the
Software is furnished to do so, subject to the following
conditions:

The above copyright notice and this permission notice shall be
included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,
EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES
OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT
HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY,
WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING
FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.


The library that reads the Ogg files
------------------------------------

This software is based on or using the J-Ogg library available from http://www.j-ogg.de and copyrighted by Tor-Einar Jarnbjo.


The sources of the Ogg files
----------------------------

The SHA-256 of the WAV each was encoded from. An encode gives other bytes each time, so ship.py leaves a file alone while
its source is the one named here.

{sources}
"""


@dataclass(frozen=True)
class Shipment:
    """One file of the game and the take it is made from."""
    sound: str
    name: str
    source: Path
    once: bool
    notice: str

    @property
    def path(self):
        return SHIPPED / self.name

    @property
    def digest(self):
        return hashlib.sha256(self.source.read_bytes()).hexdigest()


def picks(takes, ratings, refused):
    """For each id the record of the picked round and way, and what its files' names drop."""
    for id in sorted({take["id"] for take in takes}):
        row = next((row for row in EXCEPTIONS if fnmatchcase(id, row.ids)), None)
        rated = [rating for rating in ratings if rating["id"] == id]
        kept = [rating for rating in rated if rating.get("verdict") == "keep"]
        if row and not row.way:
            print(f"left out: {id} ({row.source})")
            continue
        if not row and not kept:
            if rated:
                print(f"left out: {id} (heard, not kept)")
            else:
                refused.append(f"{id}: no pick: neither a rating nor a row in EXCEPTIONS")
            continue
        last = None if row else max(kept, key=lambda rating: rating["round"])
        way, number = (row.way, row.round) if row else (last["way"], last["round"])
        made_as = row.takes if row and row.takes else id
        found = [take for take in takes if (take["id"], take["way"], take["round"]) == (made_as, way, number)]
        if len(found) == 1:
            yield id, found[0], row.drops if row else ""
        else:
            refused.append(f"{id}: {len(found)} records of {made_as}, {way}, round {number}")


def shipments(id, take, drops, refused):
    """The files of one picked take under the names the game finds them by."""
    if take["licence"] not in LICENCES:
        refused.append(f"{take['id']}: no notice for its licence: {take['licence']}")
        return
    sound = id.replace(drops, "")
    lasts = take["kind"] == "loop" or sound.startswith("mus.") or sound in STREAMED
    for file in take["files"]:
        source = records.SET / take["package"] / file
        base, number = re.fullmatch(r"(.+?)(?:\.(\d+))?\.wav", source.name.replace(take["id"], id)).groups()
        about = soundfile.info(source)
        long = take["package"] in BOSSES and about.duration > LONGEST_WAV_SECONDS
        once = not (lasts or long) or (take["kind"] == "loop" and sounds.is_edge(source.name))
        name = f"{base.replace(drops, '')}.{number or 1}.{'wav' if once else 'ogg'}"
        if about.samplerate != RATE or about.subtype != "PCM_16":
            refused.append(f"{name}: its source is {about.samplerate} Hz, {about.subtype}")
        if once and about.channels != 1:
            refused.append(f"{name}: sounds once and has {about.channels} channels")
        yield Shipment(sound, name, source, once, LICENCES[take["licence"]])


def numbering(files):
    """What is wrong with the takes' numbers: the game counts from 1 to the first number that is missing."""
    takes = {}
    for file in files:
        name, number, _ = file.name.rsplit(".", 2)
        takes.setdefault(name, []).append(int(number))
    return [f"{name}: takes {sorted(numbers)}" for name, numbers in takes.items() if sorted(numbers) != list(range(1, len(numbers) + 1))]


def write(file, encoded):
    """Whether the file was written; `encoded` holds the source's checksum of each Ogg that lies there."""
    if file.once:
        if file.path.exists() and file.path.read_bytes() == file.source.read_bytes():
            return False
        file.path.write_bytes(file.source.read_bytes())
    else:
        if file.path.exists() and encoded.get(file.name) == file.digest:
            return False
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", file.source, "-c:a", "libvorbis", "-q:a", QUALITY, file.path], check=True)
    return True


def misread(file):
    """What the written file does not share with its source, read back."""
    samples, rate = sounds.load(str(file.path))
    source = soundfile.info(file.source)
    if (len(samples), samples.shape[1], rate) != (source.frames, source.channels, source.samplerate):
        return [f"{file.name}: {len(samples)} frames, {samples.shape[1]} channels, {rate} Hz; its source {source.frames}, "
                f"{source.channels}, {source.samplerate}"]
    return []


def notices(files):
    def names(notice):
        return "\n".join(sorted({file.sound for file in files if file.notice == notice}))

    sources = "\n".join(f"{file.name}  {file.digest}" for file in files if not file.once)
    return NOTICE_TEXT.format(model=names(MODEL), term=MODEL_TERM, sampled=names(SAMPLED), sources=sources)


def main():
    if len(sys.argv) > 1:
        sys.exit(__doc__)
    takes = [take for path in sorted(records.SET.glob("*/manifest.json")) if path.parent.name != "fixture" for take in records.read(path)]
    ratings = [rating["data"] for path in sorted((records.SOUND / "verdicts").glob("*.json")) for rating in records.read(path)["ratings"]]
    if not takes:
        sys.exit(f"no takes under {records.SET}: only the worktree they were made in has them")
    refused = []
    files = sorted((file for id, take, drops in picks(takes, ratings, refused) for file in shipments(id, take, drops, refused)), key=lambda file: file.name)
    refused += numbering(files)
    refused += [f"{name}: made from {count} sources" for name, count in Counter(file.name for file in files).items() if count > 1]
    SHIPPED.mkdir(parents=True, exist_ok=True)
    if not refused:
        strays = {path.name for path in SHIPPED.iterdir()} - {file.name for file in files} - {NOTICES.name}
        refused = [f"{name}: no pick makes it; if its take was replaced, delete it and run again" for name in sorted(strays)]
    if refused:
        sys.exit("REFUSED, nothing written:\n    " + "\n    ".join(refused))

    before = NOTICES.read_text(encoding="utf-8") if NOTICES.exists() else ""
    encoded = dict(re.findall(r"^(\S+\.ogg)  ([0-9a-f]{64})$", before, re.MULTILINE))
    written = [file.name for file in files if write(file, encoded)]
    if wrong := [text for file in files for text in misread(file)]:
        sys.exit("WRONG, read back:\n    " + "\n    ".join(wrong))
    if (text := notices(files)) != before:
        NOTICES.write_text(text, encoding="utf-8")
        written.append(NOTICES.name)
    size = sum(file.path.stat().st_size for file in files)
    print(f"{len({file.sound for file in files})} sounds and stems, {len(files)} files, {size:,} bytes; written now: {len(written)}",
          *written, sep="\n    ")


if __name__ == "__main__":
    main()
