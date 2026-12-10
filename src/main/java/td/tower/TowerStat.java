package td.tower;

import td.damage.AttackProfile;
import td.effect.EffectKind;
import td.stat.StatDirection;
import td.stat.StatGroup;
import td.stat.StatKey;
import td.stat.StatModifier;
import td.stat.StatTerm;
import td.stat.StatUnit;
import td.stat.StatWording;
import td.term.TermText;

import java.util.Locale;

/**
 * One number on a tower's stat sheet: its default, its clamp, how the player reads it and when its row shows.
 * Constants are in sheet order within each group.
 */
public enum TowerStat implements StatKey, StatTerm {

    RANGE(0f, 0.5f, Float.MAX_VALUE, StatUnit.CELLS, "Range", "Range", StatDirection.HIGHER, StatGroup.REACH,
            Shows.IN_CORE_ROW, true),
    MINIMUM_RANGE(0f, 0f, Float.MAX_VALUE, StatUnit.CELLS, "Min range", "Minimum range", StatDirection.LOWER,
            StatGroup.REACH, Shows.OFF_DEFAULT, false),
    AREA_RADIUS(0f, 0f, Float.MAX_VALUE, StatUnit.CELLS, "Blast radius", "Blast radius", StatDirection.HIGHER,
            StatGroup.REACH, Shows.OFF_DEFAULT, false),
    BLAST_EDGE(0f, 0f, Float.MAX_VALUE, StatUnit.CELLS, "Blast edge", "Blast edge", StatDirection.HIGHER,
            StatGroup.REACH, Shows.OFF_DEFAULT, false),
    /** Cells a Heavy shell's core and edge each reach past the blast's own. */
    HEAVY_BLAST(0f, 0f, Float.MAX_VALUE, StatUnit.CELLS, "Heavy blast", "Heavy blast", StatDirection.HIGHER,
            StatGroup.REACH, Shows.OFF_DEFAULT, false),
    /** The cone's full width. */
    CONE_WIDTH(0f, 0f, (float) (2 * Math.PI), StatUnit.DEGREES, "Cone width", "Cone width", StatDirection.NEUTRAL,
            StatGroup.REACH, Shows.OFF_DEFAULT, false),
    /** In hundredths of a point, like health. */
    DAMAGE(0f, 0f, Float.MAX_VALUE, StatUnit.DAMAGE_PER_HIT, "Damage", "Damage", StatDirection.HIGHER,
            StatGroup.DAMAGE, Shows.IN_CORE_ROW, true),
    /** Attacks per second are the base rate times {@code 1 + attack speed}. */
    ATTACK_SPEED(0f, -0.75f, 9f, StatUnit.SIGNED_PERCENT, "Fire rate", "Fire rate", StatDirection.HIGHER,
            StatGroup.DAMAGE, Shows.IN_CORE_ROW, true),
    /** How long loading a Normal shell or a Flare takes, as a share of the reload. */
    NORMAL_LOAD(1f, 0.1f, Float.MAX_VALUE, StatUnit.PERCENT, "Normal load", "Normal load time", StatDirection.LOWER,
            StatGroup.DAMAGE, Shows.OFF_DEFAULT, false),
    /**
     * How long loading a Normal shell or a Flare right after one takes, as a share of its Normal load time; at its
     * default a chain loads as any other Normal.
     */
    CHAIN_LOAD(1f, 0.1f, Float.MAX_VALUE, StatUnit.PERCENT, "Chain load", "Chain load time", StatDirection.LOWER,
            StatGroup.DAMAGE, Shows.OFF_DEFAULT, false),
    /** How long loading a Payload shell takes, as a share of the reload. */
    PAYLOAD_LOAD(1f, 0.1f, Float.MAX_VALUE, StatUnit.PERCENT, "Payload load", "Payload load time", StatDirection.LOWER,
            StatGroup.DAMAGE, Shows.OFF_DEFAULT, false),
    /** How long loading a Heavy shell takes, as a share of the reload. */
    HEAVY_LOAD(1f, 0.1f, Float.MAX_VALUE, StatUnit.PERCENT, "Heavy load", "Heavy load time", StatDirection.LOWER,
            StatGroup.DAMAGE, Shows.OFF_DEFAULT, false),
    /** How long loading a Nuke takes, as a share of the reload. */
    NUKE_LOAD(1f, 0.1f, Float.MAX_VALUE, StatUnit.PERCENT, "Nuke load", "Nuke load time", StatDirection.LOWER,
            StatGroup.DAMAGE, Shows.OFF_DEFAULT, false),
    /** What a Normal shell deals past the tower's damage, in hundredths of a point. */
    NORMAL_DAMAGE(0f, 0f, Float.MAX_VALUE, StatUnit.DAMAGE_PER_HIT, "Normal dmg", "Normal damage",
            StatDirection.HIGHER, StatGroup.DAMAGE, Shows.OFF_DEFAULT, false),
    /** What a Heavy shell deals past the tower's damage, in hundredths of a point. */
    HEAVY_DAMAGE(0f, 0f, Float.MAX_VALUE, StatUnit.DAMAGE_PER_HIT, "Heavy dmg", "Heavy damage",
            StatDirection.HIGHER, StatGroup.DAMAGE, Shows.OFF_DEFAULT, false),
    /** What a second missile kind deals past the tower's damage, in hundredths of a point. */
    SECOND_MISSILE_DAMAGE(0f, 0f, Float.MAX_VALUE, StatUnit.DAMAGE_PER_HIT, "Missile dmg", "Second missile damage",
            StatDirection.HIGHER, StatGroup.DAMAGE, Shows.OFF_DEFAULT, false),
    /** What a Shatter deals each enemy it reaches, in hundredths of a point. */
    SHATTER_DAMAGE(0f, 0f, Float.MAX_VALUE, StatUnit.DAMAGE_PER_HIT, "Shatter dmg", "Shatter damage",
            StatDirection.HIGHER, StatGroup.DAMAGE, Shows.OFF_DEFAULT, false),
    OIL_TANK(0f, 0f, Float.MAX_VALUE, StatUnit.POINTS, "Oil tank", "Oil tank", StatDirection.HIGHER, StatGroup.DAMAGE,
            Shows.OFF_DEFAULT, false),
    /** Oil a second, while it streams. */
    OIL_USE(0f, 1f, Float.MAX_VALUE, StatUnit.PER_SECOND, "Oil use", "Oil use", StatDirection.LOWER, StatGroup.DAMAGE,
            Shows.OFF_DEFAULT, false),
    /** Oil a second while it doesn't stream, before attack speed. */
    OIL_REFILL(0f, 0f, Float.MAX_VALUE, StatUnit.PER_SECOND, "Oil refill", "Oil refill", StatDirection.HIGHER,
            StatGroup.DAMAGE, Shows.OFF_DEFAULT, false),
    CRIT_CHANCE(0f, 0f, 1f, StatUnit.PERCENT, "Crit chance", "Crit chance", StatDirection.HIGHER, StatGroup.CRIT,
            Shows.OFF_DEFAULT, true),
    CRIT_MULTIPLIER(AttackProfile.DEFAULT_CRIT_MULTIPLIER, 1f, Float.MAX_VALUE, StatUnit.MULTIPLE, "Crit dmg",
            "Crit damage", StatDirection.HIGHER, StatGroup.CRIT, Shows.WHILE_IT_CRITS, true),
    AIM_STACKS(0f, 0f, Float.MAX_VALUE, StatUnit.STACKS, "Steady Aim", "Steady Aim stacks", StatDirection.HIGHER,
            StatGroup.CRIT, Shows.OFF_DEFAULT, false),
    AIM_STACKS_PER_SHOT(0f, 0f, Float.MAX_VALUE, StatUnit.STACKS, "Aim a shot", "Steady Aim stacks a shot",
            StatDirection.HIGHER, StatGroup.CRIT, Shows.OFF_DEFAULT, false),
    ARMOR_PENETRATION(0f, 0f, 1f, StatUnit.PERCENT, "Armor pen", "Armor penetration", StatDirection.HIGHER,
            StatGroup.CRIT, Shows.OFF_DEFAULT, true),
    ARMOR_PENETRATION_FLAT(0f, 0f, Float.MAX_VALUE, StatUnit.POINTS, "Armor ignored", "Armor ignored",
            StatDirection.HIGHER, StatGroup.CRIT, Shows.OFF_DEFAULT, true),
    MAGIC_PENETRATION(0f, 0f, 1f, StatUnit.PERCENT, "Magic pen", "Magic penetration", StatDirection.HIGHER,
            StatGroup.CRIT, Shows.OFF_DEFAULT, true),
    MAGIC_PENETRATION_FLAT(0f, 0f, Float.MAX_VALUE, StatUnit.POINTS, "Magic ignored", "Magic resist ignored",
            StatDirection.HIGHER, StatGroup.CRIT, Shows.OFF_DEFAULT, true),
    FLAT_PENETRATION(0f, 0f, 1f, StatUnit.PERCENT, "Flat pen", "Flat penetration", StatDirection.HIGHER,
            StatGroup.CRIT, Shows.OFF_DEFAULT, true),
    /** Agility points an aimed hit ignores. */
    ACCURACY(0f, 0f, Float.MAX_VALUE, StatUnit.POINTS, "Accuracy", "Accuracy", StatDirection.HIGHER, StatGroup.CRIT,
            Shows.OFF_DEFAULT, true),
    BUFF_DURATION(1f, 0f, Float.MAX_VALUE, StatUnit.PERCENT, "Buff time", "Buff duration", StatDirection.HIGHER,
            StatGroup.EFFECTS, Shows.OFF_DEFAULT, true),
    FREEZE_DURATION(0f, 0f, Float.MAX_VALUE, StatUnit.TICKS, "Freeze time", "Freeze duration", StatDirection.HIGHER,
            StatGroup.EFFECTS, Shows.OFF_DEFAULT, false),
    TOLL_PACE(0f, 1f, Float.MAX_VALUE, StatUnit.TICKS, "Toll pace", "Toll pace", StatDirection.LOWER,
            StatGroup.EFFECTS, Shows.OFF_DEFAULT, false),
    /** The share of its speed the field takes from an enemy that holds no Toll. */
    DRAG(0f, 0f, 1f, StatUnit.PERCENT, "Drag", "Drag", StatDirection.HIGHER,
            StatGroup.EFFECTS, Shows.OFF_DEFAULT, false),
    DRAG_PER_TOLL(0f, 0f, 1f, StatUnit.PERCENT, "Drag/Toll", "Drag per Toll", StatDirection.HIGHER,
            StatGroup.EFFECTS, Shows.OFF_DEFAULT, false),
    REVEAL_TIME(0f, 0f, Float.MAX_VALUE, StatUnit.TICKS, "Reveal time", "Reveal time", StatDirection.HIGHER,
            StatGroup.EFFECTS, Shows.OFF_DEFAULT, false),
    /**
     * How fast its shots fly, in cells a second, so it holds at any board scale: a shot turns it into pixels a tick
     * only through {@link TowerSite#pixelsPerTick}.
     */
    PROJECTILE_SPEED(0f, 0.1f, Float.MAX_VALUE, StatUnit.CELLS_PER_SECOND, "Proj speed", "Projectile speed",
            StatDirection.HIGHER, StatGroup.DELIVERY, Shows.IN_CORE_ROW, false),
    PROJECTILE_SIZE(1f, 0.1f, Float.MAX_VALUE, StatUnit.PERCENT, "Proj size", "Projectile size",
            StatDirection.NEUTRAL, StatGroup.DELIVERY, Shows.IN_CORE_ROW, false),
    NEST_CAPACITY(0f, 0f, Float.MAX_VALUE, StatUnit.MISSILES, "Nest", "Nest capacity", StatDirection.HIGHER,
            StatGroup.DELIVERY, Shows.OFF_DEFAULT, false),
    /** How far round itself a missile in flight looks for a new enemy. */
    HUNT_RADIUS(0f, 0f, Float.MAX_VALUE, StatUnit.CELLS, "Hunt", "Hunt radius", StatDirection.HIGHER,
            StatGroup.DELIVERY, Shows.OFF_DEFAULT, false),
    BOUNTY(0f, 0f, Float.MAX_VALUE, StatUnit.SIGNED_PERCENT, "Bounty bonus", "Bounty bonus", StatDirection.HIGHER,
            StatGroup.ECONOMY, Shows.OFF_DEFAULT, true),
    /** The share of an enemy's disruption that reaches the tower. */
    DISRUPTION_TAKEN(1f, 0f, 1f, StatUnit.PERCENT, "Jam taken", "Jam taken", StatDirection.LOWER,
            StatGroup.ECONOMY, Shows.OFF_DEFAULT, true);

