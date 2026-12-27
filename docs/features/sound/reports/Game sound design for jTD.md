# Write the sound, let the owner listen

**A research report of December 2026, written by a model (`claude-opus-5-6`) before any sound of the game was made.** What it says of jTD, its
licence (then Apache-2.0) included, is of that day.

The best bet for jTD is to make its sound mainly from sources that Claude can read: effects written as recipes in code, and music written as a score and rendered with free instruments. Real recordings under CC0 should cover what code does badly (thunder, creatures, metal). It is a bet, because no way of making sound has yet passed the owner's ear, and the evidence on quality is weakest for code and scores. The fallbacks are CC0 recordings now, and a music service once payment is allowed. The reason for the bet is that no Claude model can hear: a sound made from readable text is the only kind the agent can inspect and correct itself. The route costs no money and fits a public Apache-2.0 repository; its price is the owner's listening time, roughly 3 to 9 hours for the whole game [review estimate]. ElevenLabs does not fit today: its terms forbid offering its output as isolated files, which is what a public asset folder does, and a paid plan does not lift that clause. The craft matters more than the tool. A tower defense fails by repetition, by one sound that fires too often, and by everything playing at once, so the limits on what sounds are part of the design. A small pilot on The Storm Ridge should test the bet, the epic boss theme above all, before a full set is made.

**How to read the marks.** Each conclusion carries the reliability its gatherer gave it.

| Mark | Meaning |
|---|---|
| [read] | A gatherer opened the source, usually through a tool that condenses pages |
| [search] | Taken from a search summary or a secondary site; the source page was not opened |
| [mixed] | From the notes on code effects or written music, which do not say fact by fact whether the page was opened |
| [inferred] | A gatherer's own reasoning |
| [report] | This writer's own synthesis; no gatherer checked it |
| [reviewed] | Checked at the source by the reviewer of this report |
| [review estimate] | The reviewer's own arithmetic |

Nobody has listened to anything yet. Every statement about how something sounds is someone else's.

**Terms used below.**

| Term | Meaning |
|---|---|
| LUFS, LKFS | Two names for one measure of loudness as people hear it; closer to zero is louder |
| dBTP (true peak) | The highest point the sound wave really reaches; near zero it distorts |
| Loop | A piece that repeats without an audible seam |
| Stem | One layer of a piece (drums, bass) as its own file, in step with the others |
| Ducking | Lowering some sounds for a moment so that a more important one is heard |
| Stinger | A short musical cue for one event |
| Soundfont | A file of recorded instruments that turns notes into sound |
| CC0, CC-BY | Free licences: CC0 asks for nothing, CC-BY asks for credit |

## Seven questions, seven short answers

**1. How does game sound design work, and how does it fit this game?** You name a few words for the style, list every event, decide which events deserve a sound, then mix by priority and limit repetition. Deciding what stays silent is half the work. For jTD: the player's own actions and rare events are always heard, while shots and hits are short, quiet, varied and capped. The sources agree on the rules [read]; jTD's own numbers are starting points to tune by ear [inferred].

