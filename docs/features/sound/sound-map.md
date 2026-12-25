# The sound map

Everything in jTD that a player perceives and that could carry a sound, with a proposed tier. It is the scope to
judge and approve, not a description of how anything sounds. Music is not listed here; the first set's stems are in
[`first-set.md`](first-set.md).

**Tiers.** **always**: one variant, loudest. **own act**: what the player just did, immediate, never dropped.
**announce**: once per occurrence. **crowd**: short, quiet, several variants, capped and merged. **loop**: anything
continuous, one loop per kind however many sources. **silent**: no sound.
A boss's signature move heard more often than every ten seconds is a crowd sound of that boss, quiet and capped, not
an always-heard one.

**Shares.** Rows with the same id play the same sound. An id marked * is in the first set already; the others are
working names. A rank is the same sound made lower, longer or fuller, so it adds no id.

**How often.** A number comes from the documents. A plain word without a number is an estimate.

**Source.** GAMEPLAY, CONTENT and WAVE-SCRIPTS are in `docs/`; first-set is `docs/features/sound/first-set.md`.

## Mechanics: what the music and the mix do with the game

Not events with a sound of their own, but ways the whole sound follows the game's state. The first three are the
owner's ideas (Dec 22); the rest come from the research or from this map. Each can be tried in the catalogue before
it is decided. All of them ask for one thing of the game's playback: a mixer of its own, with every stem of a music
set running on one clock.