    /** No tower stat is read in pixels, so its words never need the board's cell size. */
    private static final StatWording BOARDLESS = new StatWording(Float.NaN);

    private final float defaultBase;
    private final float min;
    private final float max;
    private final StatUnit unit;
    private final String shortName;
    private final String title;
    private final StatDirection direction;
    private final StatGroup group;
    private final Shows shows;
    private final boolean universal;

    TowerStat(float defaultBase, float min, float max, StatUnit unit, String shortName, String title,
              StatDirection direction, StatGroup group, Shows shows, boolean universal) {
        this.defaultBase = defaultBase;
        this.min = min;
        this.max = max;
        this.unit = unit;
        this.shortName = shortName;
        this.title = title;
        this.direction = direction;
        this.group = group;
        this.shows = shows;
        this.universal = universal;
    }

    @Override
    public float defaultBase() {
        return this.defaultBase;
    }

    @Override
    public float clamp(float value) {
        return Math.max(this.min, Math.min(this.max, value));
    }

    /** Whether every tower has this stat, so an aura or a status may change it on any tower. */
    public boolean universal() {
        return this.universal;
    }

    /** What {@code modifier} does to this stat, by its kind: {@code "+0.5 cells"}, {@code "+25%"}, {@code "x0.7"}. */
    public String change(StatModifier modifier) {
        return BOARDLESS.change(this, modifier);
    }