**2. Can Claude understand sound as it understands pictures?** No. Current Claude models take text and images, not audio ([Anthropic](https://platform.claude.com/docs/en/models/overview)) [read]. It can read a score exactly, measure faults exactly, and read pictures of sound roughly. None of these tells whether a sound is pleasant, fitting or epic. The owner decides that.

**3. What exists for the task?** Enough, all of it free: CC0 banks (Kenney, Freesound), MIT and CC0 instruments, ffmpeg and Python for measuring, and several young Claude Code skills whose method is worth copying. Anthropic has no audio skill of its own ([skills repository](https://github.com/anthropics/skills/tree/main/skills)) [read]. The shelf is listed below.

**4. Can sound be made from code, as the art is made from vectors?** Yes for interface sounds, magic, electricity, whooshes and stylised hits. Rain and wind are possible only when fitted to a recording, and the one maker who counted kept about one realistic sound in three. Voices, breaking glass, footsteps and clashing metal fail. Music has the same kind of source: a score in code, rendered with sampled instruments. The parallel is close for effects and weaker for music, because the instruments that play the score lie outside the repository.

**5. What does ElevenLabs offer, and what else is there?** It offers effects up to 30 seconds, music up to 10 minutes planned section by section, and separation into stems. On the Free plan it is a sketchpad only: non-commercial, and music downloads are not permitted. The alternatives are a local open model (free, licence fits), Google Lyria (about $0.10 a song), Suno (from $10 a month, repository use unclear), and the two text-based ways above.

**6. Which technical details decide?** The JDK plays only WAV, AIFF and AU, and its default buffers are far too slow. The workable design is one output line with a mixer of our own. MP3 is out because it loops badly. Compressed music needs a decoder, and that choice carries a licence question.

**7. What are the best practices for an AI doing this?** Write a brief that says how often each sound is heard. Offer two or three real directions. Let a script catch faults, let a fresh agent check claims one by one, and let the owner judge short rounds in game conditions. No agent may say how something sounds, and none may tune a sound against another model's score.

## The craft: most of the design is deciding what stays silent

### An event earns its sound by informing

Microsoft's guideline puts the rule plainly: sounds that neither notify, give feedback, brand nor entertain "should likely be eliminated", and "the more often a sound is played, the less obtrusive it should be" ([Microsoft](https://learn.microsoft.com/en-us/windows/win32/uxguide/vis-sound)) [read; written for desktop programs, not games]. The gatherer turned this into a test for each event: does the player decide something on it, did the player cause it, or is it rare and big? If none applies, it gets no sound of its own [inferred].

Tower defense games confirm it from the other side. In GemCraft, one player reported that a single fast lantern's "firing sound dominates everything else" ([Steam thread](https://steamcommunity.com/app/1106530/discussions/0/2246677986023014425/)) [read]. A preview of Thronefall found many effects "incredibly grating towards the latter half of levels", as they overlapped ([GameGrin](https://www.gamegrin.com/previews/thronefall-preview)) [read]. Kingdom Rush was called "annoyingly repetitive" ([ZTGD](https://ztgd.com/reviews/kingdom-rush/comment-page-1/)) [read]. Legion TD 2 had to raise spells above attacks because "previously it would be impossible to hear these sounds" ([patch notes](https://beta.legiontd2.com/updates/v312-great-boar-red-eyes-king-spells/)) [read].

These tiers follow for jTD. They are the gatherers' proposal, not a published standard [inferred].

| Tier | Events | Variants | Behaviour |
|---|---|---|---|
| Always heard | life lost, boss arrival, phase, signature move, victory, defeat | 1 | loudest, may push the rest down |
| The player's own acts | build, upgrade, sell, refusal, spell, buttons | 2–3 | immediate, never dropped, own volume group |
| Announcements | wave start, low lives | 1 | once per occurrence, long pause before a repeat |
| Crowd | shots, hits, deaths, explosions | 3–6 | short, quiet, capped, merged |
| Silent | damage ticks, status and heal ticks, steps, each coin, hover | none | the eye or a shared loop covers them |

About 40 kinds of enemies do not need 40 sounds. Identity belongs to families, and rank can be a parameter: lower, longer, with one more layer [inferred]. No source describes how any tower defense signals rank by ear.

### Limits keep dozens of events a second readable

The best evidence is source code. Mindustry, an open Java game with tower defense at its core, allows six instances of a sound by default. It starts no second voice within 16 milliseconds and instead raises the last one by at most 25% ([Arc, Sound.java](https://github.com/Anuken/Arc/blob/master/arc-core/src/arc/audio/Sound.java)) [read]. Related weapons share one cap, large weapons outrank small ones, and healing and footsteps rank last ([SoundPriority.java](https://github.com/Anuken/Mindustry/blob/master/core/src/mindustry/audio/SoundPriority.java)) [read]. All continuous sources of one kind become a single loop ([SoundControl.java](https://github.com/Anuken/Mindustry/blob/master/core/src/mindustry/audio/SoundControl.java)) [read].

jTD fires dozens of shots a second, so 16 milliseconds is too short to thin a volley; 50–100 milliseconds is the gatherer's starting guess [inferred]. These intervals must run on real time, so that double speed brings more merging and not more noise. Neither effects nor music should be sped up with the game [inferred].

Loudness has published figures only for consoles (**−24 ±2 LKFS**) and portables (**−18 ±2**) ([ITU-R BS.2434](https://www.itu.int/dms_pub/itu-r/opb/rep/R-REP-BS.2434-2018-PDF-E.pdf)) [read]. No target for PC games was found. Between −18 and −23 for the whole game, with peaks under −1 dBTP, is a defensible house rule [inferred]. It is measured over a long stretch of play, not per file.

Sound may never be the only carrier of a fact, and music and effects need separate volumes. Both are basic accessibility rules ([Game Accessibility Guidelines](https://gameaccessibilityguidelines.com/full-list/)) [read]. Players who listen to their own music are a further reason for the second.

### Three layers and one switch give the music most of its worth

The cheapest system with a strong effect is one loop per level, split into two or three layers that run in step. Build time plays the bed, the wave adds rhythm, and danger adds the last layer. Only the boss brings different music, switched on a bar line [inferred]. The technique itself is well documented ([Phillips](https://www.gamedeveloper.com/game-platforms/pure-vertical-layering-for-game-music-composers-from-spyder-to-sackboy-gdc-2021-)) [read]. Plants vs. Zombies works much like this, with drums entering as the zombies come ([class analysis](https://classapps.chass.ncsu.edu/com304/?p=2616)) [read; a student's blog].

Length is the main risk of fatigue. One guide accepts two passes of a loop during a level, calls three to five risky and more than five the worst case ([Game Developer](https://www.gamedeveloper.com/audio/rethinking-the-audio-loop-in-games)) [read]. A 15-minute level over a 2.5-minute loop plays it six times. The cheap cures are build phases without music, and two alternating sections. The gatherer's budget is 4–6 minutes of unique music per level with its boss, or **25–40 minutes for the game** [inferred].

For bosses, Final Fantasy XV uses a main loop, a short pre-ending and an ending ([Square Enix slides](https://www.slideshare.net/slideshow/gdc2017-epic-and-interactive-music-in-final-fantasy-xv/73117337)) [read]. Dark Souls III joins its two phases with a much thinner 15-second transition, started at a phrase boundary ([thesis data](https://etheses.whiterose.ac.uk/id/eprint/27365/1/assets/files/Chapter%204%20-%20Dark%20Souls%203%20data%20table.pdf)) [read; one analyst]. Five phases therefore do not need five tracks. Two loops, one or two added layers, a transition and two endings cover them [inferred].

### The Storm Ridge asks for four things the notes did not foresee

This level tests the whole approach. The following is this writer's application of the craft to the facts given, and all of it is [report] unless marked.

**Thunder must mean one thing.** In most storms thunder is decoration, but here it is also a boss. Random thunder during the fight would read as a false warning. The weather's thunder should fall silent, or stay far away and soft, while the twins live.

**The level's signature is what a laptop cannot play.** One maker who fitted thunder to recordings places nearly all of it below 120 Hz ([la-sfx ambience notes](https://github.com/latentastronaut/la-sfx-skill/blob/main/skills/sfx/references/ambience.md)), and the same author warns that hits vanish on small speakers unless they carry energy above 250 Hz ([mistakes list](https://github.com/latentastronaut/la-sfx-skill/blob/main/skills/sfx/references/mistakes.md)) [read]. Thunder, and the slow twin's low drums, need a second layer above 250 Hz. The owner should judge them on both laptop speakers and headphones.

**The twins want one motif in two speeds.** The gatherers suggest a shared figure, slow for Thunder and quick for Lightning, as two layers over one rhythm. When one falls, its layer drops out [inferred]. The player then hears who is alive.

**The ten seconds must follow events, not a clock.** As the Lightning falls, the game stands still once, the board goes black and the rain stops. If the Thunder still stands ten seconds later, it calls the Lightning back. The count has no fixed length: "a Freeze or Silence on the Thunder holds its count" (`docs/CONTENT.md`), the Thunder may fall at any moment, and the player can skip the standstill [reviewed]. No cue can therefore be scored to ten seconds. The sound should be built from events:

- a held loop, thin and quiet, that starts when the rain stops and lasts as long as it must;
- one pulse for each counted second, so that a held count is heard as a held pulse;
- two endings, each fired by its event: victory when the Thunder falls, rebirth when the count is full, with the rain back.

Both endings leave from the same loop, so the music reveals nothing early. The black board and the missing rain already supply the strongest contrast, silence.

Rain also competes with everything. It is brightest at 2–4 kHz (same ambience notes) [read], just above the 600 Hz–2 kHz that Microsoft suggests for interface sounds [read]. The bed must sit low, and drop further when music and shots are dense.

### Flat art does not dictate the sound

Calm or flat games range from almost no music (The Witness) ([PCGamesN](https://www.pcgamesn.com/the-witness/the-witness-has-no-musical-score-a-soundtrack-would-work-against-the-game)) [search] through minimalist pulse (Mini Metro) ([interview](https://designingsound.org/2016/02/18/the-programmed-music-of-mini-metro-interview-with-rich-vreeland-disasterpeace)) [read] to piano and strings that use "all the stops" for bosses (Hollow Knight) ([interview](https://gamedeveloper.com/audio/crafting-an-evocative-score-for-i-hollow-knight-i-)) [read]. Nobody was found who put a full epic score on strictly flat vector art and explained the choice.

The gatherer describes three directions: the place speaks and music is an event; a small patterned ensemble; a storybook orchestra. The notes recommend a mix, with a small ensemble for the level and the big score kept for the boss [inferred]. It meets both stated wishes, and the epic comes from contrast. The boss must then share the level's key, motif and one instrument, or it will sound like another game. The owner should choose by ear between two mock-ups.

### Each level needs its own place in sound

These are the notes' palette ideas, creative suggestions without a source [inferred], matched to the level names by this writer [report].

| Level | Ambience | Instruments and colour |
|---|---|---|
| The Amber Hive | humming drone | plucked strings, buzzing tremolo, a warm Lydian scale |
| The Labyrinth | stone drips, a distant bellow | frame drum, low horn, Phrygian scale |
| The Last Hour | wind, trickling sand | hammered dulcimer or glass tones, a ticking pulse |
| The Storm Ridge | rain bed, single thunders | low strings, Dorian scale |
| The Rift | reversed tails | detuned pads, the shared motif broken apart |
| Iron Crossing | steam | anvil and steam percussion on the beat, brass |

One short motif, restated in each level's instrument and scale, would tie the six together [inferred].

### What the craft asks of any tool

The toolkit is judged against seven needs [report]:

1. Many close variants of one short sound.
2. One family resemblance across the whole set.
3. Layers that stay in step to the sample.
4. Loops without a seam.
5. A source that can be changed in one named point after feedback.
6. A licence that lets the raw file lie in a public repository.
7. A result the owner accepts by ear.

## The toolkit: readable sources win five of seven needs, and quality is the bet

A recipe or a score meets needs 1, 3, 4, 5 and 6 by its nature: a seed gives variants, a shared bar count gives layers, and a note can be changed alone. Need 2 is a matter of discipline in every way of working. Generators fail need 5 most clearly. A new prompt gives a new sound, and the agent can neither hear nor read what changed [report].

Need 7 is unproven for every way, and this report's own evidence is weakest for the two ways it recommends. Of 12 music beds made from code, 9 failed by ear. Of 95 tunes Claude wrote, 10 were loved. Realistic sounds from code were kept about one time in three, fitted to a recording or not [read; sources below]. The recommendation rests on control, licence and price, not on proven quality.

The price is time. One maker's project went through 715 takes to keep 392 [read]. The sound map counts **156 distinct sounds** for the whole game, before variants (`docs/features/sound/sound-map.md`). A sitting of 15 to 20 minutes holds 30 to 60 effects or 4 to 6 pieces of music, and each sound needs two to three rounds. For the effects that makes 1.3 to 5 hours of the owner's listening. About fifteen pieces of music (a theme for each level, one for its boss and a few shared ones) add 1 to 4 hours. Roughly **3 to 9 hours for the whole game**, spread over many short sittings [review estimate].

### Ways of making sound against the kinds the game needs

The first words of a cell rate how well the way fits, not whether the owner will like the result. Cost and licence risk close each cell; "$0 + rounds" means no money, paid for in rounds of the owner's listening. "Blocked" means the way works, but the ElevenLabs terms keep its raw files out of a public repository; other services need payment.

| Kind of sound | Written as code | Written as music and rendered | Free banks, edited | AI service | Local open model |
|---|---|---|---|---|---|
| **Interface and economy** | **Strong.** Clean interface sounds and power-ups were kept by ear in one maker's count ([la-sfx](https://github.com/latentastronaut/la-sfx-skill/blob/main/skills/sfx/references/mistakes.md)); another maker rejected bell and glass tones ([Earshot](https://github.com/Leonxlnx/earshot/blob/main/docs/VALIDATION.md)) [read]. $0 + rounds, no licence risk | **Workable** for short cues in the level's key [inferred]. $0 + rounds, low risk with MIT or CC0 instruments | **Strong.** [Kenney](https://kenney.nl/assets/interface-sounds) has 100 interface sounds, CC0 [search]. $0 + rounds, lowest risk | **Workable.** Artefacts reported at the edges of short sounds [search]. Free plan about 50 a month; blocked | **Weak.** Short stylised cues suit models trained on recordings least [inferred]. $0 + rounds, low risk |
| **Tower shots and hits** | **Strong** for energy, magic and whooshes; **weak** for glass and clashing metal (same la-sfx list) [read]. $0 + rounds, no risk | **Not suited.** Shots locked to a beat fight the game's feedback [inferred] | **Strong** for wood, stone and metal; take several hits from one session [inferred]. $0 + rounds; low risk, credit for CC-BY | **Workable** [search]. Blocked | **Workable** as a material layer, untested [inferred]. $0 + rounds, low risk |
| **Enemy sounds** | **Workable** if stylised; **weak** for throats. No synthesis method tested gave convincing babble ([study](https://dl.acm.org/doi/pdf/10.1145/3165287)) [search]. $0 + rounds, no risk | **Not suited** | **Strong.** Freesound is the one clean source likely to hold all of them [inferred]. $0 + rounds; check who uploaded it | **Good on paper.** The newest model handles vocal sounds better ([docs](https://elevenlabs.io/docs/overview/capabilities/sound-effects)) [read]. Blocked | **Unknown.** No test on creatures found. $0 + rounds, low risk |
| **Big moments** | **Workable** for risers, zaps and booms; a falling sine is heard as a drum, not a boom (la-sfx) [read]. $0 + rounds, no risk | **Strong fit** for cues in key ([music-skill rules](https://github.com/owoevan-dev/music-skill/blob/main/skills/music-production/references/game-music.md)) [read]; quality untested. $0 + rounds, low risk | **Workable.** [Kenney](https://kenney.nl/assets/music-jingles) has 85 jingles [search]; matching the key is hard. $0 + rounds, low risk | **Workable**; key often honoured [read]. Blocked | **Workable** for textures, untested [inferred]. $0 + rounds, low risk |
| **Ambience beds** | **Possible** for rain and wind, only if fitted to a recording; three rounds tuned by reasoning alone were rejected ([ambience notes](https://github.com/latentastronaut/la-sfx-skill/blob/main/skills/sfx/references/ambience.md)) [read]. Thunder is risky. $0 + rounds, no risk | **Only** for drones and pads [inferred]. $0 + rounds, low risk | **Strong.** Real rain and thunder exist under CC0 ([example](https://cluckfox.itch.io/rain-and-thunder)) [search]. $0 + rounds; check the origin | **Strong technically**: a loop option, 30 seconds [read]. Blocked | **Promising.** Up to 120 seconds, runs on a CPU ([README](https://github.com/Stability-AI/stable-audio-3)) [reviewed]; no loop option. Two licences to accept. $0 + rounds, low risk |
| **Level music in layers** | **Weak alone.** 9 of 12 music beds made from code failed by ear (Earshot) [read]. Good for pulses and basses. $0 + rounds, no risk | **Best fit.** Exact layers, editable by the note. Expect rejection: 10 of 95 tunes were loved in one count ([Bakaus](https://www.paulbakaus.com/i-gave-my-website-a-boss-fight/)) [read]. $0 + rounds, low risk | **Weak for layers.** Finished mixes, seldom with stems [search]. $0 + rounds; CC0 or credit | **High quality**; layers by separating one mix [read]. ElevenLabs blocked; [Lyria 4](https://aistudio.google.com/docs/pricing) $0.10 a song; Suno from $10 a month, repository use unclear | **Weak.** The small model stands near the bottom of a blind vote ([leaderboard](https://artificialanalysis.ai/music/leaderboard/instrumental)) [read]; layers made apart will not align [inferred]. $0 + rounds, low risk |
| **Boss music with phases** | **As a part**: synthesised bass, booms, risers [inferred]. $0 + rounds, no risk | **Best fit, epic unproven.** Phases are layers of one score; no judged example found [mixed]. $0 + rounds, low risk | **Fallback.** CC0 epic boss loops exist ([OpenGameArt](https://opengameart.org/content/cc0-cinematic-music)) [search]; phases only by crossfade. $0 + rounds, low risk | **Highest ceiling**: one planned section per phase ([docs](https://elevenlabs.io/docs/eleven-api/guides/cookbooks/music/composition-plans)) [read]. Blocked; the others as above | **Weak** for the same reasons. $0 + rounds, low risk |

### Effects from code reach far, and their failures are known

The most useful count comes from one maker's project, where **715 synthesised sounds were judged by ear and 392 kept** over three rounds. Sounds with no real-world original were kept about three times in four, imitations of real things about one time in three ([la-sfx](https://github.com/latentastronaut/la-sfx-skill/blob/main/skills/sfx/references/mistakes.md)) [read; listeners and blindness not stated]. That favours jTD, whose towers are not real things.

"Not retro" comes from design: a short transient, a body, a tail, filtered noise and one shared space ([sfx-skill](https://github.com/owoevan-dev/sfx-skill/blob/main/skills/sound-effects/references/sound-design.md)) [read]. A benchmark of December 2026 gives only weak ground for judging Claude's own ability. The gatherer read a score of 45 for Claude Opus 5.5 and 66 for the leader ([AudioGram](https://arxiv.org/html/2612.22854v1)) [read in part]. The abstract names the leader but not the scores, and the test judged sound rebuilt from pictures, with no human listeners [reviewed]. The process has to carry the quality, not the first attempt.

For effects the parallel with vector art is close. A recipe is a few lines of text plus a seed, and the sound can be rendered at build time or when a level loads. Two hundred sounds with four variants each take about 56 MB in memory [inferred]. A small kernel of our own needs no dependency. Among the Java synthesis libraries checked, only JSyn is both Apache-2.0 and confirmed to render without a sound device ([source](https://raw.githubusercontent.com/philburk/jsyn/master/src/main/java/com/jsyn/engine/SynthesisEngine.java)) [mixed].

### Music from a score is feasible; its epic ceiling is the open bet

The pipeline is a Python score, then MIDI, a free renderer, one audio file per layer, and mastering with ffmpeg [inferred].

The parallel with vector art is weaker here. The score is text, but it needs a renderer and an instrument set of **38 MB to 3 GB** that lies outside the repository [mixed]. What belongs in the repository is the recipes, the scores and the ledger of sources. Finished game audio is committed too, but seldom, because every re-export of a binary stays in the history [inferred].

Usable instruments exist: MuseScore General is MIT ([licence](https://ftp.osuosl.org/pub/musescore/soundfont/MuseScore_General/MuseScore_General_License.md)), and the orchestral VSCO 2 CE is CC0 ([repository](https://github.com/sgossner/VSCO-2-CE)) [mixed]. Sonatina needs care. Its licence forbids whole copies for commercial use, so its samples cannot be redistributed from this repository, but it allows transformations, and music rendered with them is one ([deed](https://creativecommons.org/licenses/sampling+/1.0/)) [mixed]. It also holds the only free choir the notes confirmed ([repository](https://github.com/peastman/sso)).

Models write valid notes but drift from their own plans. Across 15 models, stated musical ideas matched the request 80–94% of the time and reached the notes only 17–50% of the time ([Music Atelier](https://ijcai.org/proceedings/2026/614)) [read]. A loop of measuring and revising raised one structural pass rate from 62% to 94% ([Libretto](https://arxiv.org/html/2606.22708)) [read]. That measures structure, not beauty.

People who did it report the same split. Claude wrote the notes of an album, and a human ear caught the "drunk musician" timing and a flat render that no test saw ([Crosley](https://blakecrosley.com/blog/music-engine-open-source)) [read].

The boss needs a hybrid: synthesised bass and pulse, layered low drums, short strings and brass, and choir only as distant texture. Slow solo strings and solo brass expose free samples at once [inferred]. The owner can hear the present ceiling before anything is built: the music-skill repository holds nine pieces written by Claude Opus 5.5 in one take ([examples](https://github.com/owoevan-dev/music-skill/blob/main/examples/prompt.md)) [read].

### Free banks: the licence removes the best-known ones

A public repository hands every file to everyone. That rules out Sonniss, whose licence forbids supplying the effects "as sound effects to any other person" ([licence](https://sonniss.com/gdc-bundle-license/)), and Pixabay's unaltered files ([terms](https://pixabay.com/service/terms/)) [read]. ZapSplat, Mixkit, 99Sounds and the BBC archive fall out for similar reasons. What stays is CC0, and CC-BY with credit: Kenney, and the CC0 and CC-BY parts of Freesound, OpenGameArt and itch.io.

Freesound has a second layer of rules. Its API is free only for non-commercial use ([terms](https://freesound.org/docs/api/terms_of_use.html)), and original files need a login that the owner must approve once ([documentation](https://freesound.org/docs/api/resources_apiv2.html)) [read]. A CC0 label also does not prove that the uploader owned the sound [search].

Mixing sources breaks the family. One scripted chain for everything (trim, equalise, one short shared space, a level per category, short fades) is the remedy. Dry sources are preferable, since a baked-in room cannot be removed [inferred].

### ElevenLabs is a sketchpad on this account, and money would not change that

The product is strong. Effects run up to 30 seconds, with a loop option ([documentation](https://elevenlabs.io/docs/overview/capabilities/sound-effects)). Music runs from 3 seconds to 10 minutes ([documentation](https://elevenlabs.io/docs/overview/capabilities/music)), with up to 30 planned sections, which suits boss phases ([composition plans](https://elevenlabs.io/docs/eleven-api/guides/cookbooks/music/composition-plans)) [read].

The terms decide. For effects, in force since 18 December 2026: no making output "available as isolated audio files or samples, or as part of any sound, sample, effects, or music library" ([terms](https://elevenlabs.io/sound-effects-terms)). For music: no contributing to a "Music Library" that others can download ([terms](https://elevenlabs.io/eleven-music-model-specific-terms)). Both clauses were read word for word [read]. That a public asset folder falls under them is the gatherers' reading, not legal advice [inferred].

The Free plan adds its own limits: 10,000 credits a month ([pricing](https://elevenlabs.io/pricing)), non-commercial use ([terms of use](https://elevenlabs.io/terms-of-use)) and no music downloads (music terms, Exhibit A) [read]. Shipping the audio inside a built game is allowed on a suitable plan. So three uses remain: the owner sketches a mood there and tells us what they liked; the audio lives outside the repository on a paid plan; or ElevenLabs gives written permission.

| Other generator | Price | Public repository | Note |
|---|---|---|---|
| Google Lyria 4 | $0.10 a song, no free tier ([pricing](https://aistudio.google.com/docs/pricing)) | Probably fine; one policy unread | Music only, can be scripted, watermarked [read] |
| Suno | $10 a month for 20 downloads; no downloads on Free ([pricing](https://suno.com/pricing)) | Unclear | Top of the blind vote; no open API [read] |
| Stable Audio 3 Small | $0, local ([repository](https://github.com/Stability-AI/stable-audio-3)) | Fine: "you own any outputs" ([licence](https://stability.ai/community-license-agreement)) | Separate models for effects and for music; free under $1M yearly revenue [read]; the text encoder adds the Gemma terms [reviewed] |
| ACE-Step 1.5 | $0, local, MIT ([repository](https://github.com/ACE-Music/ACE-Step-1.5)) | Fine | Music; speed on a CPU unknown [read] |
| MusicGen, AudioGen | $0, local ([repository](https://github.com/facebookresearch/audiocraft)) | Avoid | Weights are non-commercial [read] |

If money is ever allowed, a full set would cost roughly $0 to $120 by any single route [inferred, with guessed retry rates]. Price does not decide this.

The owner allowed one small local model. It should be **Stable Audio 3 Small SFX**, because it serves the kinds where code is weakest: ambience and real materials. The music version would compete with the score, the stronger way [report]. Its download needs a Hugging Face account and two acceptances, which only the owner can give: the Stability licence, and the Gemma terms of its text encoder [reviewed]. Its CPU use and 120 seconds are claims of the project's README, not of the model card [reviewed].

Purely prompted audio has no human author in US law ([Copyright Office analysis](https://ipwatchdog.com/2025/01/29/part-two-copyright-office-ai-report-says-creative-prompting-doesnt-constitute-authorship/)) [read]. Such files cannot meaningfully be placed under Apache-2.0, and a notice should say so [inferred]. Disclosure is wise too. In November 2026 a Binding of Isaac expansion was review-bombed when players found undisclosed Suno music, which was removed two days after release ([Dexerto](https://www.dexerto.com/gaming/binding-of-isaac-fans-review-bomb-dlc-after-discovering-gta-6-mode-songs-are-ai-3430318/)) [read].

### The shelf: what to take, borrow and leave

| Need | Take | Leave, and why |
|---|---|---|
| Method for an agent | [sfx-skill](https://github.com/owoevan-dev/sfx-skill), [la-sfx-skill](https://github.com/latentastronaut/la-sfx-skill), [music-skill](https://github.com/owoevan-dev/music-skill): copy the method, not the code. All MIT, except three GPL scripts in the last [read] | Installing them whole: weeks to months old, one maintainer each |
| Level classes | plinkfx skill: repeated sounds at −24 LUFS, interface −20, rare impacts −16 ([skill](https://github.com/Magistairs/The-Game-Making-Agent-Audio/blob/main/skills/sfx-plinkfx/SKILL.md)) [read] | The tool itself: its licence is not in the notes |
| Agent music chains | [game-composer-skill](https://github.com/hanos1987/game-composer-skill): harmony audit, seam check. [oh-my-bgm](https://github.com/maxlumo/oh-my-bgm): script for clipping and clashing notes. Both MIT; borrow the ideas [mixed] | Installing them: one needs WSL2 on Windows, the other Linux |
| Measuring | ffmpeg (already installed), numpy, [soundfile](https://pypi.org/project/soundfile/), [pyloudnorm](https://pypi.org/project/pyloudnorm/) [read] | [essentia](https://pypi.org/project/essentia/): nothing to install on Windows [read] |
| Reports an agent can read | [sound-reader](https://github.com/presentY1897/sound-reader), MIT: borrow its one row per event, facts apart from inferences [read] | Installing it: our own script covers the checks [inferred] |
| Rendering music | [FluidSynth](https://github.com/FluidSynth/fluidsynth), or [sfizz](https://github.com/sfztools/sfizz-render) [mixed] | Strudel tools: AGPL, and samples with unclear licences [mixed] |
| Loops | [PyMusicLooper](https://github.com/arkrow/PyMusicLooper), MIT [read] | Audacity: must run with its window open [search] |
| Effects reference | [bfxr2](https://github.com/increpare/bfxr2), MIT, 23 kinds of synthesis to study [mixed] | Farnell's patches: no licence found; study only |
| Servers for Claude (MCP) | None needed; scripts reach everything [inferred] | [audio-analyzer-rs](https://github.com/JuzzyDee/audio-analyzer-rs), MIT: scripts and the score give the same facts, and it would run with the user's rights. Studio-program servers need a music program installed |
| Credits | [REUSE](https://reuse.software/spec-3.3/): licence and author per file, checkable by a tool [read] | A credits page written by hand alone |

## The technology: one line, one mixer, no MP3

Java can do everything the craft asks, with ordinary work. The JDK reads WAV, AIFF and AU, but not Vorbis, Opus, FLAC or MP3 ([module list](https://github.com/openjdk/jdk/blob/master/src/java.desktop/share/classes/module-info.java)) [read]. Left alone it buffers **500 milliseconds on a line and 1,000 on a clip** ([source](https://github.com/openjdk/jdk/blob/master/src/java.desktop/share/classes/com/sun/media/sound/DirectAudioDevice.java)) [read], so a shot would be heard long after it is seen. Separate lines also cannot be started in step ([jsresources](https://jsresources.sourceforge.net/faq_audio.html)) [read; old].

The answer is one line with a buffer of about 40–80 milliseconds and a mixer of our own. Layers then stay in step for free, because one clock drives them all, and voice limits, pitch spread, fades and ducking are small pieces of arithmetic. The mixer can be tested without a sound device [inferred]. Its weakness is that a pause of the Java machine also pauses the sound. A native engine through LWJGL avoids that, at about 3 MB for Windows ([OpenAL files](https://repo1.maven.org/maven2/org/lwjgl/lwjgl-openal/3.4.3/)) [read], and brings native code into a pure Java game. None of the open Java games surveyed plays music layers in step, so that part has no model to copy.

| Decision | Recommendation | Why |
|---|---|---|
| Sample rate | 48 kHz if the decoder is Opus; otherwise 44.1 or 48, one rate throughout [report] | Opus runs on a 48 kHz clock ([RFC 7845](https://rfc-editor.org/rfc/rfc7845.html)) [search]. That is the only reason: 44.1 kHz also divides 90, 120 and 140 beats a minute evenly |
| Masters | WAV, outside git [inferred] | Large, and every re-export stays in the history for ever |
| Music and ambience in the game | Ogg Vorbis or Opus | About 60–100 MB for the full set, against 0.5–0.9 GB as WAV [inferred] |
| Effects in the game | Recipes rendered to memory, or WAV | No decoder needed [inferred] |
| Never | MP3 | Its hidden padding breaks loops ([libGDX](https://libgdx.com/wiki/audio/sound-effects)) [read] |

**The decoder is open, and a trial should decide it.** The gatherer's search was incomplete, and nobody has tested whether any candidate loops exactly.

| Candidate | Reads | Licence | Known drawback |
|---|---|---|---|
| J-Ogg, `com.github.stephengold:j-ogg-vorbis` 1.0.6 | Vorbis, FLAC; pure Java | Free use with notice [reviewed] | None noted |
| [JOrbis](https://mvnrepository.com/artifact/org.jcraft/jorbis) | Vorbis; pure Java | LGPL [search] | From 2012 |
| [Concentus](https://github.com/lostromb/concentus/blob/master/LICENSE) | Opus; pure Java | Permissive [read] | About half the speed of libopus, and its Ogg library is separate [reviewed] |

LGPL is no barrier in itself. An unmodified, replaceable LGPL jar is workable for an Apache-2.0 project; packing everything into one jar makes the replacing awkward [inferred]. Let each candidate decode the same looped file and compare the sample counts.

Size alone is no obstacle for git: GitHub warns above 50 MiB per file and blocks above 100 ([GitHub](https://docs.github.com/en/repositories/working-with-files/managing-large-files/about-large-files-on-github)) [read]. Re-exports are, since each one stays in the history [inferred]. How any of this enters the game's code belongs to the later study.

## The working method: Claude reads and measures, the owner hears

### What stands in for ears, ranked by trust

| Substitute | Trust it for | Never for |
|---|---|---|
| The score or recipe itself | notes, harmony, motif, layer lengths, exactly [inferred] | how it sounds |
| Numbers | clicks, clipping, level, length, loop seams | quality. Sounds that matched recordings on every measure still "failed by ear" ([la-sfx](https://github.com/latentastronaut/la-sfx-skill/blob/main/skills/sfx/references/mistakes.md)) [read] |
| Pictures of sound | rough shape, a cut tail, a gap, comparison with a reference [inferred] | verdicts. Wrong answers cited exact times and frequencies about as often as right ones ([SpectroBench](https://arxiv.org/html/2612.15377)) [read] |
| Another model that hears | "is this rain or frying?" | faults or taste. Gemini 2.5 Flash noticed hard clipping in 0 of 8 clips, humans in 8 of 8 ([study](https://arxiv.org/html/2607.07985v1)) [read] |

This is the real difference from the visual work. With pictures the agent closes the loop alone: draw, look, fix. With sound it can close the loop only over the source and the faults, and the last step is always a person. The danger is pretending otherwise. In a recorded case Claude described a "warm tone" in an audio file it had not been able to read ([issue 32096](https://github.com/anthropics/claude-code/issues/32096)) [read].

### Seven practices the evidence supports

1. **Brief by frequency.** State the event, how often it is heard, its material, its layers in time, its level class and what to avoid. Naming the thing works far better than naming a mood ([Earshot](https://github.com/Leonxlnx/earshot)) [read].
2. **Directions, not copies.** Offer two or three versions that differ in one named way ([sfx-skill](https://github.com/owoevan-dev/sfx-skill/blob/main/skills/sound-effects/SKILL.md)) [read].
3. **A script as the gate.** It checks peaks, cut ends, seams, offset, and the order of loudness between categories. A pass means "no fault found", never "good".
4. **A checker that made nothing.** Agents "reliably skew positive when grading their own work" ([Anthropic](https://www.anthropic.com/engineering/harness-design-long-running-apps)) [read]. It should answer one question per claim: in Music Atelier, loose judging passed false claims at a rate of 0.93, and question by question at 0.22 [read].
5. **Short sittings, in context first.** A broadcast listening standard limits a session to 15–20 minutes and demands matched loudness ([ITU-R BS.1284](https://www.itu.int/dms_pubrec/itu-r/rec/bs/R-REC-BS.1284-1-200312-S!!PDF-E.pdf)) [read]. That is about 30–60 effects or 4–6 pieces of music [inferred]. A busy wave over rain and music comes first, single sounds second.
6. **Keep, change or drop, plus a few words.** The page shows old beside new, and what was said beside what was changed. A verdict belongs to the exact version heard.
7. **Know when to stop.** After two rejected rounds of one real-world sound, change the way of making it instead of tuning on [inferred]. Never let an agent optimise against a listening model's score: Earshot's own blind test ended at chance, 8 of 15 ([validation](https://github.com/Leonxlnx/earshot/blob/main/docs/VALIDATION.md)) [read].

The listening page needs only the browser's own audio functions, plus a "busy wave" button, rapid repeats and a volume per layer. The notes could not say whether a Claude artifact plays uploaded audio files; the job's own test page is there to answer that.

### Pilot the risks before making the set

The pilot should aim at what could fail, not at what is easy [report].

| Pilot sound | Ways to compare | What it settles |
|---|---|---|
| Rain and wind bed | code fitted to a recording; CC0 recording; local model | who makes ambience |
| Thunder, near and far | CC0 recording; local model; code | whether code may do thunder, and whether a laptop plays it |
| Lightning strike | code | whether effects from code are good enough |
| One fast tower shot, at full fire rate | code | variants, limits and fatigue |
| Twin motif, about ten sketches of 8–16 bars | score | whether any tune is worth orchestrating |
| One boss loop with a phase layer, and the count of the Bond with both endings | score with hybrid sounds | whether "epic" is reachable without money |

Ten sketches are not excessive when one count found one tune in ten loved. If the last row fails after honest rounds, the fallbacks are CC0 boss loops for no money, or Lyria or Suno for the bosses only, once the owner allows a payment.

## What is not yet known

### Facts to verify before a decision rests on them

1. **Licences at the source.** Kenney's CC0 statement and every OpenGameArt and itch.io page were seen only in search summaries. Open and save each one before its file is used.
2. **Freesound's API terms** restrict distributing content outside one's own application, which sits badly with the CC licence on each sound. Read both before automating downloads.
3. **ElevenLabs' free tier contradicts itself.** The music exhibit shows media rights with credit, while the general terms say non-commercial only. This matters only if the owner wants to use it.
4. **Speed of the local model on this laptop**, and the size of its download. The only published time is from a Mac.
5. **The renderer on Windows.** Windows builds of sfizz are unconfirmed, and FluidSynth is not on this machine. Java's own synthesizer can render MIDI to a file, but through an internal class ([source](https://raw.githubusercontent.com/openjdk/jdk/master/src/java.desktop/share/classes/com/sun/media/sound/SoftSynthesizer.java)) [mixed].
6. **Exact loops from the decoder.** Whether J-Ogg, JOrbis or Concentus trims the end of a file correctly was not checked.
7. **Real delay of Java sound.** No trustworthy current measurement exists; measure it here.
8. **librosa on Python 3.12.** One gatherer says it installs, another says version 1.1.0 needs 3.13. The other tools suffice without it.
9. **The ten seconds.** Whether the count runs on game time or on real time at raised speed. The pulse depends on it.
10. **Quality claims about the skills** are their authors' own; nobody ran them. The studies from late 2026 are mostly preprints.

Several questions found no source at all: how a tower defense sounds at double speed, how any game signals enemy rank by ear, a loudness target for PC games, and players' reactions to a boss score written by an agent.

### Questions only the owner can decide

1. **Direction:** a small ensemble with an epic boss, a storybook orchestra throughout, or a place that speaks with music only for events? To be chosen by ear from two mock-ups.
2. **Imitation or stylisation:** should creatures and weapons sound real, or like the flat art, clearly invented? The second favours code and one family.
3. **Local model:** will you open a Hugging Face account and accept both the Stability licence and the Gemma terms?
4. **Freesound:** will you create an API key and approve the login for original files?
5. **Credit:** are CC-BY sounds welcome, with a credits page in the game, or only CC0?
6. **Decoder licence:** may the trial include an unmodified LGPL library, or only libraries with permissive or notice-only licences?
7. **ElevenLabs:** leave it as a sketchpad, ask for written permission, or later keep paid audio outside the repository?
8. **Disclosure:** how should the repository state that Claude wrote the sound, and that a model generated some of it?
9. **Reference:** which games' sound should jTD be near? The goal asks for a bar to judge against, and only your ear can set it.

## Conclusion

The question began as "which tool makes the sound?" and turned into "what can the maker check?". The visual work succeeded because the agent could see its own mistakes. For sound, the nearest equivalent is not a better generator but a source the agent can read, a script that finds faults, and an owner whose words change one thing at a time. That is also why the project's vector idea carries over, fully for effects and in part for music: a recipe and a score are small, comparable and repeatable, even though the score still borrows its instruments.

The scarce resource is therefore the owner's listening time, not money or tools. Fifteen good minutes per round will decide more than any model choice, so everything an agent can settle alone should be settled before the owner presses play. The Storm Ridge is a demanding first level for the same reason: it needs the sound that code makes worst, thunder, and a moment no fixed score can cover, the count after the rain stops.

## Changes after review

1. Quality by ear is a seventh need; the main way is called a bet, with fallbacks.
2. Answer 4: rain and wind only when fitted, about one realistic sound in three kept.
3. "Costs nothing" became no money plus an estimate of listening time.
4. The vector parallel is weaker for music; what is committed is stated.
5. J-Ogg and the LGPL caveat added; a trial replaces the favourite decoder.
6. 48 kHz depends on the decoder; the tempo reason is gone.
7. Sonatina may render music but not be redistributed; it has the only confirmed free choir.
8. AudioGram is given as weak ground.
9. The la-sfx count no longer claims one listener; 250 Hz is named.
10. The local model needs two acceptances; its claims cite the README.
11. The ten seconds follow events; the 96 BPM proposal is gone.
12. Five omitted tools joined the shelf.
13. A table places all six levels in sound.
14. A glossary was added.
15. The owner is asked for reference games.
