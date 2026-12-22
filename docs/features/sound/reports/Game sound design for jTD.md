Model: claude-opus-5-6

# Write the sound, let the owner listen

jTD should get its sound mainly from sources that Claude can read: effects written as recipes in code, and music written as a score and rendered with free instruments. Real recordings under CC0 should cover what code does badly (thunder, creatures, metal). No Claude model can hear, so a sound made from readable text is the only kind the agent can inspect and correct itself; everything else rests on the owner's ear. This route costs nothing and fits a public Apache-2.0 repository. ElevenLabs does not fit it today: its terms forbid offering its output as isolated files, which is what a public asset folder does, and a paid plan does not lift that clause. The craft matters more than the tool. A tower defense fails by repetition, by one sound that fires too often, and by everything playing at once, so the limits on what sounds are part of the design. One thing remains unproven: no source shows an epic boss theme, written by a language model and played on free instruments, that listeners judged epic. A small pilot on The Storm Ridge should test that before a full set is made.

**How to read the marks.** Each conclusion carries the reliability its gatherer gave it.

| Mark | Meaning |
|---|---|
| [read] | A gatherer opened the source, usually through a tool that condenses pages |
| [search] | Taken from a search summary or a secondary site; the source page was not opened |
| [mixed] | From the notes on code effects or written music, which do not say fact by fact whether the page was opened |
| [inferred] | A gatherer's own reasoning |
| [report] | This writer's own synthesis; no gatherer checked it |

Nobody has listened to anything yet. Every statement about how something sounds is someone else's.

## Seven questions, seven short answers

**1. How does game sound design work, and how does it fit this game?** You name a few words for the style, list every event, decide which events deserve a sound, then mix by priority and limit repetition. Deciding what stays silent is half the work. For jTD: the player's own actions and rare events are always heard, while shots and hits are short, quiet, varied and capped. The sources agree on the rules [read]; jTD's own numbers are starting points to tune by ear [inferred].