| Mechanic | What the player hears | What it takes | How it can fail |
|---|---|---|---|
| **A boss's health drives the music** (owner) | The boss's music grows as its health falls: a layer joins at each step | The boss's music written as three or four layers that each sound finished with those under them; the layers fade in at thresholds of health or at the boss's own phases | A boss that heals makes the layers come and go ("pumping"): a layer that has joined stays. More than four steps are not heard as steps |
| **Pause calms the sound** (owner) | On pause everything dulls as under water or behind covered ears and the effects stop; or the music slows down and sinks, as a tape that stops, and spins up again on resume | Dulled: one low-pass filter and a drop in level on the whole mix, a few lines. Slowed: the mixer reads the music slower, pitch falling with it; all stems share the clock, so they stay in step | The slowed form must not be taken for a boss's standstill, which is its own moment (near silence). Slowing without the pitch falling is not practical |
| **Time turned back plays the sound backwards** (owner) | On The Last Hour, as the boss turns time back, the last seconds of everything heard run backwards, then the music goes on from where time now stands | The mixer keeps the last few seconds of its own output and reads them backwards for as long as the game stands still; no extra music is written | Fit for what is rare and large and holds the game still (the boss's turn every fifteen seconds). The small Timekeepers rewind every seven seconds each, and the Obelisk's Yesterday (a passive upgrade, no standstill) sets single enemies back: they get a short sound made backwards, not the music |
| The level's music follows the wave | Building: the bed. A wave: bed and pulse. Late rounds or lives being lost: all three | Three layers a level (first set) | A thin bed; a full mix that buries the effects |
| The game stands still | A boss's standstill drops the music to near nothing and returns on the event | The states of a boss's music (first set, the twins' table) | Mistaken for pause if both sound alike |
| A raised game speed | Effects come closer together and are thinned by the limits; the music keeps its tempo and pitch | Limits counted in real time | Sped-up music or effects tire at once |
| Where on the board | A sound is heard left or right as its place on the board is | A pan from the cell's column, never fully to one side | Wide pans tire on headphones |
| A tower that is stopped sounds stopped | A jammed, blinded or iced tower's own shots are duller or absent, so the ear tells which towers still fight | A second, duller take of a shot, or a filter on that tower's voice | One more thing to tell apart in a busy wave |
| The blinding clap dulls the player's ears too | After the Thunderclap the whole mix is dull for a moment, then clears | The pause's filter, driven by the event | Used often it tires; one boss only |

## 1. The player's acts

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Pick a tower to place | A tower button or its key `q`–`u` | now and then | own act | `ui.click` * | GAMEPLAY, A level |
| Cancel placement, put a spell down | `Esc`, right-click or another tower's key | now and then | own act | `ui.click` * | GAMEPLAY, Controls |
| Place a tower | A click on a buildable cell builds and selects it | now and then | own act | `ui.build` * | GAMEPLAY, A level |
| Select a tower | The side panel shows its stats and tree | every few seconds | silent | — | first-set, 5 |
| Hover (button, node, wave preview, cell) | A tooltip or a placement preview | many a second | silent | — | first-set, 5 |
| Inspect an enemy | A click on a moving enemy fills the side panel | now and then | silent | — | first-set, 5 (selection) |
| Buy an upgrade | A node is bought, with every node it needs, in one payment | now and then | own act | `ui.upgrade` * | GAMEPLAY, Controls |
| Buy by tier strip or `a`–`g` | Buys every affordable single node of a tier | now and then | own act | `ui.upgrade` * | GAMEPLAY, Controls |
| Pick a fork or cluster member | Stormcaller or Hexer, a captive, a stone, a rune and so on | rare | own act | `ui.upgrade` * | GAMEPLAY, Towers and upgrades |
| Switch a cluster member | Free between waves; may carry or sell follow-ups | rare | own act | `ui.upgrade` * | GAMEPLAY, Towers and upgrades |
| Downgrade a node | Right-click takes the node back and refunds three quarters | rare | own act | `ui.sell` * | GAMEPLAY, Controls |
| Sell a tower | `Delete`; three quarters back | now and then | own act | `ui.sell` * | GAMEPLAY, Towers and upgrades |
| Cast a tower spell | Long Shot, Storm Cloud, Effigy, Soul Hunt, Dragon's Flight, Whiteout, Eagles, Ice Shockwave, Lightfall, Air Strike, Menhir; each spell's own sound is in section 2 | now and then | own act | (per spell, section 2) | GAMEPLAY, Spells |
| Take a spell in hand, aim it | The key or tile takes the spell and the board shows its reach | now and then | own act | `ui.click` * | GAMEPLAY, Spells |
| Cast the Tether | The Rift's spell: holds an enemy 3 s or gives a tower Frenzy for 9 s | rare | own act | `sp.tether` | GAMEPLAY, Spells |
| Cast the Breach | The Rift's floor opens and takes the walking enemies in a circle | once a round at most | own act | `sp.breach` | GAMEPLAY, Spells |
| Change a tower's targeting | No such control is documented (the Spotlight's aim is bought as a node) | - | silent | — | not found, see 8 |
| Send the next wave | `Space`, `P`, or a speed key while a wave waits; the wave's own signal is in section 6 | once a wave | own act | `ui.click` * | GAMEPLAY, Controls |
| Change the game speed | `h` `j` `k`: normal, fast, super fast | now and then | own act | `ui.click` * | GAMEPLAY, Controls |
| Pause and play on | `Space` or `P` | now and then | own act | `ui.click` * | GAMEPLAY, Controls |
| Skip a boss standstill | `Space` while a boss holds the game still | rare | own act | `ui.click` * | GAMEPLAY, Controls |
| Restart the last wave | `z`, confirmed mid-level | rare | own act | `ui.click` * | GAMEPLAY, Controls |
| Restart the level | `x` once the level is over | rare | own act | `ui.click` * | GAMEPLAY, Controls |
| Back to the level menu | `m`, confirmed mid-level | rare | own act | `ui.click` * | GAMEPLAY, Controls |
| Pick a level | Click on the level-select screen or `1`–`9` | rare | own act | `ui.click` * | GAMEPLAY, A level |
| Confirm or cancel a question | `Enter` or `Esc` | rare | own act | `ui.click` * | GAMEPLAY, Controls |
| Results sheet lifted or brought back | `Esc` or the Results button | rare | own act | `ui.click` * | GAMEPLAY, A level |
| Damage numbers and Signs buttons | `n` and `b` change what the board shows | rare | own act | `ui.click` * | GAMEPLAY, Damage numbers |
| Refusal: not enough money | A buy does not happen (that a click is made and refused is inferred) | now and then | own act | `ui.refuse` * | first-set, 5 |
| Refusal: cell cannot be built on | No tower is placed (inferred: only buildable cells take one) | now and then | own act | `ui.refuse` * | GAMEPLAY, A level |
| Refusal: spell aim or cooldown | A red aim, none ready, or no enemy out: the tile flashes | now and then | own act | `ui.refuse` * | GAMEPLAY, Spells |

## 2. Towers

Which levels offer which towers is not said; all seven are counted for every level (inferred).

### Sniper

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Sniper shot | One aimed shot; its tracer arrives a moment later | every few seconds (inferred) | crowd | `tw.sniper.shot` * | CONTENT, Towers |
| Sniper hit | The enemy is struck; a crit shows a larger number | every few seconds | crowd | `tw.sniper.hit` * | first-set, 5 |
| Ricochet | A shot hops to another enemy | every few seconds | crowd | `tw.sniper.ricochet` | CONTENT, Towers |
| Loaded round (Fourth Shot, Silver Round, Hollow Point) | Every 4th shot is sure to crit or does something more | every 4th shot | crowd | `tw.sniper.shot` * | CONTENT, Towers |
| Execution (Executioner) | A crit kills a badly hurt enemy outright; `LETHAL` shows | now and then | crowd | `tw.sniper.execute` | GAMEPLAY, Damage numbers |
| Grudge grows and is spent (Headhunter) | A damage bonus builds and a crit uses it | every few seconds | silent | — | GAMEPLAY, Tower terms |
| Steady Aim stacks | The longer it fires, the faster; stacks fade | continuous | silent | — | CONTENT, Towers |
| Snap Shot (casts itself) | An extra sure crit that breaks an enemy's cast | now and then; 10 hits charge it | crowd | `tw.sniper.snap` | CONTENT, Towers |
| Long Shot: aim | The rifle falls silent for 2 s and follows its target | rare; a cooldown of 30 s | own act | `sp.longshot.aim` | CONTENT, Towers |
| Long Shot: the shot | One huge hit, and others near its line | rare | own act | `sp.longshot.shot` | CONTENT, Towers |
| Long Shot broken | A Freeze, or the target dying or hiding, ends the aim; no cooldown starts | rare | silent | — | GAMEPLAY, Tower terms |

### Burst, Stormcaller and Hexer

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Burst throw | A stone is thrown at a random target | many a second | crowd | `tw.burst.throw` * | CONTENT, Towers |
| Stormcaller or Hexer throw | The same stone from a forked tower | many a second | crowd | `tw.burst.throw.stormcaller` *, `tw.burst.throw.hexer` * | first-set, 5 |
| Burst splash | The stone bursts where the target stood | many a second | crowd | `tw.burst.splash` * | CONTENT, Towers |
| Arc, Chain Lightning, Wild Arc (Stormcaller) | Lightning jumps from enemy to enemy | every few seconds | crowd | `tw.burst.arc` | GAMEPLAY, Tower terms |
| Static discharge | A badly hurt tagged enemy discharges into itself | every few seconds | crowd | `tw.burst.arc` | GAMEPLAY, Tower terms |
| Soulbrand burst (Hexer) | A tagged enemy bursts as it dies | every few seconds | crowd | `tw.burst.soul` | GAMEPLAY, Tower terms |
| Spark or Soul flies home | What a discharge or burst dealt returns to the tower | every few seconds | silent | — | GAMEPLAY, Tower terms |
| Shockwave (casts itself) | A bolt at every enemy in range | now and then | crowd | `sp.shockwave` | GAMEPLAY, Tower terms |
| Thunderstrike (casts itself) | Lightning onto the healthiest enemy, which is Dazed | now and then | crowd | `sp.thunderstrike` * | GAMEPLAY, Tower terms |
| Hex cast (Doom, Blight, Backlash; casts itself) | Enemies are cursed and glow round the outline | now and then | crowd | `sp.hex` | GAMEPLAY, Status effects |
| Doom comes due | A demon's head dives onto the enemy and bites | now and then | crowd | `tw.burst.doombite` | GAMEPLAY, Status effects |
| Backlash strikes | A heal or shield on a hexed enemy hurts it instead | now and then | loop | `loop.backlash` | GAMEPLAY, Status effects |
| Blight, Blight Cloud, Contagion, Silence on hexed | Statuses put on enemies | every few seconds | silent | — | CONTENT, Towers |
| Storm Cloud cast | A cloud is thrown and follows the crowd for 6 s | rare | own act | `sp.stormcloud` | CONTENT, Towers |
| Storm Cloud bolts | The cloud strikes the healthiest enemy under it | once a second for 6 s | crowd | `tw.burst.arc` | CONTENT, Towers |
| Storm Cloud standing | The cloud itself | continuous while it lasts | loop | `loop.stormcloud` | CONTENT, Towers |
| Effigy cast | A doll binds the highest rank in range for 6 s | rare | own act | `sp.effigy` | CONTENT, Towers |

### Mortar

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Mortar launch | A slow shell leaves the tube | every few seconds | crowd | `tw.mortar.launch` * | CONTENT, Towers |
| Mortar blast | The shell lands and splashes | every few seconds | crowd | `tw.mortar.blast` * | CONTENT, Towers |
| Heavy shell | A shell that hits much harder and flies slower | now and then | crowd | `tw.mortar.blast` * | CONTENT, Towers |
| Aftershock | The ground bursts again 1 s later | every few seconds | crowd | `tw.mortar.blast` * | CONTENT, Towers |
| Barrage, Carpet Bombing, Fire for Effect | Several shells one after another | now and then | crowd | `tw.mortar.launch` * | CONTENT, Towers |
| Nuke (Fusion) | A fused shell: wider blast and a flash over the whole board | rare | crowd | `tw.mortar.nuke` | CONTENT, Towers |
| Payload lands (Napalm, Tar, Cryo, Flare) | The shell leaves ground behind | now and then | crowd | `tw.mortar.blast` * | CONTENT, Towers |
| Burning ground (Napalm; also Scorched Earth) | Flames burn whoever stands in them | continuous | loop | `loop.zone.fire` | GAMEPLAY, Ground zones |
| Tar ground | Poisons and slows | continuous | loop | `loop.zone.tar` | GAMEPLAY, Ground zones |
| Frost ground | Chills, hurts and freezes | continuous | loop | `loop.zone.frost` | GAMEPLAY, Ground zones |
| Fallout | Drains spirit | continuous | loop | `loop.zone.fallout` | GAMEPLAY, Ground zones |
| Flare | Reveals; lasts until the wave ends, three at most | continuous | loop | `loop.zone.flare` | GAMEPLAY, Ground zones |
| Ground zone ends or is faded | It dies down or fades at a sale or wave clear | now and then | silent | — | GAMEPLAY, Ground zones |
| Air Strike cast | A plane flies in along the drawn line | rare | own act | `sp.airstrike` | GAMEPLAY, Spells |
| Air Strike shells | Three shells fall and land | rare; each falls 0.6 s | crowd | `tw.mortar.blast` * | GAMEPLAY, Spells |

### Scorcher

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Flame stream | Lights on a full tank, streams, dies when empty or nothing is left | continuous while firing; 1.5 s on a bare tank | loop | `tw.scorcher.flame` * | CONTENT, Towers |
| Captive fuel (Daemon, Dragon) | The same stream with another flame | continuous | loop | `tw.scorcher.flame` * | CONTENT, Towers |
| Yeti's Breath | A cold stream that pulses twice a second | continuous | loop | `loop.scorcher.frost` | CONTENT, Towers |
| Scorch, Singe, Burn, Torment or Terror daze | Statuses the stream puts on | continuous | silent | — | CONTENT, Towers |
| Possession (Captive's Legacy) | A dead enemy's Soulfire passes to another | now and then | silent | — | CONTENT, Towers |
| Shatter of Yeti ice | Ice its stream made bursts as it ends | now and then | crowd | `tw.shatter` | CONTENT, Towers |
| Soul Hunt cast (Daemon) | A daemon's head lands and pours into one enemy | rare | own act | `sp.soulhunt` | CONTENT, Towers |
| Soul Hunt leaps | Its prey dies; it grows and leaps, Dazing where it lands | every few seconds, 10 s at most | crowd | `tw.scorcher.leap` | CONTENT, Towers |
| Dragon's Flight cast | A dragon flies across the whole board | rare | own act | `sp.dragonflight` | CONTENT, Towers |
| Whiteout cast (Yeti) | A storm grows over 3 s | rare | own act | `sp.whiteout` | CONTENT, Towers |
| Whiteout roar | The storm ends and freezes those inside | rare | crowd | `sp.whiteout.roar` | CONTENT, Towers |

### Aerie

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Missile launch | A homing missile leaves the nest | many a second | crowd | `tw.aerie.launch` * | CONTENT, Towers |
| Missile hit | Magic damage and a Freeze | many a second | crowd | `tw.aerie.hit` * | CONTENT, Towers |
| Ruby, Shade, Moonstone missiles | Other missiles from a second-missile or stone pick | every few seconds | crowd | `tw.aerie.hit` * | CONTENT, Towers |
| Freeze on an enemy | It is inside ice | many a second | silent | — | GAMEPLAY, Status effects |
| Ice Wake | Enemies passing ice are Chilled | every few seconds | silent | — | GAMEPLAY, Tower terms |
| Shatter | Ice bursts on the enemies around it | every few seconds | crowd | `tw.shatter` | CONTENT, Towers |
| Release | The whole nest at once | every 14th freeze | crowd | `tw.aerie.release` | CONTENT, Towers |
| Alarm | An enemy is near its exit: the window lights, the nest loads faster | continuous while it holds | silent | — | CONTENT, Towers |
| Missile loaded, birds circling or taking wing | What the tower shows between and during waves | every few seconds | silent | — | GAMEPLAY, Towers and upgrades |
| Eagles cast | Eagles fly to an enemy and carry it back | rare | own act | `sp.eagles` | CONTENT, Towers |
| Ice Shockwave cast | A ring grows over the whole board, freezing | rare | loop | `loop.iceshockwave` | CONTENT, Towers |

### Obelisk

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Field | Hurts and drags all inside | continuous while enemies are in it | loop | `tw.obelisk.field` * | CONTENT, Towers |
| Toll builds, drag, Hush | Stacks and statuses in the field | continuous | silent | — | CONTENT, Towers |
| Sundial shadow turning | A shadow sweeps round the stone | once every 5 s, always | silent (the owner, 2026-12-25) | — | CONTENT, Towers |
| Sundial shadow hits (and Moon Shadow) | A hit on every enemy the shadow passes | every few seconds | silent (the owner, 2026-12-25) | — | CONTENT, Towers |
| Rune strike (Stillness, Ages, Shadow) | The rune strikes at every 5th Toll | every few seconds | crowd | `tw.obelisk.rune` | CONTENT, Towers |
| Knell | The stone rings at noon and strikes everyone in the field | every 5 s (inferred: each turn) | crowd | `tw.obelisk.knell` | CONTENT, Towers |
| Yesterday | A passive upgrade: every 7th sun day (35 s of game time) the stone's shadow runs backward and sets back each enemy it passes; no standstill | every 35 s a stone | crowd | `tw.obelisk.yesterday` | CONTENT, Towers |
| Menhir lands, 0.5 s after the cast; silent if the wave ends before | A stone lands on the path and shoves enemies | rare | own act | `sp.menhir` | GAMEPLAY, Spells |
| Menhir worn through or ending | The stone goes; those near gain Toll | rare; 8 s at most | crowd | `sp.menhir.end` | GAMEPLAY, Spells |

### Beacon

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Beacon light | Lights towers and reveals enemies; never shoots | continuous | silent | — | CONTENT, Towers |
| Spotlight picks an enemy | The beam holds one enemy | now and then | silent | — | CONTENT, Towers |
| Watchman, Daylight, Glare, Prism | Marks and reveals carried by the light | continuous | silent | — | CONTENT, Towers |
| Head Start, Mentor, Breakthrough, Kinship | Towers in the light learn faster | continuous | silent | — | CONTENT, Towers |
| Lightfall cast | The light is thrown onto a place | rare; a cooldown of 35 s | own act | `sp.lightfall` * | CONTENT, Towers |
| Lightfall light standing and going out | It lasts 5 s | continuous for 5 s | silent | — | GAMEPLAY, Spells |

### All towers

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| A tier opens | XP opens it; the tower dips, rises and raises dust | rare | announce | `ui.tier` * | GAMEPLAY, Towers and upgrades |
| A tower can afford an upgrade | A green arrow shows on the tower | every few seconds | silent | — | GAMEPLAY, Towers and upgrades |
| A spell is ready | Its pip lights and the spell bar counts it; several within a second count as one | now and then | announce | `ui.spell.ready.<spell>` *, one for each of the eleven spells the player casts from a tower | first-set, 5 |
| Frenzy or Haste on a tower | It fires faster for a while | now and then | silent | — | GAMEPLAY, Tower terms |
| A tower is jammed or blinded | It fires slower or misses | now and then | announce | `tw.stopped` | GAMEPLAY, Tower terms |
| A tower is iced over | It stands still until the ice falls; the arc shows how long | rare | announce | `tw.stopped` | GAMEPLAY, Towers in ice |

## 3. Enemies

### Movement and death

The documents group the enemies by where they appear (every level, or one level's own) and by the ladder they are on.
Only the Ghost is said to float and be Airborne; nothing else is said to fly, except the Brood Nurses at a seal
(section 5). The split of deaths into small and heavy bodies is mine (inferred from size and armor words).

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Walking | Every enemy but those below walks its lane | continuous | silent | — | first-set, 5 (steps) |
| Ghost floating | Airborne; ground zones do not reach it | continuous | silent | — | CONTENT, Enemies |
| Drone buzzing | The Drone is drawn as a buzzing bee | continuous | silent | — | CONTENT, Enemies |
| Eagles carry an enemy | It is Airborne, carried back along its lane | rare | silent | — | CONTENT, Enemies |
| Death of a small enemy | Walker, Runner, Courier, Mite, Skirmisher, Relay, Mender, Ghost, Salamander and the levels' small ones | many a second | crowd | `en.death.small` * | CONTENT, Enemies |
| Death of a heavy enemy | Knight, Juggernaut, Golem, Yeti, Magma, Templar, Hive Guard, Glass Sentinel, Sand Reaver, Bronze Bull | every few seconds | crowd | `en.death.big` * | CONTENT, Enemies |
| Death of a Raindrop | A tiny drop is gone | many a second | crowd | `en.raindrop.death` * | first-set, 5 |

### Abilities and traits of the enemies found on several levels

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Mite and Broodling broods | It bursts into smaller ones as it dies (from Veteran) | every few seconds | crowd | `en.split` | CONTENT, Enemies |
| Golem splits | Two Golemites come out (from Veteran) | now and then | crowd | `en.split` | CONTENT, Enemies |
| Relay calls Walkers | Walkers appear when it is hurt or frozen | now and then | crowd | `en.call` | CONTENT, Enemies |
| Champion Knight calls Squires | Three Squires | every 3 s | crowd | `en.call` | CONTENT, Enemies |
| Mirror Image (Mirage) | A copy is left at each dodge | every few seconds | crowd | `en.call` | CONTENT, Enemies |
| Dodge | An aimed shot misses an agile enemy | every few seconds | crowd | `en.dodge` | GAMEPLAY, Crits and dodges |
| Sprint, haste and speed when hurt | Runner, Courier, Skirmisher, Hornet and others run faster | every few seconds | silent | — | GAMEPLAY, Status effects (a status) |
| Mender's heal, regeneration, Hunker, Molt | Health comes back; debuffs are shed | every second | silent | — | CONTENT, Enemies |
| Heal or shield burst as a Mender dies; Alarm Pheromone | Allies near a dying enemy are healed, shielded or sped up | now and then | silent | — | CONTENT, Enemies |
| Cleanse and Dispel | A debuff is lifted from allies or itself | every 3 to 5 s | silent | — | CONTENT, Enemies |
| Shield raised | Knight, Golem, Juggernaut, Magma's last stand, Templar, Parry and others | every few seconds | silent | — | CONTENT, Enemies (a status) |
| Shield broken | A shield that holds until broken gives way | every few seconds | crowd | `en.shield.break` | GAMEPLAY, Status effects |
| A cast winds up | A bar fills under the health bar; some casts hold it still | every few seconds | crowd | `en.cast` | GAMEPLAY, Enemies |
| Vanishing | Ghost when first hit; Skirmisher after a dodge; Dark and Invisible affixes | every few seconds | silent | — | CONTENT, Enemies (a status) |
| Ghost's Wail; Juggernaut blinds as it dies | Towers near are blinded | now and then | announce | `tw.stopped` | CONTENT, Enemies |
| Cold breath of the Champion Yeti, jamming auras | Towers near fire slower and reach less far | continuous | loop | `loop.jam` | CONTENT, Enemies |
| Jamming field (Champion Hornet) | Ground that jams towers until the wave ends | continuous | loop | `loop.jam` | GAMEPLAY, Ground zones |
| Blinding field (Juggernaut) | Ground that blinds towers until the wave ends | continuous | loop | `loop.blind` | GAMEPLAY, Ground zones |
| Helping auras (Ghost shroud, Magma ward, Hivemind) | Allies near are tougher or harder to aim at | continuous | silent | — | CONTENT, Enemies |
| Healing ground (Magma, Elite Raincloud, Molten Core) | Heals who stands on it; 4 to 6 s | continuous | loop | `loop.zone.heal` | GAMEPLAY, Ground zones |
| Hardening ground (Champion Magma) | Heals and protects | continuous | loop | `loop.zone.heal` | GAMEPLAY, Ground zones |
| Haste ground (Runner, Trailblazer, Herald) | Speeds enemies until the wave ends | continuous | loop | `loop.zone.haste` | GAMEPLAY, Ground zones |
| Ward mine (Elite Knight) triggered | The first enemy on it gets a Shield | now and then | silent | — | GAMEPLAY, Ground zones |
| Parcel (Courier, Herald) picked up | The first enemy on it sprints | now and then | silent | — | GAMEPLAY, Ground zones |

### One level's own enemies

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Larva spins a Cocoon | It stops and becomes a cocoon | now and then | crowd | `en.cocoon` | CONTENT, Enemies |
| Cocoon hatches | A Hornet comes out after 6 s | now and then | crowd | `en.hatch` | CONTENT, Enemies |
| Brood Nurse's ward and heal | Shields and heals allies | every second | silent | — | CONTENT, Enemies |
| Death Sting | A Champion Hornet's sting stays as a jamming field | rare | loop | `loop.jam` | CONTENT, Enemies |
| Raincloud bursts | It breaks into Raindrops as it dies | every few seconds | crowd | `en.raincloud.burst` * | CONTENT, Enemies |
| Raincloud's rain ground | Heals and puts out burns | continuous | loop | `loop.zone.rain` | GAMEPLAY, Ground zones |
| Gale's gust | Shoves the enemies beside it forward | every 4 s | crowd | `en.gale.gust` * | CONTENT, Enemies |
| Timekeeper's Rewind | Turns nearby enemies' health back | every 7 s | crowd | `en.rewind` | CONTENT, Enemies |
| Sandling crumbles | It loses health and dies on its own | every few seconds | crowd | `en.death.small` * | CONTENT, Enemies |
| Glass Sentinel cracks and shards | A freeze cracks it; a Champion's death shields allies | now and then | silent | — | CONTENT, Enemies |
| Sand Reaver falls apart | Two Sandlings come out | every few seconds | crowd | `en.split` | CONTENT, Enemies |
| Sand Reaver's Reap | It heals as Sandlings die near it | every few seconds | silent | — | CONTENT, Enemies |
| Eclipse hides allies; Totality | Allies are hidden from aimed shots | every few seconds | silent | — | CONTENT, Enemies (a status) |

### Ranks and affixes

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Rank (Grunt to Champion) | A badge, a tougher and stronger enemy | continuous | silent | — | GAMEPLAY, Rank (changes the death sound's weight only) |
| Rank Boss | Unique enemies and type bosses | rare | always | (section 5) | GAMEPLAY, Boss fights |
| Stat affixes, kinds, proofs | More health, armor, speed or immunity; a pip on the board | continuous | silent | — | WAVE-SCRIPTS, Affixes |
| Huge | A bigger body with more health | now and then | silent | — | WAVE-SCRIPTS, Tricks (death weight only) |
| Commanding, Healing, Jamming (aura affixes) | An aura on allies or towers | continuous | loop | `loop.enemy.aura` | WAVE-SCRIPTS, Auras |
| Warding | Allies near get a shield | every 5 s | silent | — | WAVE-SCRIPTS, Auras (a status) |
| Screaming | Allies sprint as it dies | now and then | crowd | `en.scream` | WAVE-SCRIPTS, Auras |
| Blinding | Towers near are blinded as it dies | now and then | announce | `tw.stopped` | WAVE-SCRIPTS, Tricks |
| Dark, Invisible, Enraged, Shielded, Rotting, Taunting, Adapting | States it carries or enters | every few seconds | silent | — | WAVE-SCRIPTS, Tricks |
| Rich or Poor | A kill pays double or half | now and then | silent | — | WAVE-SCRIPTS, Tricks (money of a kill) |

## 4. Levels

Each level gets its own ambience (inferred: the documents give a place, and only The Storm Ridge has a brief).
Lives are given only where the documents state them.

| Level | Place (the documents' words) | Own enemies | What happens during play | Length | Boss |
|---|---|---|---|---|---|
| The Amber Hive | 20×13 comb, honey lane, old husks | Drone, Hive Guard, Brood Nurse, Larva, Cocoon, Hornet | Board dims and blackens in the Warden's fight | 16 waves; lives not said | The Warden |
| The Labyrinth | 9×9 board, one winding lane, walls, a glowing thread at the end | Bronze Bull | Walls break or fall and change the way | 3 rounds; lives not said | Talos (round 2), the Minotaur (round 3) |
| The Last Hour | 9×15 board, wind-rippled sand, lanes dusk, glass and sand, an hourglass | Sandling, Timekeeper, Glass Sentinel, Sand Reaver | A sand heap grows each round; lanes turn over; black board | 12 waves per lane; lives not said | The Keeper of Hours |
| The Storm Ridge | 16×11 ridge in the rain, wet stone, pale stars | Raincloud, Raindrop, Gale | Rain; it stops and returns in the fight; board black, then dark | 12 waves per lane, 4 lives | The Thunder and the Lightning |
| The Rift | 17×15 board, a tear in the middle, rift light | Mirage, Herald, Eclipse | A silent lane opens later; cracks tear wider; a hole opens; the Breach | 12 waves per lane, 3 lives | The Monolith (one round), the Haunting (last) |
| Iron Crossing | 18×13 board, steel lane, scorched iron plates, "the hardest" | none but the boss's | A rush lane crosses the long one three times | 15 waves per lane, 3 lives | The Iron Colossus, then the Molten Core |

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Amber Hive ambience | The comb | continuous | loop | `amb.hive` | CONTENT, Levels |
| Labyrinth ambience | The maze | continuous | loop | `amb.labyrinth` | CONTENT, Levels |
| Last Hour ambience | Sand and wind | continuous | loop | `amb.sand` | CONTENT, Levels |
| Storm Ridge rain | Steady rain on rock | continuous | loop | `amb.rain` * | first-set, 5 |
| Storm Ridge wind | Gusts come and go | continuous | loop | `amb.wind` * | first-set, 5 |
| Storm Ridge far thunder | Weather thunder, silent while the twins live | rare, at random | loop | `amb.thunder.far` * | first-set, 5 |
| Rift ambience | The tear | continuous | loop | `amb.rift` | CONTENT, Levels |
| Iron Crossing ambience | Iron and the crossing | continuous | loop | `amb.iron` | CONTENT, Levels |
| Rift's silent lane opens | A lane that sent nothing starts sending | once | silent | — | CONTENT, Levels |
| Ground sign laid as the boss's round is sent | Iron plate, inlays, the heap of sand growing | once a wave at most | silent | — | CONTENT, Levels |
| Level ground's boss sign changes | The Rift's stones wedge into the tear after the Monolith | once | silent | — | CONTENT, Levels |

## 5. Bosses

The last phase of every boss shares `boss.phase`. **Each boss is to have an entrance and a fall of its own** (the owner, 2026-12-25: by its lore,
as the twins have them), so the shared `boss.type.arrive` below is out, and `boss.down` holds only until a boss has its own. The twins keep the first set's ids. A standstill falls on
a phase change or the end of the fight, so it has no sound of its own.

### What holds for every boss

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| A boss phase dims the board | The ground darkens; light returns when the boss falls | rare | silent | — | GAMEPLAY, Boss fights (covered by the phase sound) |
| Last phase standstill | The game stands still 2.4 s | once a fight | always | `boss.phase` | GAMEPLAY, Boss fights |
| Ending standstill | Only five fights have one (the Golem type boss, the Colossus family, the Keeper, the Minotaur, the Warden): the game stands still 3.6 s as the fight ends | once a fight | always | `boss.down` | code study, `study/flow_and_bosses.md` |
| A boss gets through | It takes every life | rare | always | `sig.defeat` * | GAMEPLAY, Boss fights |

### Type bosses

The documents name no level for any of these but the Haunting (The Rift).

#### The Pilgrimage (Walker)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.type.arrive` | CONTENT, Enemies |
| Phase 2 | After 5 s: a dim board; it slows and starts calling | rare | always | `boss.phase` | CONTENT, Enemies |
| Phase 3 | The first Elite comes: a dark board | rare | always | `boss.phase` | CONTENT, Enemies |
| Phase 4 | At 40% health: a black board; all sprint | rare | always | `boss.phase` | CONTENT, Enemies |
| Calls a Walker (signature) | A Walker appears where the lane begins | every 1.75 s, later 0.85 s | crowd | `boss.walker.call` | CONTENT, Enemies |
| Drops the shrine, opens its hood | On its last mile | rare | always | `boss.walker.hood` | CONTENT, Enemies |
| Fall | It dies and the fight ends | rare | always | `boss.down` | CONTENT, Enemies |

#### The Grandmaster (Knight)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.type.arrive` | CONTENT, Enemies |
| Knights of the Order form round it | Four come into formation | once | always | `boss.knight.order` | CONTENT, Enemies |
| A formation Knight falls | A square on the shield cracks | rare | crowd | `boss.knight.crack` | CONTENT, Enemies |
| Phase 2: the great shield breaks | Its pieces drop | rare | always | `boss.phase` | CONTENT, Enemies |
| Steps off; Knights of the Order run for it (signature) | It leaves and three or five set off | 8 s after, then again | always | `boss.knight.order` | CONTENT, Enemies |
| Steps back behind a shield | It returns where the last Knight fell | rare | always | `boss.knight.return` | CONTENT, Enemies |
| Fall | It dies and the fight ends | rare | always | `boss.down` | CONTENT, Enemies |

#### The Last Lap (Runner)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.type.arrive` | CONTENT, Enemies |
| A new lap (phases 2 and 3) | Off the board half a second, then again | rare | always | `boss.phase` | CONTENT, Enemies |
| Its shadow sets off (signature) | A shadow runs ahead on laps 2 and 3 | twice a fight (inferred: once a lap) | always | `boss.runner.shadow` | CONTENT, Enemies |
| It catches its shadow | It heals | rare | always | `boss.runner.catch` | CONTENT, Enemies |
| Fall | It dies and the fight ends | rare | always | `boss.down` | CONTENT, Enemies |

#### The Immaculate (Mender)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.type.arrive` | CONTENT, Enemies |
| Phases 2 and 3 | At two thirds and one third health | rare | always | `boss.phase` | CONTENT, Enemies |
| Ablution (signature) | It casts for 1 s and washes debuffs off | every 4 s | crowd | `boss.mender.wash` | CONTENT, Enemies |
| Fall | It dies and the fight ends | rare | always | `boss.down` | CONTENT, Enemies |

#### The Haunting (Ghost)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.type.arrive` | CONTENT, Enemies |
| Gone and back between stretches (signature) | It vanishes for 1.5 s and returns elsewhere | every few seconds | crowd | `boss.ghost.pass` | CONTENT, Enemies |
| Phases 2 and 4 | From two thirds health (blinds on return) and once its ghosts are gone | rare | always | `boss.phase` | CONTENT, Enemies |
| Phase 3: the Shades rise | It is gone; a Shade rises on each cell of mist, 48 at most | rare | always | `boss.ghost.shades` | CONTENT, Enemies |
| Blinds towers as it returns | Towers within 2 cells, 2 s | every few seconds | announce | `tw.stopped` | CONTENT, Enemies |
| A stretch heals it and stays in mist | Health comes back | every few seconds | silent | — | CONTENT, Enemies |
| Fall | It dies and the fight ends | rare | always | `boss.down` | CONTENT, Enemies |

#### The Blackout (Relay)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.type.arrive` | CONTENT, Enemies |
| Every Beacon goes dark | As it enters | once | always | `boss.arrive.blackout` | CONTENT, Enemies |
| Signal (signature) | A lamp signals: lift, heal, shield or sprint for every enemy | every 4 s, last phase 2 s | crowd | `boss.relay.signal` | CONTENT, Enemies |
| Phases 2 to 4: a lamp is lost | Some Beacons light again; the board grows lighter | rare | always | `boss.phase` | CONTENT, Enemies |
| A squad of Elites comes | At arrival and with each lamp | rare | crowd | `en.call` | CONTENT, Enemies |
| Death relights every Beacon | All light returns | once | silent | — | CONTENT, Enemies |
| Fall | It dies and the fight ends | rare | always | `boss.down` | CONTENT, Enemies |

#### The Citadel (Juggernaut)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.type.arrive` | CONTENT, Enemies |
| Phases 2 to 4: Bulwark (signature) | A wall of shield rises round it | rare | always | `boss.citadel.bulwark` | CONTENT, Enemies |
| Bulwark breaks: Stagger | It is Dazed and heals | rare | always | `boss.citadel.break` | CONTENT, Enemies |
| Roofs and merlons knocked off, lane broken | Looks that change as it is hit and walks | every few seconds | silent | — | CONTENT, Enemies |
| A flag goes up as it falls | Part of the fall | once | silent | — | CONTENT, Enemies |
| Fall | It dies and the fight ends | rare | always | `boss.down` | CONTENT, Enemies |

#### The Long Winter (Yeti)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.type.arrive` | CONTENT, Enemies |
| Frost breath (signature) | It stands 1 s and ices the tower that hurt it most, more in later phases | every 8 s | crowd | `boss.yeti.breath` | CONTENT, Enemies |
| Phases 2 to 4 | At 75%, 50% and 25%, each darker; frost closes in | rare | always | `boss.phase` | CONTENT, Enemies |
| Whiteout | Ices every tower near it as the last phase begins | once | always | `boss.yeti.whiteout` | CONTENT, Enemies |
| Freezes over and bursts; flowers | Its death | once | always | `boss.down.yeti` | CONTENT, Enemies |
| Ice breaks off its back | Hits knock ice off | every few seconds | silent | — | CONTENT, Enemies |

#### The Caldera (Magma)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.type.arrive` | CONTENT, Enemies |
| Crust cracks, falls flat, slams shut | Chill and freeze open it; thaw closes it | every few seconds | crowd | `boss.magma.crust` | CONTENT, Enemies |
| Eruption (signature) | At half health it erupts and stands Dazed 9 s | rare | always | `boss.magma.erupt` | CONTENT, Enemies |
| Fall | It dies and the fight ends | rare | always | `boss.down` | CONTENT, Enemies |

#### The Landslide (Golem)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.type.arrive` | CONTENT, Enemies |
| Breaks apart (signature, each split) | Into 2, 4, then 8 bodies thrown along the lane | rare | always | `boss.golem.break` | CONTENT, Enemies |
| Kinstone, Bedrock, Stone Skin shields | A shield rises on a body | now and then | silent | — | CONTENT, Enemies |
| Rockslide and Overgrowth | A piece runs or heals as it lands | rare | silent | — | CONTENT, Enemies |
| A body dies, not the last | One piece is gone | now and then | crowd | `en.death.big` * | CONTENT, Enemies |
| Fall | It dies and the fight ends | rare | always | `boss.down` | CONTENT, Enemies |

#### The Untouchable (Skirmisher)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.type.arrive` | CONTENT, Enemies |
| En Garde | It stands and gains agility; a Freeze or Daze breaks it | every 8 s | crowd | `boss.fencer.engarde` | CONTENT, Enemies |
| Doubles appear and go | Copies walk by it as agility rises; none while held | now and then | silent | — | CONTENT, Enemies |
| Phase 2: crossed blades | A shield rises; dim board | rare | always | `boss.phase` | CONTENT, Enemies |
| Phase 3: The Cut (signature) | Up to five towers are cut dark for 8 s; black board | rare | always | `boss.fencer.cut` | CONTENT, Enemies |
| Fall | It dies and the fight ends | rare | always | `boss.down` | CONTENT, Enemies |

#### The Vigil (Templar)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.type.arrive` | CONTENT, Enemies |
| A candle lights or goes out | Each kind of weakness lights one | at most one every 2 s | silent | — | CONTENT, Enemies |
| Absolution (signature) | The sixth candle: debuffs lifted, it heals | now and then | always | `boss.vigil.absolve` | CONTENT, Enemies |
| Divine Shield rises and breaks | No debuff lands while it holds | now and then | crowd | `boss.vigil.shield` | CONTENT, Enemies |
| Phases 2 and 3 (Martyr) | To 2/3 and 1/3; in the third no armor, twice the speed | rare | always | `boss.phase` | CONTENT, Enemies |
| Kneels and rises | At 20% health, 3 s | once | always | `boss.vigil.kneel` | CONTENT, Enemies |
| Fall | It dies and the fight ends | rare | always | `boss.down` | CONTENT, Enemies |

### Level bosses

#### The Warden (The Amber Hive)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.arrive.warden` | CONTENT, Enemies |
| Calls Drones | 1 s cast, two or four come | every 5 s | crowd | `en.call` | CONTENT, Enemies |
| Calls Brood Nurses | They come from the lane's start and fall in behind | every 5 s | crowd | `en.call` | CONTENT, Enemies |
| Amber Seal (signature, twice) | At 50% and 19%: sealed in amber 10 s; black board | rare | always | `boss.warden.seal` | CONTENT, Enemies |
| Nurses fly to it; cords feed it | It heals while sealed | continuous for 10 s | loop | `loop.warden.cords` | CONTENT, Enemies |
| The shell breaks | Enough damage cuts every cord | rare | always | `boss.warden.shell` | CONTENT, Enemies |
| Frenzy (last phase) | The game stands still; it runs twice as fast | rare | always | `boss.phase` | CONTENT, Enemies |
| Death: the brood is Dazed | All it called stop for 9 s | once | silent | — | CONTENT, Enemies |
| Fall | It dies and the fight ends | rare | always | `boss.down` | CONTENT, Enemies |

#### The storm's twins (The Storm Ridge)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | The Thunder opens the last round, the Lightning follows it in; the board stays calm while both stand | once | always | `boss.arrive` * | first-set, 5 |
| Thunder's rumble | Jams the towers near it | continuous | loop | `boss.thunder.rumble` * | first-set, 5 |
| Thunderclap (signature) | Once badly hurt, it blinds towers until the wave ends | once a life | always | `boss.thunder.clap` * | CONTENT, Enemies |
| Lightning's sprint | It sprints after every dodge | every few seconds | crowd | `boss.lightning.sprint` * | CONTENT, Enemies |
| One twin falls | The game stands still, the board goes black, the rain stops | rare | always | `boss.twin.falls` * | CONTENT, Enemies |
| The ten seconds | The standing twin counts toward calling the other back: one pulse for each counted second, ten in order; a Freeze or Silence holds the count | rare; one a counted second | always | `boss.bond.count` * | first-set, 5 |
| Rebirth | The fallen twin returns, stronger; the rain comes back | rare | always | `boss.reborn` * | CONTENT, Enemies |
| Both down | The fight is over at once, with no standstill; the rain stops | once | always | `boss.end` * | first-set, 5 |

#### The Keeper of Hours (The Last Hour)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.arrive.keeper` | CONTENT, Enemies |
| Turn Back Time (signature) | The board goes back 3 s, later 6 s; game stands still about 1.5 s | every 15 s | always | `boss.keeper.turn` | CONTENT, Enemies |
| Calls a Timekeeper | Phases before the last | every 5 s | crowd | `en.call` | CONTENT, Enemies |
| Jams towers near it | Time runs slow round it | continuous | loop | `loop.jam` | CONTENT, Enemies |
| Phase 2: Stand | At half health it is at a crossing at once | rare | always | `boss.phase` | CONTENT, Enemies |
| Turn Back the Hour | The whole board goes back 15 s while still about 4.5 s, and again about 5 s at a third | twice | always | `boss.keeper.hour` | CONTENT, Enemies |
| Horde pours out | Enemies come from the crossing | every 8 s | crowd | `en.call` | CONTENT, Enemies |
| Phase 3 | At a third health: a black board | rare | always | `boss.phase` | CONTENT, Enemies |
| Turn the Glass | Every lane turns over; enemies turn about | once | always | `boss.keeper.glass` | CONTENT, Enemies |
| Calls packs from the exits | Unpaid packs of the level's enemies | every 10 s | crowd | `en.call` | CONTENT, Enemies |
| Death: all it called turns to sand | Part of the fall | once | silent | — | CONTENT, Enemies |
| Fall | It dies and the fight ends | rare | always | `boss.down` | CONTENT, Enemies |

#### The Iron Colossus and the Molten Core (Iron Crossing)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.arrive.colossus` | CONTENT, Enemies |
| Open Furnace (signature) | It stops 8 s at a crossing with its furnace open | three times | always | `boss.colossus.furnace` | CONTENT, Enemies |
| Furnace standing open | Damage is carried into the Core | continuous for 8 s | loop | `loop.colossus.furnace` | CONTENT, Enemies |
| A squad comes | Runners come down, out of the door, or up | three times | crowd | `en.call` | CONTENT, Enemies |
| Shield given at the crossing | What comes near gains a shield | now and then | silent | — | CONTENT, Enemies |
| Emptied at half health | The game stands still; it will stop no more | rare | always | `boss.phase` | CONTENT, Enemies |
| Colossus falls, the Molten Core rises | A new boss where it fell | rare | always | `boss.core.rise` | CONTENT, Enemies |
| Core leaves healing pools | Ground that heals escorts | continuous | loop | `loop.zone.heal` | CONTENT, Enemies |
| Core sheds Embers | Three at each seventh of health lost | now and then | crowd | `en.split` | CONTENT, Enemies |
| Fall | It dies and the fight ends | rare | always | `boss.down` | CONTENT, Enemies |

#### The Monolith (The Rift)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.arrive.monolith` | CONTENT, Enemies |
| Stone Skin (signature, two times) | At two thirds and one third: board darkens, cracks tear wider | rare | always | `boss.monolith.skin` | CONTENT, Enemies |
| Hole opens at the path's end | Wider as it comes near | continuous | loop | `loop.monolith.hole` | CONTENT, Enemies |
| Last stand | Once nearly dead, until it dies | rare | always | `boss.phase` | CONTENT, Enemies |
| Heals when left alone | Health comes back | now and then | silent | — | CONTENT, Enemies |
| The rift takes it back | Its death | once | always | `boss.down.monolith` | CONTENT, Enemies |

#### Talos (The Labyrinth)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.arrive.talos` | CONTENT, Enemies |
| First shield breaks | The dark board lights | rare | always | `boss.phase` | CONTENT, Enemies |
| Shield recast (signature) | A huge shield holds until broken, again and again | now and then | always | `boss.talos.shield` | CONTENT, Enemies |
| Later shields break | The shield gives way | now and then | always | `boss.talos.break` | CONTENT, Enemies |
| Throws its shell at a wall | The game holds still; the wall falls and it kneels | once | always | `boss.down.talos` | CONTENT, Enemies |

#### The Minotaur (The Labyrinth)

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| Arrival | It comes onto the board | rare | always | `boss.arrive.minotaur` | CONTENT, Enemies |
| Bellow | Jams the towers near it | continuous | loop | `loop.jam` | CONTENT, Enemies |
| Charge at a cracked wall (signature) | A fresh hide, and it runs ever faster | six at most | always | `boss.minotaur.charge` | CONTENT, Enemies |
| Hide broken | It stumbles back to a walk | six at most | crowd | `boss.minotaur.hide` | CONTENT, Enemies |
| Charge stopped by a Daze | The wall stands for good | rare | silent | — | CONTENT, Enemies |
| Breaks through a wall | The game holds still; the wall stays open | six at most | always | `boss.minotaur.wall` | CONTENT, Enemies |
| Bloodlust (phases 2 and 3) | At two thirds and one third health | rare | always | `boss.phase` | CONTENT, Enemies |
| Walls sink as it falls | The game stands still; the thread is left glowing | once | always | `boss.down.minotaur` | CONTENT, Enemies |

## 6. The game's flow

| Event | What happens | How often | Proposed | Shares | Source |
|---|---|---|---|---|---|
| A wave starts | The player sends it | once a wave | announce | `sig.wave.start` * | GAMEPLAY, A level |
| Towers wake | A ripple across the board as the wave starts | once a wave | announce | `sig.wave.start` * | GAMEPLAY, A level |
| An enemy enters | Enemies come in one after another | many a second | silent | — | WAVE-SCRIPTS, Spacing |
| A wave ends; towers fall asleep | Barrels hang, lights are low | once a wave | announce | `sig.wave.clear` * | GAMEPLAY, A level |
| A round bonus pays | No enemy leaked: credits, and the cash icon flashes | once a wave at most | announce | `sig.bonus` * | GAMEPLAY, A level |
| A kill pays money and XP | Income from kills | many a second | silent | — | first-set, 5 |
| Damage numbers and damage over time | Numbers rise from hits | many a second | silent | — | GAMEPLAY, Damage numbers |
| A life is lost | An enemy gets through | now and then | always | `sig.life.lost` * | first-set, 5 |
| Few lives left | The first set warns when one life is left | once | announce | `sig.life.last` * | first-set, 5 |
| Victory | The level is won; the last death plays out first | once a level | always | `sig.victory` * | GAMEPLAY, A level |
| Defeat | The level is lost and pauses itself | once a level | always | `sig.defeat` * | GAMEPLAY, A level |
| Results sheet comes up | Score, lives, towers, bosses and a small map | once a level | silent | — | GAMEPLAY, A level (after victory or defeat) |
| Playing on after a loss | Enemies act on; towers are silent | rare | silent | — | GAMEPLAY, A level |
| Raised game speeds | Everything happens faster | now and then | silent | — | GAMEPLAY, Controls (no event of its own) |
| A new enemy wave preview | The Waves panel shows what comes | once a wave | silent | — | GAMEPLAY, Controls |
| Enemy sent back in time, lanes turned | Only in the Keeper's fight and by Yesterday | rare | silent | — | GAMEPLAY, Boss fights (sounds in 2 and 5) |
| Breach gives enemies back | They walk in again after 2 s | rare | crowd | `sp.breach.return` | GAMEPLAY, Spells |

## 7. Counts

A shared sound counts once. A sound used by rows of two tiers counts in the higher one. Variants are not counted, nor is
music.
A single level counts everything any level can play, plus its own enemies, ambience and boss. Which common enemies
and which type bosses a level sends is not said (see 8), so the common enemy sounds are counted for every level and
a type boss only where a document places it.

| Scope | always | own act | announce | crowd | loop | Total |
|---|---|---|---|---|---|---|
| Whole game | 49 | 19 | 7 | 53 | 28 | 156 |
| The Amber Hive | 8 | 17 | 7 | 37 | 17 | 86 |
| The Labyrinth | 13 | 17 | 7 | 36 | 16 | 89 |
| The Last Hour | 9 | 17 | 7 | 36 | 16 | 85 |
| The Storm Ridge | 11 | 17 | 7 | 39 | 20 | 94 |
| The Rift | 10 | 19 | 7 | 37 | 17 | 90 |
| Iron Crossing | 8 | 17 | 7 | 35 | 17 | 84 |

Of the whole game's sounds, 41 are first-set ids. The shared arrival, phase change and fall keep the
**always** column lower than one set of them per boss would.

## 8. Not said by the documents

- How long a wave or a level lasts in minutes.
- How many towers a board holds late in a level (only The Labyrinth says nine), and how many fire at once.
- How fast each tower fires at its base, and each enemy's usual numbers in a wave, so every "many a second" and
  "every few seconds" above is an estimate.
- How fast "fast" and "super fast" are, and whether the ten seconds of the twins, the boss standstills, the spell
  durations and the other timers run on game time or real time at raised speed. The documents give seconds only.
- Whether a standstill stops or keeps what is already sounding, and what pause does to it.
- Which of the common enemies each level sends. Only The Storm Ridge (walkers, knights, ghosts, in first-set) and
  Iron Crossing (Golems, Juggernauts, Magma, Couriers, Skirmishers, Ghosts, Mites) say.
- Which levels send which type boss, apart from the Haunting on The Rift.
- The lives of The Amber Hive, The Labyrinth and The Last Hour, and what "few lives left" means (first-set warns at
  one).
- Whether every level offers all seven towers.
- Any control that changes a tower's targeting, or a way to start a wave before the one running ends.
- What a refused purchase or a click on an unbuildable cell does on screen.
- Whether every boss fight has the 3.6 s standstill as it ends ("may" can be read two ways), and which phase of the
  Monolith, the Caldera and the Landslide is the one that stands still.
- Ground, weather, light and mood for The Amber Hive, The Labyrinth, The Last Hour, The Rift and Iron Crossing
  beyond the few words in section 4.

## 9. Answered since by the code study

The study of the code (Dec 23; its notes are in the memory archive `archive/sound-session-2026-12/research/study/`) settles some of section 8 and corrects this map in two places.

- **Speeds.** A tick is 50 ms of game time at every speed; fast runs 3.33 times and super fast 16.7 times as
  many ticks a second.
- **Game time** (stops in pause and in a standstill, runs faster at raised speed): the twins' ten seconds (200
  ticks), casts, the durations of effects and spells, the Keeper's turns, the towers' waking.
- **Real time** (the same at every speed, runs on in pause): a boss's standstill (1.2 to 4.8 s by its occasion),
  the board's dark coming and going, damage numbers. A player's pause does not stop a standstill's clock.
- **Standstills.** Only a fight's last loud phase stands still, and only five fights stand still at their end.
  The twins' fight does not (corrected in section 5).
- **Yesterday** is a passive upgrade of the Obelisk, not a spell of the player's (corrected in the mechanics
  table and in section 2).
- **Not in the game at all:** a notion of "few lives left", and weather: the rain is the ground's pattern, and
  thunder and wind have no source in the code.
- **The Storm Ridge** sends Walkers, Knights, Runners, Couriers, Skirmishers, Relays, Yetis, Juggernauts, Golems
  and Mites beside its own three, and no Ghosts. Its board stays calm while both twins stand, goes black as one
  falls and is dark after the rebirth; the Bond acts once a fight (corrected in section 5 and in the first set).
- **Refusals.** A refused purchase flashes the cash icon; a click on a cell that cannot be built on ends placing
  with no sign.
