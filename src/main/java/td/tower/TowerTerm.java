package td.tower;

import td.effect.EffectKind;
import td.enemy.TraitTerm;
import td.term.Side;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.beacon.LightfallMechanic;
import td.tower.mortar.AirStrikeMechanic;
import td.tower.obelisk.MenhirMechanic;
import td.tower.sniper.AimFocus;
import td.tower.sniper.SniperFlights;

import java.util.List;
import java.util.Locale;

/**
 * A buff, debuff or named mechanic of a tower, named for the player. A sentence mentions effect kinds, and tower terms
 * declared above it; its {@code {}} slots take them in order.
 */
public enum TowerTerm implements Term {
    STEADY_AIM("Steady Aim", Side.BUFF, "each shot adds a stack, kept across targets and kills; " + TermNumbers.seconds(AimFocus.STACK_SECONDS)
            + " after the last shot a stack fades, then the next"),
    FRENZY("Frenzy", Side.BUFF, "faster attacks for the next few shots; a second one starts it over"),
    HASTE("Haste", Side.BUFF, "faster attacks for a while"),
    FOURTH_SHOT("Fourth Shot", Side.BUFF, "a shot that is sure to crit"),
    SILVER_ROUND("Silver Round", Side.BUFF, "a shot of magic damage that ignores some magic resist"),
    HOLLOW_POINT("Hollow Point", Side.BUFF, "a shot that hits harder"),
    GRUDGE("Grudge", Side.BUFF, "more damage on every shot, at any enemy: each hit on an Elite, a Champion or a Boss "
            + "that does not crit adds to it, and the first crit of a shot the Sniper aimed spends it all; a hop "
            + "carries what its shot was fired with and never spends it; it lasts until the wave ends"),
    PATIENCE("Patience", Side.BUFF, "the Sniper's currency: every " + SniperFlights.HITS_PER_UNIT + " hits of its "
            + "shots that land earn one, a spell's own hits none; all of it goes into each of its abilities at once"),
    SNAP_SHOT("Snap Shot", Side.BUFF, "a shot outside the reload at the first enemy in range that starts a cast: sure "
            + "to crit, it breaks the cast, and no two Snipers spend one on the same cast"),
    LONG_SHOT("Long Shot", Side.BUFF, "the rifle falls silent and aims at the healthiest enemy in sight anywhere, "
            + "following it; then one shot hits it many times over, and every other enemy in sight near its line for a "
            + "share. A {}, or the enemy dying or hiding, breaks the aim and keeps the cost", EffectKind.FREEZE),
    PURSUIT("Pursuit", Side.BUFF, "a target that walks out of range alive and in sight is shot at a few more times, at "
            + "the normal reload, before any other target; it ends when the enemy dies or hides or the tower is stopped"),
    RICOCHET("Ricochet", Side.BUFF, "a hit, or only a crit, hops on to another enemy close by as a weaker shot of its own"),
    EXECUTIONER("Executioner", Side.BUFF, "a crit that leaves an enemy nearly dead kills it outright, but a Champion or a "
            + "Boss"),
    SPLASH("Splash", Side.BUFF, "where a shot lands it bursts: every enemy within the blast's edge takes a share of its hit, every enemy within its radius all of it"),
    HEAVY_SHELL("Heavy", Side.BUFF, "a shell that hits harder than a Normal one and flies slower"),
    NUKE_SHELL("Nuke", Side.BUFF, "two {} shells fused: a harder hit in a wider {} that leaves fallout applying {} and {}, and a flash that gives every enemy on the board {}", HEAVY_SHELL, SPLASH, EffectKind.DEAD_ZONE, EffectKind.SICKENED, EffectKind.IRRADIATED),
    PAYLOAD("Payload", Side.BUFF, "a special shell: the Mortar's damage as magic, and ground it leaves where it lands"),
    NAPALM_SHELL("Napalm", Side.BUFF, "a {} that leaves flames that apply {}", PAYLOAD, EffectKind.BURN),
    TAR_SHELL("Tar Shell", Side.BUFF, "a {} that leaves tar applying {} and {}, and holding {} on whatever stands in it", PAYLOAD, EffectKind.TARRED, EffectKind.POISON, EffectKind.WITHERED),
    CRYO_SHELL("Cryo", Side.BUFF, "a {} that leaves frost dealing magic damage, more to an enemy under {}, and applying {}, and {} to an enemy once it has taken enough pulses of frost", PAYLOAD, EffectKind.FREEZE, EffectKind.CHILL, EffectKind.FREEZE),
    FLARE("Flare", Side.BUFF, "a Normal shell that also leaves a flare lasting until the wave ends; every enemy that enters it gains {}", EffectKind.REVEALED),
    AFTERSHOCK("Aftershock", Side.BUFF, "where a Normal or a {} shell lands, the ground bursts again a moment later in "
            + "the same {}", FLARE, SPLASH),
    MAGAZINE("Magazine", Side.BUFF, "the shells it holds, front first: each firing loads the front ones, and new ones "
            + "drawn by lot join behind; a kind's share is how many of the shots it is over a long run"),
    BARRAGE("Barrage", Side.BUFF, "the front shells loaded together and fired one after another at one target"),
    CARPET_BOMBING("Carpet Bombing", Side.BUFF, "the front shells loaded together, a Normal between each two, and laid along the path with the middle one on the target"),
    AIR_STRIKE("Air Strike", Side.BUFF, "a Mortar's spell: a plane flies the line the player draws and drops shells drawn "
            + "as its {} draws them, from where the line starts on, its magazine untouched", MAGAZINE),
    RANGING("Ranging", Side.BUFF, "the Mortar's currency: every " + AirStrikeMechanic.SHELLS_PER_UNIT + " of its "
            + "shells that hurt an enemy earn one; a strike's shells and the shells its {} calls earn none", FLARE),
    NEST("Nest", Side.BUFF, "the missiles it holds ready: it loads one whenever it has room, so it is full at every "
            + "wave start, and with an enemy in range they launch one after another, each picking its own target"),
    SHADOW("Shadow", Side.BUFF, "magic damage that goes past {} and insulation; magic resist still holds",
            EffectKind.SHIELD),
    FROST_MISSILE("Frost", Side.BUFF, "the plain missile: it applies {} to the enemy it hits", EffectKind.FREEZE),
    RUBY("Ruby", Side.BUFF, "a missile that deals more damage, and whose {} also holds an enemy immune to it",
            EffectKind.FREEZE),
    SHADE("Shade", Side.BUFF, "a missile that deals {} damage and more of it, applies {} for as long as its {}",
            SHADOW, EffectKind.WITHERED, EffectKind.FREEZE),
    MOONSTONE("Moonstone", Side.BUFF, "a missile that deals more damage and applies {} of plain ice, with no power of "
            + "its own", EffectKind.FREEZE),
    RELEASE("Release", Side.BUFF, "as many missiles as the {} holds, at once, one at each enemy in range, soonest out "
            + "first, and round again while missiles are left", NEST),
    ALARM("Alarm", Side.BUFF, "an enemy is close to its exit: the {} loads faster", NEST),
    ICE_WAKE("Ice Wake", Side.BUFF, "while a {} the tower landed holds, every enemy walking close past the ice gains {}",
            EffectKind.FREEZE, EffectKind.CHILL),
    EAGLES("Eagles", Side.BUFF, "a {} Aerie's spell: once an enemy the tower may see stands near its exit, eagles fly "
            + "fast to the one nearest its exit, but a Boss, take it up and carry it back along its lane, {} and open "
            + "to every tower meanwhile; two Aeries never send them for one enemy", MOONSTONE, TraitTerm.AIRBORNE),
    ICE_SHOCKWAVE("Ice Shockwave", Side.BUFF, "a Bloodstone Aerie's spell: a ring grows slowly from the tower over the "
            + "whole board, and each enemy it passes takes magic damage, one {} and a {} that holds the immune and "
            + "passes a {}, with {} for as long", EffectKind.UNRAVELED, EffectKind.FREEZE, EffectKind.SHIELD,
            EffectKind.WITHERED),
    LIGHT("Light", Side.BUFF, "a Beacon's circle: every enemy in it gains {}, while inside and a moment after, and "
            + "the Beacon and every tower but another Beacon whose centre is in it takes less of the jam; lights that "
            + "overlap stack", EffectKind.REVEALED),
    LIT("Lit", Side.BUFF, "in a Beacon's {}: it takes less of the jam and the blinding enemies put on it", LIGHT),
    LIGHTFALL("Lightfall", Side.BUFF, "a Beacon's spell: its {} thrown anywhere for a few seconds; every tower in it "
            + "is {} and every enemy in it takes what the Beacon's own light gives, but its beam, its watch and its "
            + "lessons; as it lands, the jamming and blinding fields over the towers it lights are cut to the share "
            + "its light lets through", LIGHT, LIT),
    RADIANCE("Radiance", Side.BUFF, "the Beacon's currency: every " + LightfallMechanic.HITS_PER_UNIT + " hits that "
            + "land from the towers in its own light earn one, damage that ticks none; a tower lit only by the light it "
            + "threw earns it nothing"),
    AFTERGLOW("Afterglow", Side.BUFF, "an enemy that leaves the {} keeps its {} longer", LIGHT, EffectKind.REVEALED),
    SANCTUARY("Sanctuary", Side.BUFF, "no {} tower takes any of the jam or the blinding enemies put on it", LIT),
    SPOTLIGHT("Spotlight", Side.BUFF, "the lantern's beam holds one enemy in the light until it dies or leaves, then "
            + "picks again; the held enemy has {}, so every tower that picks one target turns to it",
            EffectKind.PRIORITY),
    JAMMED("Jammed", Side.DEBUFF, "an enemy nearby slows its attacks and shortens its range, or its blast makes the tower miss"),
    FLAME("Flame", Side.BUFF, "fuel a second the stream pours into the {} of each enemy in the cone", EffectKind.BURN),
    OIL("Oil", Side.BUFF, "the fuel every Scorcher starts on; it lights on a full tank, streams until the tank is empty or "
            + "no enemy it sees is left in range, and refills while it doesn't stream"),
    CORE("Core", Side.BUFF, "the middle of the cone's width, where its target always stands; it pours more"),
    DAEMONS_BLOOD("Daemon's Blood", Side.BUFF, "a captive daemon's blood for a fuel: a hot stream of {} that is slow to refill",
            EffectKind.SOULFIRE),
    DRAGONS_BREATH("Dragon's Breath", Side.BUFF, "a captive dragon's fire for a fuel: a weak stream that almost never stops"),
    YETIS_BREATH("Yeti's Breath", Side.BUFF, "a captive yeti's breath for a fuel: it feeds no pool, but pulses cold, "
            + "magic damage and {}; feeding no fire, its stream gives no hidden enemy away", EffectKind.CHILL),
    SCORCHED_EARTH("Scorched Earth", Side.BUFF, "the ground a breath lay on stays alight for a while and feeds {}",
            EffectKind.BURN),
    TORMENT("Torment", Side.BUFF, "each second of the stream, an enemy whose {} holds enough fuel gets {}",
            EffectKind.SOULFIRE, EffectKind.DAZED),
    TERROR("Terror", Side.BUFF, "each second of the stream, an enemy whose {} holds enough fuel gets {}; its armor and "
            + "plating add to the {} it takes", EffectKind.BURN, EffectKind.DAZED, EffectKind.BURN),
    COLD_SNAP("Cold Snap", Side.BUFF, "the cold pulses count toward a {}, with every other frost the enemy takes",
            EffectKind.FREEZE),
    STRAIN("Strain", Side.BUFF, "the Scorcher's currency: its captive strains at its chains as the stream pours out the "
            + "fuel drained from it"),
    UNCHAINED("Unchained", Side.BUFF, "a cast with the {} the stream earned: the captive breaks loose on the biggest "
            + "crowd the tower may see, anywhere on the board, its own reach too, and pours the tower's {}, with what "
            + "the tower's nodes put on an enemy but none of its stream's bands, and stops whom it reaches; the "
            + "daemon hunts from prey to prey, the dragon flies across the board, the yeti blows a storm that "
            + "ends in a freezing roar",
            STRAIN, FLAME),
    SOUL_HUNT("Soul Hunt", Side.BUFF, "{} with a daemon in the tank: it rides the enemy it is cast on and pours "
            + "into that one alone; each time its prey is killed it grows fiercer and leaps to the nearest enemy",
            UNCHAINED),
    DRAGON_FLIGHT("Dragon's Flight", Side.BUFF, "{} with a dragon in the tank: it flies across the whole board through "
            + "the tower, the way it is cast, and pours into each enemy near its line once", UNCHAINED),
    WHITEOUT("Whiteout", Side.BUFF, "{} with a yeti in the tank: a storm grows where it is cast, its gusts cold on "
            + "everyone inside, and ends in a roar that gives everyone still in it {}", UNCHAINED, EffectKind.FREEZE),
    SUNDIAL("Sundial", Side.BUFF, "the stone's shadow, turning around it all the time, past the field; every enemy it "
            + "passes, hidden ones too, takes a hit it cannot dodge, and one stack of {} a turn from every stone together",
            EffectKind.TOLL),
    MOON_SHADOW("Moon Shadow", Side.BUFF, "a second shadow turns opposite the {} and hits as it does, with far more {} "
            + "for an enemy under {}", SUNDIAL, EffectKind.TOLL, EffectKind.REVEALED),
    KNELL("Knell", Side.BUFF, "every few seconds the stone rings, and its rune strikes every enemy in the field"),
    YESTERDAY("Yesterday", Side.BUFF, "every few turns the {} runs backward: each enemy its shadow passes, but a Boss, is "
            + "put back along its lane, farther the more {} it carries", SUNDIAL, EffectKind.TOLL),
    MENHIR("Menhir", Side.BUFF, "an Obelisk's spell: a stone dropped on a path cell that no enemy walks into while it "
            + "stands; the crowd waiting behind it gains {}, and a Boss waiting there soon breaks it", EffectKind.TOLL),
    TITHE("Tithe", Side.BUFF, "the Obelisk's currency: every " + MenhirMechanic.TOLLS_PER_UNIT + " {} the enemies in its "
            + "field gain earn one; the {} a stone gives, or its stone's own crowd gains, earns none",
            EffectKind.TOLL, EffectKind.TOLL),
    FRAILTY("Frailty", Side.BUFF, "each stack of {} makes the enemy take more damage from every source", EffectKind.TOLL),
    KINSHIP("Kinship", Side.BUFF, "towers in a Beacon's {}, the Beacon too, learn faster for every other kind of tower "
            + "in the same light, the Beacon counted", LIGHT),
    MENTOR("Mentor", Side.BUFF, "the tower in the light that has learned least learns twice as fast"),
    BREAKTHROUGH("Breakthrough", Side.BUFF, "a tower in the light opening a tier teaches every other tower in it a little"),
    DAYLIGHT("Daylight", Side.BUFF, "an enemy in the light gives its allies no aura: no shroud, command, mending, ward "
            + "or jam reaches out of it"),
    PRISM("Prism", Side.BUFF, "the light carries the mark of every kind of tower it lights: every enemy inside holds "
            + "that tower's debuff, which fades by its own rule once it leaves"),
    WATCHMAN("Watchman", Side.BUFF, "the light also rests on one {} tower whose shots an enemy can dodge and that has "
            + "an enemy that hides in its range, the one that reaches furthest: every enemy in that tower's range gains "
            + "{}; the light stays on it while an enemy that hides stands there", LIT, EffectKind.REVEALED),
    SHATTER("Shatter", Side.BUFF, "as a {} the tower landed ends, the ice bursts on the enemies around it",
            EffectKind.FREEZE),
    ARC("Arc", Side.BUFF, "lightning a primed stone carries from where it lands, jumping from enemy to enemy as magic"),
    SPARK("Spark", Side.BUFF, "the Stormcaller's currency: its stones earn it by the damage they deal, its passive by the damage its discharges deal, as their spark lands at the tower; all of it goes into each of its abilities at once"),
    SOUL("Soul", Side.BUFF, "the Hexer's currency: its stones earn it by the damage they deal, its passive by the damage its bursts deal, as their soul lands at the tower; all of it goes into each of its abilities at once"),
    HEX("Hex", Side.BUFF, "a curse a Hexer casts with its {}; each kind does its own thing", SOUL),
    STATIC("Static", Side.BUFF, "every enemy its stones or their lightning damage carries a stack, one per Stormcaller unless a node lets each hit add more; badly hurt, the enemy discharges into itself for each stack, and every hit of that Stormcaller's after that discharges at once; what it deals flies home to each Stormcaller that tagged it as {}", SPARK),
    SOULBRAND("Soulbrand", Side.BUFF, "every enemy its stones damage carries a stack, one per Hexer unless a node lets each hit add more; when it dies it bursts for each stack, and what the burst deals flies home to each Hexer that tagged it as {}", SOUL),
    SHOCKWAVE("Shockwave", Side.BUFF, "a discharge into every enemy in range, as magic"),
    THUNDERSTRIKE("Thunderstrike", Side.BUFF, "lightning onto the healthiest enemy in range, as magic"),
    STORM_CLOUD("Storm Cloud", Side.BUFF, "a cloud that follows an enemy and strikes the healthiest enemy under it again and again, as magic, leaving {}", STATIC),
    TRUE_DAMAGE("True Damage", Side.BUFF, "damage that no reduction changes: neither armor, magic resist, plating or insulation nor anything that makes the enemy take more or less damage; it keeps its type, which a {} and every count by type go by", EffectKind.SHIELD);

    private final String title;
    private final Side side;
    private final String sentence;
    private final List<Term> mentions;

    TowerTerm(String title, Side side, String sentence, Term... mentions) {
        this.title = title;
        this.side = side;
        this.sentence = sentence;
        this.mentions = List.of(mentions);
    }

    @Override
    public String key() {
        return "tower." + this.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String title() {
        return this.title;
    }

    @Override
    public TermText describe() {
        return TermText.format(this.sentence, this.mentions.toArray(Term[]::new));
    }

    /** Whether it helps the tower that carries it or hurts it. */
    public Side side() {
        return this.side;
    }
}
