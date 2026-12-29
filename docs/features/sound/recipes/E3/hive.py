"""What stirs on The Amber Hive between two waves, and what its ground changes: a village at evening, then a comb that lives while the village stands empty.
Its things: old wood and iron latches, a pond, dry leaves, wax, straw and resin. No cue here is ever as loud as a tower or an enemy but the turn's three."""
from model import bed, loop, part, shot

OUT = "Close dry outdoor recording, quiet, natural."

DOOR = f"TrackType: SFX. An old wooden cottage door is unlatched with a small iron click and creaks open softly. {OUT}"
DOOR_SHUT = "TrackType: SFX. A wooden cottage door closes gently, one soft low wooden thud and an iron latch drops. Close dry recording, quiet, short."
TAVERN = "TrackType: SFX. Muffled murmur of a few people talking and laughing in a small tavern behind a wall, warm, low, indistinct. Steady room ambience."
BUZZ = "TrackType: SFX. Inside a huge beehive, thousands of bees hum together, a deep warm steady many-voiced drone. Close recording, dark, soft, constant."
WAX = ("TrackType: SFX. A thick dry crust of beeswax cracks and breaks away, a few dull brittle cracks and small soft crumbs falling. "
       "Close dry recording, short.")
STRAW = "TrackType: SFX. A thick bundle of dry straw is torn apart by hand, one strong rough rustling rip. Close dry recording, short."
BEAMS = "TrackType: SFX. A barricade of heavy wooden beams bursts apart, one strong deep wooden crash and splintering. Close dry outdoor recording, powerful, short."

SMALL = {"FAINT": "its row's level: life between two waves lies under everything the player must hear"}
SWELLS = {"LATE": "the fade-in of this recipe: it is meant to rise out of nothing"}

