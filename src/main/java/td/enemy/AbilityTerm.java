package td.enemy;

import td.term.Term;
import td.term.TermText;

import java.util.Locale;

/** An ability an enemy fires, named for the player. */
public enum AbilityTerm implements Term {
    BRACE("Brace", "shields itself against physical hits once badly hurt"),
    BULWARK("Bulwark", "shields itself as it is worn down"),
    STAGGER("Stagger", "loses its footing, and gets health back, once hits break its shield"),
    SHIELD_WALL("Shield Wall", "shields the allies near it against physical hits"),
    GUARD("Guard", "shields itself against physical hits, again and again"),
    PARRY("Parry", "shields itself for a moment each time it dodges"),
    PANIC("Panic", "throws up a shield once badly hurt"),
    ECTOPLASM("Ectoplasm", "thickens into a shield that holds until broken, once nearly gone"),
    STONE_SKIN("Stone Skin", "hardens into a shield that holds until broken as it is worn down"),
    WARD("Ward", "shields the allies near it from time to time"),
    MEND("Mend", "heals the allies near it"),
    RECOVER("Recover", "heals itself when it is left alone"),
    REWIND("Rewind", "turns health back to what it was a few seconds before"),
    TURN_BACK_TIME("Turn Back Time", "turns every other enemy on the board back to where it stood a few seconds before, every one to the health it had, and raises those killed since"),
    TURN_BACK_THE_HOUR("Turn Back the Hour", "turns the whole board back far, as Turn Back Time does, while the game stands still; nothing breaks it and daylight doesn't keep it to itself"),
    LAST_RITES("Last Rites", "heals the allies near it as it dies"),
    SHED_SKIN("Shed Skin", "sheds its skin to heal once badly hurt"),
    SHED_TAIL("Shed Tail", "drops a tail as each later phase of its fight begins"),
    LIFELINE("Lifeline", "heals what it was shed from, wherever that is"),
    ONE_FLESH("One Flesh", "as it dies, what it shed dies with it"),
    ALL_TO_SAND("All to Sand", "as it dies, everything it called turns to sand with it"),
    TURN_THE_GLASS("Turn the Glass", "turns every lane over, so those on the board walk back the way they came, until the next round"),
    STAND("Stand", "walks on to the next of its places as a phase of its fight begins, and stands there until the next"),
    HORDE("Horde", "pours out a horde that grows with every wave while it stands, which nothing it suffers stops"),
    HUNKER("Hunker", "hunkers down to heal once badly hurt"),
    FROZEN_BREATH("Frozen Breath", "ices over the towers that hurt it most, so that they do nothing for a while"),
    WHITEOUT("Whiteout", "ices over every tower near it as its last phase begins"),
    BOLT("Bolt", "bursts into speed the first time it is hit"),
    SIDESTEP("Sidestep", "speeds off each time it dodges"),
    SECOND_WIND("Second Wind", "speeds up once badly hurt"),
    FADE("Fade", "turns invisible the first time it is hit"),
    SHROUD("Shroud", "hides the allies near it"),
    PHASE("Phase", "turns invisible from time to time"),
    VANISH("Vanish", "turns invisible each time it dodges"),
    REINFORCE("Reinforce", "calls reinforcements"),
    BLACKOUT("Blackout", "puts out every Beacon; some light again as each phase of its fight begins, and all once it is dead"),
    SIGNALS("Signals", "signals every enemy on the board with each of its lamps in turn"),
    SWARM("Swarm", "calls spawnlings once badly hurt"),
    BROOD("Brood", "bursts into broodlings when it dies"),
    BLEED("Bleed", "sheds a swarm behind it for each part of its health it loses"),
    SPLIT("Split", "splits in two when it dies"),
    HATCH("Hatch", "hatches unless it is destroyed in time"),
    PUPATE("Pupate", "spins itself a cocoon after a while, unless it is killed first"),
    BRONZE_SHELL("Bronze Shell", "wears a huge shield that holds until broken, and recasts it again and again"),
    TOPPLE("Topple", "as it falls, brings down the wall of the maze nearest it"),
    CHARGE("Charge", "runs at each wall it can bring down as it comes to it, and breaks through unless it is stopped on the way"),
    GUST("Gust", "shoves the allies near it further along the path from time to time"),
    BOND("Bond", "calls its fallen twin back, reborn and stronger, unless both fall close together"),
    MIRROR_IMAGE("Mirror Image", "leaves a copy of itself behind each time it dodges"),
    REFORGE("Reforge", "gives way to a new body"),
    OPEN_FURNACE("Open Furnace", "stands open where another lane crosses its own, and plates whoever runs past"),
    LAST_WARD("Last Ward", "shields the allies near it as it dies"),
    HEALING_POOL("Healing Pool", "leaves pools behind it that heal the enemies who stand in them"),
    HASTE_FIELD("Haste Field", "leaves ground that speeds up the enemies who cross it, until the wave is over"),
    WARD_MINE("Ward Mine", "lays mines that shield the first enemy to step on them"),
    FORMATION("Formation", "calls its guards into formation round it, once, as soon as they have room on its lane"),
    THE_ORDER("The Order", "sends its knights in its place, and comes back where the last of them falls"),
    BLINDING_BURST("Blinding Burst", "blinds the towers near it as it dies"),
    THUNDERCLAP("Thunderclap", "blinds the towers near it once badly hurt, until the wave is over"),
    SPELL_WARD("Spell Ward", "gives the enemies near it magic resist once badly hurt"),
    LAST_STAND("Last Stand", "turns almost proof against hits, crits and debuffs once nearly dead"),
    ERUPTION("Eruption", "erupts as a phase of its fight begins, which throws the cold off it and leaves it spent for a while"),
    COMMAND("Command", "lowers the damage the allies near it take"),
    VENGEANCE("Vengeance", "hurries the allies near it on as it dies"),
    TRAILBLAZER("Trailblazer", "once badly hurt, the ground it runs over turns to haste ground behind it until the wave is over"),
    WAIL("Wail", "blinds the towers near it for a moment as it comes back"),
    CLEANSE("Cleanse", "lifts its strongest debuff from time to time, casting on the move"),
    ABLUTION("Ablution", "washes its strongest debuffs off from time to time, and heals for each it can't find"),
    SIGNAL_AHEAD("Signal Ahead", "its call for help, once badly hurt, lands further along its path"),
    MOLT("Molt", "once badly hurt, sheds its skin, once, clearing every debuff and hex on it"),
    HARDENING_POOL("Hardening Pool", "its pools harden the enemies in them against magic as well as mending them"),
    STONE_WARD("Stone Ward", "each stone shield it raises also shields every ally near it"),
    KINSTONE("Kinstone", "as it breaks, the body that broke off with it hardens into a shield that holds until broken"),
    BEDROCK("Bedrock", "breaks off behind a shield that holds until broken"),
    ROCKSLIDE("Rockslide", "comes down running"),
    OVERGROWTH("Overgrowth", "heals for a while where it comes down"),
    MARCH("The March", "calls the host's whole march after it, one walker behind another, until it falls"),
    LAST_MILE("The Last Mile", "drives itself and all who walk with it into a run, until it falls"),
    BEREFT("Bereft", "as it falls, all it called are struck still where they stand"),
    OWN_SHADOW("Own Shadow", "chases its own shadow, and heals as it catches it"),
    MIST("Mist", "heals from a stretch it crossed all but unhurt, and leaves mist lying on it"),
    VEIL("Veil", "can't be seen over the first half of each stretch"),
    HAUNTING("The Haunting", "every stretch left in mist rises as a ghost for each of its cells"),
    EN_GARDE("En Garde", "stands still to focus, then is far harder to hit"),
    CROSSED_BLADES("Crossed Blades", "crosses its blades into a shield, the stronger the harder it is to hit"),
    THE_CUT("The Cut", "cuts off the towers that hurt it most as its last phase begins"),
    DISPEL("Dispel", "lifts the strongest debuff from each ally near it from time to time"),
    ABSOLUTION("Absolution", "once the last of its candles lights, throws off every debuff and hex and heals"),
    DIVINE_SHIELD("Divine Shield", "once the last of its candles lights, raises a shield that nothing goes past"),
    LAST_PRAYER("Last Prayer", "kneels once nearly dead, and rises with new strength unless it is killed kneeling"),
    AMBER_SEAL("Amber Seal", "seals itself in amber for a while, where it grows back and its brood feeds it until the shell breaks"),
    RETINUE("Retinue", "calls its attendants one at a time from where its lane begins, a few alive at most"),
    MARTYR("Martyr", "as it dies, gives every ally near it a magic shield like its own"),
    DROPPED_PARCEL("Dropped Parcel", "drops a parcel each time it dodges; the next enemy to step on it hurries off"),
    DOWNPOUR("Downpour", "its rain puts out the fires on the enemies standing in it"),
    ALARM_PHEROMONE("Alarm Pheromone", "as it dies, hurries on every other hive enemy near it"),
    DEATH_STING("Death Sting", "as it dies, leaves a field that jams the towers near it until the wave is over"),
    UPDRAFT("Updraft", "each gust also clears the slows on the enemies it shoves"),
    TOTALITY("Totality", "once badly hurt, hides every ally in a wide circle round it, itself included, for a few seconds"),
    SHATTER("Shatter", "as it dies, its shards shield the allies near it"),
    REAP("Reap", "heals each time one of its own falls apart or dies near it"),
    FROZEN_SIGNAL("Frozen Signal", "calls a small group for help each time a freeze lands on it"),
    RIME("Rime", "ice crusts it in a shield that holds until broken each time a freeze lands on it"),
    BRITTLE("Brittle", "its plating gives way a step each time a freeze lands on it"),
    TORPOR("Torpor", "does not regenerate while a freeze holds it, nor for a moment after");

    private final String title;
    private final String sentence;

    AbilityTerm(String title, String sentence) {
        this.title = title;
        this.sentence = sentence;
    }

    @Override
    public String key() {
        return "ability." + this.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String title() {
        return this.title;
    }

    @Override
    public TermText describe() {
        return TermText.of(this.sentence);
    }
}