**2. Can Claude understand sound as it understands pictures?** No. Current Claude models take text and images, not audio ([Anthropic](https://platform.claude.com/docs/en/models/overview)) [read]. It can read a score exactly, measure faults exactly, and read pictures of sound roughly. None of these tells whether a sound is pleasant, fitting or epic. The owner decides that.

**3. What exists for the task?** Enough, all of it free: CC0 banks (Kenney, Freesound), MIT and CC0 instruments, ffmpeg and Python for measuring, and two young Claude Code skills whose method is worth copying. Anthropic has no audio skill of its own ([skills repository](https://github.com/anthropics/skills/tree/main/skills)) [read]. The shelf is listed below.

**4. Can sound be made from code, as the art is made from vectors?** Yes for interface sounds, magic, electricity, whooshes and stylised hits. Rain and wind work when fitted to a recording. Voices, breaking glass, footsteps and clashing metal fail. Music has the same kind of source: a score in code, rendered with sampled instruments. The recipe or score is then the committed source, like the vector drawing.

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

**The level's signature is what a laptop cannot play.** One maker who fitted thunder to recordings places nearly all of it below 120 Hz ([la-sfx ambience notes](https://github.com/latentastronaut/la-sfx-skill/blob/main/skills/sfx/references/ambience.md)), and the same author warns that hits heavy in the deep bass vanish on small speakers ([mistakes list](https://github.com/latentastronaut/la-sfx-skill/blob/main/skills/sfx/references/mistakes.md)) [read]. Thunder, and the slow twin's low drums, need a second layer higher up. The owner should judge them on both laptop speakers and headphones.

**The twins want one motif in two speeds.** The gatherers suggest a shared figure, slow for Thunder and quick for Lightning, as two layers over one rhythm. When one falls, its layer drops out [inferred]. The player then hears who is alive.

**The ten seconds are a piece of their own.** The notes give advice for a freeze of one or two seconds: cut the music in about 100 milliseconds, hold one tone, return on the beat [inferred]. Ten seconds need more than that. The black board and the stopped rain already supply the strongest contrast a score has, which is silence. If the ten seconds run on the wall clock, a tempo of **96 beats a minute makes them exactly four bars** of 4/4, so the return can land on a downbeat. The cue needs two endings, victory and rebirth. Both must share the same opening, or the music would reveal the outcome early. If the outcome can fall before the ten seconds end, the cue must be leavable at every bar.

Rain also competes with everything. It is brightest at 2–4 kHz (same ambience notes) [read], just above the 600 Hz–2 kHz that Microsoft suggests for interface sounds [read]. The bed must sit low, and drop further when music and shots are dense.

### Flat art does not dictate the sound

Calm or flat games range from almost no music (The Witness) ([PCGamesN](https://www.pcgamesn.com/the-witness/the-witness-has-no-musical-score-a-soundtrack-would-work-against-the-game)) [search] through minimalist pulse (Mini Metro) ([interview](https://designingsound.org/2016/02/18/the-programmed-music-of-mini-metro-interview-with-rich-vreeland-disasterpeace)) [read] to piano and strings that use "all the stops" for bosses (Hollow Knight) ([interview](https://gamedeveloper.com/audio/crafting-an-evocative-score-for-i-hollow-knight-i-)) [read]. Nobody was found who put a full epic score on strictly flat vector art and explained the choice.

The gatherer describes three directions: the place speaks and music is an event; a small patterned ensemble; a storybook orchestra. The notes recommend a mix, with a small ensemble for the level and the big score kept for the boss [inferred]. It meets both stated wishes, and the epic comes from contrast. The boss must then share the level's key, motif and one instrument, or it will sound like another game. The owner should choose by ear between two mock-ups.

### What the craft asks of any tool

The toolkit is judged against six needs [report]:

1. Many close variants of one short sound.
2. One family resemblance across the whole set.
3. Layers that stay in step to the sample.
4. Loops without a seam.
5. A source that can be changed in one named point after feedback.
6. A licence that lets the raw file lie in a public repository.

## The toolkit: readable sources win five of the six needs

A recipe or a score meets needs 1, 3, 4, 5 and 6 by its nature: a seed gives variants, a shared bar count gives layers, and a note can be changed alone. Need 2 is a matter of discipline in every way of working. Generators fail need 5 most clearly. A new prompt gives a new sound, and the agent can neither hear nor read what changed [report].

### Ways of making sound against the kinds the game needs

Cost and licence risk close each cell. "Blocked" means the way works, but the ElevenLabs terms keep its raw files out of a public repository; other services need payment.

| Kind of sound | Written as code | Written as music and rendered | Free banks, edited | AI service | Local open model |
|---|---|---|---|---|---|
| **Interface and economy** | **Strong.** One maker's listener kept clean interface sounds and power-ups ([la-sfx](https://github.com/latentastronaut/la-sfx-skill/blob/main/skills/sfx/references/mistakes.md)); another's rejected bell and glass tones ([Earshot](https://github.com/Leonxlnx/earshot/blob/main/docs/VALIDATION.md)) [read]. $0, no licence risk | **Workable** for short cues in the level's key [inferred]. $0, low risk with MIT or CC0 instruments | **Strong.** [Kenney](https://kenney.nl/assets/interface-sounds) has 100 interface sounds, CC0 [search]. $0, lowest risk | **Workable.** Artefacts reported at the edges of short sounds [search]. Free plan about 50 a month; blocked | **Weak.** Short stylised cues suit models trained on recordings least [inferred]. $0, low risk |
| **Tower shots and hits** | **Strong** for energy, magic and whooshes; **weak** for glass and clashing metal (same la-sfx list) [read]. $0, no risk | **Not suited.** Shots locked to a beat fight the game's feedback [inferred] | **Strong** for wood, stone and metal; take several hits from one session [inferred]. $0; low risk, credit for CC-BY | **Workable** [search]. Blocked | **Workable** as a material layer, untested [inferred]. $0, low risk |
| **Enemy sounds** | **Workable** if stylised; **weak** for throats. No synthesis method tested gave convincing babble ([study](https://dl.acm.org/doi/pdf/10.1145/3165287)) [search]. $0, no risk | **Not suited** | **Strong.** Freesound is the one clean source likely to hold all of them [inferred]. $0; check who uploaded it | **Good on paper.** The newest model handles vocal sounds better ([docs](https://elevenlabs.io/docs/overview/capabilities/sound-effects)) [read]. Blocked | **Unknown.** No test on creatures found. $0, low risk |
| **Big moments** | **Workable** for risers, zaps and booms; a falling sine is heard as a drum, not a boom (la-sfx) [read]. $0, no risk | **Strong fit** for cues in key ([music-skill rules](https://github.com/owoevan-dev/music-skill/blob/main/skills/music-production/references/game-music.md)) [read]; quality untested. $0, low risk | **Workable.** [Kenney](https://kenney.nl/assets/music-jingles) has 85 jingles [search]; matching the key is hard. $0, low risk | **Workable**; key often honoured [read]. Blocked | **Workable** for textures, untested [inferred]. $0, low risk |
| **Ambience beds** | **Workable** for rain and wind if fitted to a recording; three rounds tuned by reasoning alone were rejected ([ambience notes](https://github.com/latentastronaut/la-sfx-skill/blob/main/skills/sfx/references/ambience.md)) [read]. Thunder is risky. $0, no risk | **Only** for drones and pads [inferred]. $0, low risk | **Strong.** Real rain and thunder exist under CC0 ([example](https://cluckfox.itch.io/rain-and-thunder)) [search]. $0; check the origin | **Strong technically**: a loop option, 30 seconds [read]. Blocked | **Promising.** Up to 120 seconds, runs on a CPU ([model card](https://huggingface.co/stabilityai/stable-audio-3-small-sfx)) [read]; no loop option. $0, low risk |
| **Level music in layers** | **Weak alone.** 9 of 12 music beds made from code failed by ear (Earshot) [read]. Good for pulses and basses. $0, no risk | **Best fit.** Exact layers, editable by the note. Expect rejection: 10 of 95 tunes were loved in one count ([Bakaus](https://www.paulbakaus.com/i-gave-my-website-a-boss-fight/)) [read]. $0, low risk | **Weak for layers.** Finished mixes, seldom with stems [search]. $0; CC0 or credit | **High quality**; layers by separating one mix [read]. ElevenLabs blocked; [Lyria 4](https://aistudio.google.com/docs/pricing) $0.10 a song; Suno from $10 a month, repository use unclear | **Weak.** The small model stands near the bottom of a blind vote ([leaderboard](https://artificialanalysis.ai/music/leaderboard/instrumental)) [read]; layers made apart will not align [inferred]. $0, low risk |
| **Boss music with phases** | **As a part**: synthesised bass, booms, risers [inferred]. $0, no risk | **Best fit, epic unproven.** Phases are layers of one score; no judged example found [mixed]. $0, low risk | **Fallback.** CC0 epic boss loops exist ([OpenGameArt](https://opengameart.org/content/cc0-cinematic-music)) [search]; phases only by crossfade. $0, low risk | **Highest ceiling**: one planned section per phase ([docs](https://elevenlabs.io/docs/eleven-api/guides/cookbooks/music/composition-plans)) [read]. Blocked; the others as above | **Weak** for the same reasons. $0, low risk |

### Effects from code reach far, and their failures are known

The most useful count comes from one maker who had a listener judge **715 synthesised sounds; 392 were kept** over three rounds. Sounds with no real-world original were kept about three times in four, imitations of real things about one time in three ([la-sfx](https://github.com/latentastronaut/la-sfx-skill/blob/main/skills/sfx/references/mistakes.md)) [read; one listener, not blind]. That favours jTD, whose towers are not real things.

"Not retro" comes from design: a short transient, a body, a tail, filtered noise and one shared space ([sfx-skill](https://github.com/owoevan-dev/sfx-skill/blob/main/skills/sound-effects/references/sound-design.md)) [read]. Claude's raw ability is middling. In a December 2026 benchmark of text turned into synthesised sound, Claude Opus 5.5 scored 45, against 66 for the best model ([AudioGram](https://arxiv.org/html/2612.22854v1)) [read in part; no human listeners]. The process has to carry the quality, not the first attempt.

The parallel with vector art is close. A recipe is a few lines of text plus a seed, and the sound can be rendered at build time or when a level loads. Two hundred sounds with four variants each take about 56 MB in memory [inferred]. A small kernel of our own needs no dependency. Among the Java synthesis libraries checked, only JSyn is both Apache-2.0 and confirmed to render without a sound device ([source](https://raw.githubusercontent.com/philburk/jsyn/master/src/main/java/com/jsyn/engine/SynthesisEngine.java)) [mixed].

### Music from a score is feasible; its epic ceiling is the open bet

The pipeline is a Python score, then MIDI, a free renderer, one audio file per layer, and mastering with ffmpeg [inferred]. Usable instruments exist: MuseScore General is MIT ([licence](https://ftp.osuosl.org/pub/musescore/soundfont/MuseScore_General/MuseScore_General_License.md)), and the orchestral VSCO 2 CE is CC0 ([repository](https://github.com/sgossner/VSCO-2-CE)) [mixed]. Sonatina is not usable, because its licence allows whole copies only non-commercially ([deed](https://creativecommons.org/licenses/sampling+/1.0/)) [mixed].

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
| Stable Audio 3 Small | $0, local ([repository](https://github.com/Stability-AI/stable-audio-3)) | Fine: "you own any outputs" ([licence](https://stability.ai/community-license-agreement)) | Separate models for effects and for music; free under $1M yearly revenue [read] |
| ACE-Step 1.5 | $0, local, MIT ([repository](https://github.com/ACE-Music/ACE-Step-1.5)) | Fine | Music; speed on a CPU unknown [read] |
| MusicGen, AudioGen | $0, local ([repository](https://github.com/facebookresearch/audiocraft)) | Avoid | Weights are non-commercial [read] |

If money is ever allowed, a full set would cost roughly $0 to $120 by any single route [inferred, with guessed retry rates]. Price does not decide this.

The owner allowed one small local model. It should be **Stable Audio 3 Small SFX**, because it serves the kinds where code is weakest: ambience and real materials. The music version would compete with the score, the stronger way [report]. Its download needs a Hugging Face account and acceptance of the licence, which only the owner can give.

Purely prompted audio has no human author in US law ([Copyright Office analysis](https://ipwatchdog.com/2025/01/29/part-two-copyright-office-ai-report-says-creative-prompting-doesnt-constitute-authorship/)) [read]. Such files cannot meaningfully be placed under Apache-2.0, and a notice should say so [inferred]. Disclosure is wise too. In November 2026 a Binding of Isaac expansion was review-bombed when players found undisclosed Suno music, which was removed two days after release ([Dexerto](https://www.dexerto.com/gaming/binding-of-isaac-fans-review-bomb-dlc-after-discovering-gta-6-mode-songs-are-ai-3430318/)) [read].

### The shelf: what to take, borrow and leave

| Need | Take | Leave, and why |
|---|---|---|
| Method for an agent | [sfx-skill](https://github.com/owoevan-dev/sfx-skill), [la-sfx-skill](https://github.com/latentastronaut/la-sfx-skill), [music-skill](https://github.com/owoevan-dev/music-skill): copy the method, not the code. All MIT, except three GPL scripts in the last [read] | Installing them whole: weeks to months old, one maintainer each |
| Measuring | ffmpeg (already installed), numpy, [soundfile](https://pypi.org/project/soundfile/), [pyloudnorm](https://pypi.org/project/pyloudnorm/) [read] | [essentia](https://pypi.org/project/essentia/): nothing to install on Windows [read] |
| Rendering music | [FluidSynth](https://github.com/FluidSynth/fluidsynth), or [sfizz](https://github.com/sfztools/sfizz-render) [mixed] | Strudel tools: AGPL, and samples with unclear licences [mixed] |
| Loops | [PyMusicLooper](https://github.com/arkrow/PyMusicLooper), MIT [read] | Audacity: must run with its window open [search] |
| Effects reference | [bfxr2](https://github.com/increpare/bfxr2), MIT, 23 kinds of synthesis to study [mixed] | Farnell's patches: no licence found; study only |
| Servers for Claude (MCP) | None needed; scripts reach everything [inferred] | Studio-program servers need a music program installed |
| Credits | [REUSE](https://reuse.software/spec-3.3/): licence and author per file, checkable by a tool [read] | A credits page written by hand alone |

## The technology: one line, one mixer, no MP3

Java can do everything the craft asks, with ordinary work. The JDK reads WAV, AIFF and AU, but not Vorbis, Opus, FLAC or MP3 ([module list](https://github.com/openjdk/jdk/blob/master/src/java.desktop/share/classes/module-info.java)) [read]. Left alone it buffers **500 milliseconds on a line and 1,000 on a clip** ([source](https://github.com/openjdk/jdk/blob/master/src/java.desktop/share/classes/com/sun/media/sound/DirectAudioDevice.java)) [read], so a shot would be heard long after it is seen. Separate lines also cannot be started in step ([jsresources](https://jsresources.sourceforge.net/faq_audio.html)) [read; old].

The answer is one line with a buffer of about 40–80 milliseconds and a mixer of our own. Layers then stay in step for free, because one clock drives them all, and voice limits, pitch spread, fades and ducking are small pieces of arithmetic. The mixer can be tested without a sound device [inferred]. Its weakness is that a pause of the Java machine also pauses the sound. A native engine through LWJGL avoids that, at about 3 MB for Windows ([OpenAL files](https://repo1.maven.org/maven2/org/lwjgl/lwjgl-openal/3.4.3/)) [read], and brings native code into a pure Java game. None of the open Java games surveyed plays music layers in step, so that part has no model to copy.

| Decision | Recommendation | Why |
|---|---|---|
| Sample rate | 48 kHz everywhere [report] | Opus requires it ([RFC 7845](https://rfc-editor.org/rfc/rfc7845.html)) [search], and common tempos divide evenly: a beat at 96 per minute is 30,000 samples |
| Masters | WAV, outside git [inferred] | Every re-export stays in the history for ever |
| Music and ambience in the game | Ogg Vorbis or Opus | About 60–100 MB for the full set, against 0.5–0.9 GB as WAV [inferred] |
| Effects in the game | Recipes rendered to memory, or WAV | No decoder needed [inferred] |
| Never | MP3 | Its hidden padding breaks loops ([libGDX](https://libgdx.com/wiki/audio/sound-effects)) [read] |

**The decoder is the one real licence choice.** The pure Java Vorbis decoders found are LGPL and old ([JOrbis](https://mvnrepository.com/artifact/org.jcraft/jorbis), 2012) [search]. Concentus decodes Opus in pure Java under a permissive licence ([licence](https://github.com/lostromb/concentus/blob/master/LICENSE)) [read], but needs a container parser beside it. Opus with Concentus fits the repository's licence better, if a trial confirms that its loops are exact [report].

Size is no obstacle for git: GitHub warns above 50 MiB per file and blocks above 100 ([GitHub](https://docs.github.com/en/repositories/working-with-files/managing-large-files/about-large-files-on-github)) [read]. How any of this enters the game's code belongs to the later study.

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
| One boss loop with a phase layer and the ten seconds | score with hybrid sounds | whether "epic" is reachable for $0 |

Ten sketches are not excessive when one count found one tune in ten loved. If the last row fails after honest rounds, the fallbacks are CC0 boss loops at no cost, or Lyria or Suno for the bosses only, once the owner allows a payment.

## What is not yet known

### Facts to verify before a decision rests on them

1. **Licences at the source.** Kenney's CC0 statement and every OpenGameArt and itch.io page were seen only in search summaries. Open and save each one before its file is used.
2. **Freesound's API terms** restrict distributing content outside one's own application, which sits badly with the CC licence on each sound. Read both before automating downloads.
3. **ElevenLabs' free tier contradicts itself.** The music exhibit shows media rights with credit, while the general terms say non-commercial only. This matters only if the owner wants to use it.
4. **Speed of the local model on this laptop**, and the size of its download. The only published time is from a Mac.
5. **The renderer on Windows.** Windows builds of sfizz are unconfirmed, and FluidSynth is not on this machine. Java's own synthesizer can render MIDI to a file, but through an internal class ([source](https://raw.githubusercontent.com/openjdk/jdk/master/src/java.desktop/share/classes/com/sun/media/sound/SoftSynthesizer.java)) [mixed].
6. **Exact loops from the decoder.** Whether JOrbis or Concentus trims the end of a file correctly was not checked.
7. **Real delay of Java sound.** No trustworthy current measurement exists; measure it here.
8. **librosa on Python 3.12.** One gatherer says it installs, another says version 1.1.0 needs 3.13. The other tools suffice without it.
9. **The ten seconds.** Whether they run on real time at raised game speed, whether the outcome can come early, and what the player does in them. The score depends on all three.
10. **Quality claims about the skills** are their authors' own; nobody ran them. The studies from late 2026 are mostly preprints.

Several questions found no source at all: how a tower defense sounds at double speed, how any game signals enemy rank by ear, a loudness target for PC games, and players' reactions to a boss score written by an agent.

### Questions only the owner can decide

1. **Direction:** a small ensemble with an epic boss, a storybook orchestra throughout, or a place that speaks with music only for events? To be chosen by ear from two mock-ups.
2. **Imitation or stylisation:** should creatures and weapons sound real, or like the flat art, clearly invented? The second favours code and one family.
3. **Local model:** will you open a Hugging Face account and accept the Stability licence?
4. **Freesound:** will you create an API key and approve the login for original files?
5. **Credit:** are CC-BY sounds welcome, with a credits page in the game, or only CC0?
6. **Decoder licence:** is an LGPL library acceptable, or only permissive ones?
7. **ElevenLabs:** leave it as a sketchpad, ask for written permission, or later keep paid audio outside the repository?
8. **Disclosure:** how should the repository state that Claude wrote the sound, and that a model generated some of it?

## Conclusion

The question began as "which tool makes the sound?" and turned into "what can the maker check?". The visual work succeeded because the agent could see its own mistakes. For sound, the nearest equivalent is not a better generator but a source the agent can read, a script that finds faults, and an owner whose words change one thing at a time. That also explains why the project's vector idea carries over so well: a recipe and a score are small, comparable and repeatable, and they carry few licence questions.

The scarce resource is therefore the owner's listening time, not money or tools. Fifteen good minutes per round will decide more than any model choice, so everything an agent can settle alone should be settled before the owner presses play. The Storm Ridge is a demanding first level for the same reason: it needs the sound that code makes worst, thunder, and the moment a score makes best, ten seconds after the rain stops.