    /** The stat named, then what {@code modifier} does to it: "Fire rate +25%". */
    public TermText changeText(StatModifier modifier) {
        return TermText.of(this).plus(" " + this.change(modifier));
    }

    /** When its own row shows on a tower's sheet. */
    public Shows shows() {
        return this.shows;
    }

    @Override
    public String key() {
        return "towerstat." + this.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String title() {
        return this.title;
    }

    @Override
    public String shortName() {
        return this.shortName;
    }

    @Override
    public StatUnit unit() {
        return this.unit;
    }

    @Override
    public StatDirection direction() {
        return this.direction;
    }

    @Override
    public StatGroup group() {
        return this.group;
    }

    @Override
    public TermText describe() {
        return switch (this) {
            case RANGE -> TermText.of("how far from its centre it reaches");
            case MINIMUM_RANGE -> TermText.of("enemies closer than this can't be aimed at");
            case AREA_RADIUS -> TermText.of("how far a blast reaches from where a shot lands at full damage");
            case BLAST_EDGE -> TermText.of("how far its weaker edge reaches from where a shot lands");
            case HEAVY_BLAST -> TermText.format("how much wider a {} blasts, core and edge alike", TowerTerm.HEAVY_SHELL);
            case CONE_WIDTH -> TermText.of("how wide its cone of fire is");
            case DAMAGE -> TermText.of("what one hit deals, before the target's defences");
            case ATTACK_SPEED -> TermText.of("how often it attacks");
            case NORMAL_LOAD -> TermText.format("how long loading a Normal shell or a {} takes, as a share of the reload",
                    TowerTerm.FLARE);
            case CHAIN_LOAD -> TermText.format(
                    "how long loading a Normal shell or a {} right after one takes, as a share of its Normal load time",
                    TowerTerm.FLARE);
            case PAYLOAD_LOAD -> TermText.format("how long loading a {} shell takes, as a share of the reload",
                    TowerTerm.PAYLOAD);
            case HEAVY_LOAD -> TermText.format("how long loading a {} takes, as a share of the reload",
                    TowerTerm.HEAVY_SHELL);
            case NUKE_LOAD -> TermText.format("how long loading a {} takes, as a share of the reload",
                    TowerTerm.NUKE_SHELL);
            case OIL_TANK -> TermText.format("how much {} it holds; it lights on a full tank", TowerTerm.OIL);
            case OIL_USE -> TermText.format("the {} its stream uses each second", TowerTerm.OIL);
            case OIL_REFILL -> TermText.format("the {} its tank takes in each second while it doesn't stream",
                    TowerTerm.OIL);
            case NORMAL_DAMAGE -> TermText.format("what a Normal shell or a {} deals past the Mortar's damage",
                    TowerTerm.FLARE);
            case HEAVY_DAMAGE -> TermText.format("what a {} deals past the Mortar's damage", TowerTerm.HEAVY_SHELL);
            case SECOND_MISSILE_DAMAGE -> TermText.format("what a {} or {} missile deals past the Aerie's damage",
                    TowerTerm.RUBY, TowerTerm.SHADE);
            case SHATTER_DAMAGE -> TermText.format("the magic damage a {} deals each enemy it reaches, whatever the "
                    + "missile dealt", TowerTerm.SHATTER);
            case CRIT_CHANCE -> TermText.of("the chance a hit crits");
            case CRIT_MULTIPLIER -> TermText.of("what a crit deals, as a share of a normal hit");
            case AIM_STACKS -> TermText.format("how many stacks of {} it can hold", TowerTerm.STEADY_AIM);
            case AIM_STACKS_PER_SHOT -> TermText.format("how many stacks of {} each shot adds", TowerTerm.STEADY_AIM);
            case ARMOR_PENETRATION -> TermText.of("the share of armor its hits ignore");
            case ARMOR_PENETRATION_FLAT -> TermText.of("points of armor its hits ignore, after the share");
            case MAGIC_PENETRATION -> TermText.of("the share of magic resist its hits ignore");
            case MAGIC_PENETRATION_FLAT -> TermText.of("points of magic resist its hits ignore, after the share");
            case FLAT_PENETRATION -> TermText.of("the share of plating and insulation its hits ignore");
            case ACCURACY -> TermText.of("points of agility its aimed hits ignore");
            case BUFF_DURATION -> TermText.of("how long its own timed buffs last, as a share of the usual");
            case FREEZE_DURATION -> TermText.format("how long a {} it causes lasts", EffectKind.FREEZE);
            case TOLL_PACE -> TermText.format("how long an enemy inside takes to build a stack of {}", EffectKind.TOLL);
            case DRAG -> TermText.format("the {} its field puts on every enemy inside", EffectKind.DRAGGED);
            case DRAG_PER_TOLL -> TermText.format("how much deeper its {} grows for each stack of {}", EffectKind.DRAGGED,
                    EffectKind.TOLL);
            case REVEAL_TIME -> TermText.format("how long an enemy keeps the {} its light gives once it leaves",
                    EffectKind.REVEALED);
            case PROJECTILE_SPEED -> TermText.of("how fast its shots fly");
            case PROJECTILE_SIZE -> TermText.of("how big its shots are, as a share of the usual");
            case NEST_CAPACITY -> TermText.of("how many missiles it can store");
            case HUNT_RADIUS -> TermText.of("how far round itself a missile in flight looks for a new enemy before it "
                    + "flies home");
            case BOUNTY -> TermText.of("extra cash for each kill it makes");
            case DISRUPTION_TAKEN -> TermText.format("the share of {} it takes from enemies",
                    TowerTerm.JAMMED);
        };
    }

    /** When a stat's own row shows on a tower's sheet. */
    public enum Shows {
        /** Never as its own row: a core row the tower builds shows it. */
        IN_CORE_ROW,
        /** When its base or current value is off its default. */
        OFF_DEFAULT,
        /** Also at its default while the tower can crit. */
        WHILE_IT_CRITS
    }
}