CUES = [
    # A first wording had crickets in it: one thin band at 4.7 kHz that beat once a second, 12 dB over its sides.
    loop("amb.village", "TrackType: SFX. A small river murmurs softly far away and a light breeze moves in the leaves of a few trees, evening. "
         "Outdoor field recording, calm, dark and soft, steady, no insects, no birds, stereo ambience.",
         30, rendered=43, heard="always", level="ambience", cross=4, channels=2, unlined=True, tamed=(0.4, 6), above=110, below=1800, seeds=(2,),
         listen_for="Meant as a village at evening. Under the tavern music: does it give the place air, or is the music enough here as well?"),
    loop("amb.hive", BUZZ, 31, heard="always", level="ambience", cross=4, channels=2, unlined=True, tamed=(0.4, 1.5), below=1800, seeds=(1,),
         listen_for="Meant as a comb full of life. Under the swarm's music, which hums too: does it add, or is it too much of it?"),
    # The latch and the creaks are kept and the thud under them is not, or the opening is measured as a second shutting.
    shot("amb.door", DOOR, 1.7, heard="n", level=("L200", -29), rendered=3, unlined=True, reach=0.1, fade=0.5, above=200, below=4000, seeds=(1, 2, 3), standing=SMALL,
         parts=[part("shut", DOOR_SHUT, 0.7, at=3.25, over=1, rendered=3, seeds=(1, 2, 4), reach=0.05, fade=0.6, below=2500)],
         listen_for="Meant as a neighbour's door, opened and shut after three seconds. Every half a minute or so while you build: does it stay pleasant?"),
    shot("amb.door", DOOR, 1.7, heard="n", level=("L200", -29), rendered=3, unlined=True, reach=0.1, fade=0.5, above=200, below=4000, seeds=(1, 2, 3), standing=SMALL, version="tavern",
         parts=[part("within", TAVERN, 3.3, at=0.35, over=-7, rendered=5, seeds=(1, 2, 4), reach=0.4, attack=0.4, fade=0.15, below=1400, swell=(0.3, 15, ((0, 0), (3.3, 0)))),
                part("shut", DOOR_SHUT, 0.7, at=3.25, over=1, rendered=3, seeds=(1, 2, 4), reach=0.05, fade=0.6, below=2500)],
         listen_for="The same door, meant with people behind it for as long as it is open. Against the plain one: which is the village?"),
    shot("amb.fish", "TrackType: SFX. A fish jumps in a calm pond, one small soft plop and a little ripple of water. Close dry recording, quiet, short.",
         1.0, heard="n", level=("L200", -29), rendered=3, unlined=True, reach=0.03, fade=0.6, below=4500, pitched=(-4, -6, -3), seeds=(1, 2, 3), standing=SMALL,
         listen_for="Meant as one fish in the village pond. Is it told from the Pond Splash?"),
    # The second seed holds a line of the decoder at 861 Hz and the third breaks off; most of all four lay under 200 Hz, a rumble: so it is cut there.
    shot("amb.mill", "TrackType: SFX. An old wooden windmill turns slowly in a light wind, one long low creak of its wooden axle. Outdoor recording, distant, quiet.",
         2.4, heard="n", level=("L200", -31), rendered=4, unlined=True, reach=0.8, attack=0.25, fade=0.5, above=220, below=1500, seeds=(1, 4), standing=SMALL | SWELLS | {"HIGHS APART": "both bands lie under 1% of its energy"},
         listen_for="Meant as old wood that turns, about once in 16 s. Is it a mill, and does it ever annoy?"),
    # Most of nine seeds howl in one band near 1 kHz, which is dipped; these three stand least over their sides there.
    shot("amb.gust", "TrackType: SFX. One gust of dry autumn wind sweeps through an empty village, dead leaves rustle over the ground, then it dies away. "
         "Outdoor field recording, low, lonely, quiet.",
         4.2, heard="n", level=("L200", -29), rendered=6, channels=2, unlined=True, reach=1.6, attack=0.9, fade=0.5, below=2800, dipped=(1000, 1.5, -5), seeds=(1, 2, 9), standing=SMALL | SWELLS,
         listen_for="Meant as wind over a village that nobody lives in any more. Every eleven seconds in the Swarming: too often?"),
    shot("amb.gate.shuts", "TrackType: SFX. A huge heavy wooden city gate swings on its iron hinges, one low long groan of wood and iron. Close dry outdoor recording, deep, dark.",
         0.8, heard="r", level="signal", rendered=3, unlined=True, reach=0.5, attack=0.04, fade=0.3, below=2500, drive=6, seeds=(2,),
         parts=[part("meets", "TrackType: SFX. A huge heavy wooden castle gate slams shut, one deep dull boom of thick wood. Close dry outdoor recording, powerful, low, short.",
                     1.6, at=0.52, over=7, rendered=3, seeds=(2,), reach=0.02, fade=0.7, below=2500),
                part("bar", "TrackType: SFX. A heavy wooden bar drops into iron brackets behind a gate, one solid wooden clunk with iron. Close dry recording, short.",
                     0.6, at=1.35, over=0, rendered=3, seeds=(2,), reach=0.03, fade=0.6, below=3000)],
         listen_for="Meant as the city that shuts its gate and bars it: the village is given up. Has it the weight of that?"),
    shot("amb.barricade.breaks", BEAMS, 1.4, heard="r", level="signal", rendered=3, unlined=True, reach=0.02, fade=0.6, below=4000, drive=6, seeds=(1,),
         parts=[part("beams", "TrackType: SFX. Heavy wooden logs fall and tumble onto earth, a few dull thuds, then still. Close dry outdoor recording, low, short.",
                     1.6, at=0.3, over=-4, rendered=3, seeds=(1,), reach=0.03, fade=0.6, below=2200)],
         listen_for="Meant as the barricade on the forest track bursting outward. Is it wood, and is it told from the amber that opens right after it?"),
    # Of four seeds the only one whose crack leaves room to be as loud as its row asks.
    shot("amb.amber.opens", "TrackType: SFX. A huge lump of hard amber resin cracks open, deep glassy cracks and a thick brittle crunch. Close dry recording, powerful, low.",
         1.5, heard="r", level="signal", rendered=3, unlined=True, reach=0.05, fade=0.6, below=3500, drive=6, seeds=(2,),
         parts=[part("wakes", BUZZ, 4.2, at=0.35, over=-5, rendered=6, seeds=(4,), reach=1.5, attack=1.3, fade=0.55, below=1400)],
         listen_for="Meant as amber that gives way and a hive that wakes behind it. Does the hum rise as something that is alive, before the new music begins?"),
    shot("amb.wax.breaks", WAX, 1.3, heard="r", level=("L200", -23), rendered=3, unlined=True, reach=0.05, fade=0.55, below=3800, drive=10, seeds=(3,),
         listen_for="Meant as the wax over the comb's lower opening breaking away: a new way for them. Is it dry and clearly no stone?"),
    shot("amb.skep.stirs", BUZZ, 2.6, heard="r", level=("L200", -25), rendered=6, unlined=True, reach=1.0, attack=0.7, fade=0.5, below=900, seeds=(4,), standing=SWELLS,
         parts=[part("rustle", STRAW, 0.6, at=0.9, over=-9, rendered=3, seeds=(4,), reach=0.1, attack=0.1, fade=0.6, below=2200)],
         listen_for="Meant as something large stirring inside the village's straw hive. Is it a warning of what comes a round later?"),
    shot("amb.straw.tears", STRAW, 1.0, heard="r", level=("L200", -21), rendered=3, unlined=True, reach=0.05, fade=0.5, below=4000, drive=4, seeds=(3,),
         parts=[part("let out", BUZZ, 2.6, at=0.3, over=-4, rendered=6, seeds=(3,), reach=1.0, attack=0.35, fade=0.6, below=1800)],
         listen_for="Meant as the straw hive torn open and its bees let out. Straw first, bees after: are both heard?"),
    shot("amb.road.opens", "TrackType: SFX. A few heavy stones and planks are dragged aside on a dirt road, scraping, then dropped. Close dry outdoor recording, dull, short.",
         1.8, heard="r", level=("L200", -25), rendered=3, unlined=True, reach=0.2, attack=0.05, fade=0.45, below=2800, drive=4, seeds=(4,),
         listen_for="Meant as a side road being cleared: a new way in, from the next round on. Is it noticed without being an alarm?"),
    # In round 36 the threads lay round 3.8 kHz, too sharp for the owner: the same ones, their top cut.
    # Another wording, a blanket that is wrapped, came out as a low thump.
    shot("en.cocoon", "TrackType: SFX. Sticky silk threads are wound quickly round something soft, a short dry stretchy rustle that tightens. Close dry recording, quiet, short.",
         0.49, heard="n", level="few", rendered=3, unlined=True, reach=0.2, attack=0.05, fade=0.4, slow=2, above=250, below=1300, drive=12, seeds=(1, 2, 4), standing={"EARLIER": "a rustle has no one attack: its loudest thread comes sooner or later", "LATER": "the same"},
         listen_for="The same threads, darker. Is it still sharp? Right after sp.amber.taken, is it still told from it?"),
    shot("en.hatch", "TrackType: SFX. A dry papery cocoon tears open with a small crisp rip, and an insect's wings flutter once. Close dry recording, short, fast decay.",
         0.49, heard="n", level="few", rendered=3, unlined=True, reach=0.04, fade=0.45, below=4200, drive=3, seeds=(1, 3, 4),
         listen_for="Meant as a hornet that comes out. Is it told from en.split, and from the cocoon being spun?"),
]
