package td.tower.mortar;

import td.damage.DamageType;
import td.damage.DamageUnits;
import td.effect.EffectKind;
import td.projectile.ShellLook;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerStat;
import td.tower.TowerStats;
import td.tower.TowerTerm;
import td.util.TickRate;
import td.zone.Zone;
import td.zone.ZoneKind;
import td.zone.ZonePulse;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * One kind of shell in the Mortar's magazine, one row each: how it looks, loads and is named, how hard and how wide it
 * hits against a Normal shell, how fast it flies, the ground it leaves where it lands and what that applies. Every kind
 * hits for the Mortar's damage plus a stat's points (a Normal's and a Heavy's own) or none, so whatever raises the
 * Mortar's damage raises every kind alike. A payload is its row here and its ground's {@link ZoneKind} row.
 */
public enum ShellKind {
    /** What it deals past the Mortar's damage is its Normal damage, a stat. */
    NORMAL(ShellLook.NORMAL, TowerStat.NORMAL_LOAD, Optional.empty(), DamageType.PHYSICAL,
            Optional.of(TowerStat.NORMAL_DAMAGE), 1f, Blast.NORMAL, 1f, Optional.empty(), Set.of()),
    /** What it deals past the Mortar's damage is its Heavy damage, a stat, and its blast widens by its Heavy blast. */
    HEAVY(ShellLook.HEAVY, TowerStat.HEAVY_LOAD, Optional.of(TowerTerm.HEAVY_SHELL), DamageType.PHYSICAL,
            Optional.of(TowerStat.HEAVY_DAMAGE), 1f, Blast.NORMAL.widenedBy(TowerStat.HEAVY_BLAST), 0.75f,
            Optional.empty(), Set.of()),
    /**
     * Two Heavies fused: a harder hit than a Heavy, a blast of its own, fallout over most of it, and a flash that gives
     * every enemy on the board Radiation.
     */
    NUKE(ShellLook.NUKE, TowerStat.NUKE_LOAD, Optional.of(TowerTerm.NUKE_SHELL), DamageType.PHYSICAL,
            Optional.of(TowerStat.HEAVY_DAMAGE), ShellKind.NUKE_HEAVIES, Blast.of(1.6f, 1.6f, 0.75f), 0.75f,
            Optional.of(Ground.ofBlast(ZoneKind.FALLOUT, "fallout", 0.8f, 140, 0f)),
            Set.of(EffectKind.DEAD_ZONE, EffectKind.SICKENED, EffectKind.IRRADIATED)),
    /** A payload deals magic: its blast burns, and the ground where it lands too. */
    NAPALM(ShellLook.NAPALM, TowerStat.PAYLOAD_LOAD, Optional.of(TowerTerm.NAPALM_SHELL), DamageType.MAGIC,
            Optional.empty(), 1f, Blast.NORMAL, 1.25f,
            Optional.of(Ground.fixed(ZoneKind.BURNING_GROUND, "flames", 1f, 60, 26f)), Set.of(EffectKind.BURN)),
    TAR(ShellLook.TAR, TowerStat.PAYLOAD_LOAD, Optional.of(TowerTerm.TAR_SHELL), DamageType.MAGIC,
            Optional.empty(), 1f, Blast.NORMAL, 1.25f,
            Optional.of(Ground.fixed(ZoneKind.TAR, "tar", 1.2f, 60, 22f).withSlow(0.4f, 1f)),
            Set.of(EffectKind.TARRED, EffectKind.POISON, EffectKind.WITHERED)),
    CRYO(ShellLook.CRYO, TowerStat.PAYLOAD_LOAD, Optional.of(TowerTerm.CRYO_SHELL), DamageType.MAGIC,
            Optional.empty(), 1f, Blast.NORMAL, 1.25f,
            Optional.of(Ground.fixed(ZoneKind.FROST_GROUND, "frost", 1.6f, 100, 6f).withSlow(0.4f, 2f)
                    .withFreeze(4, 1.5f).withFrozenTimes(3f)),
            Set.of(EffectKind.CHILL, EffectKind.FREEZE)),
    /** A Normal shell in all but the flare it leaves, which burns until the wave is over. */
    FLARE(ShellLook.FLARE, TowerStat.NORMAL_LOAD, Optional.of(TowerTerm.FLARE), DamageType.PHYSICAL,
            Optional.of(TowerStat.NORMAL_DAMAGE), 1f, Blast.NORMAL, 1f,
            Optional.of(Ground.fixed(ZoneKind.FLARE, "a flare", 1.5f, Zone.UNTIL_WAVE_END, 0f)),
            Set.of(EffectKind.REVEALED));

    /** How many Heavies' damage a Nuke deals: less than the two it is made of. */
    public static final float NUKE_HEAVIES = 1.7f;

    /** The magic damage a second of the Radiation a Nuke's flash gives, as it starts. */
    public static final float RADIATION_POINTS_PER_SECOND = 50f;
    /** How long that Radiation takes to fall to half. */
    public static final int RADIATION_HALF_LIFE_TICKS = Math.round(2 * TickRate.TICKS_PER_SECOND);

    private final ShellLook look;
    private final TowerStat loadStat;
    private final Optional<TowerTerm> term;
    private final DamageType damageType;
    private final Optional<TowerStat> bonus;
    private final float times;
    private final Blast blast;
    private final float speedFactor;
    private final Optional<Ground> ground;
    private final Set<EffectKind> applies;

    /**
     * @param loadStat the stat that says how long loading it takes
     * @param term     the term that names it; none for a Normal
     * @param bonus    the stat whose points it deals past the Mortar's damage; none for a payload, which deals none
     * @param times    how many times that sum it deals
     * @param applies  the effects its blast and ground put on enemies, past the Crack every shell leaves
     */
    ShellKind(ShellLook look, TowerStat loadStat, Optional<TowerTerm> term, DamageType damageType,
            Optional<TowerStat> bonus, float times, Blast blast, float speedFactor, Optional<Ground> ground,
            Set<EffectKind> applies) {
        this.look = look;
        this.loadStat = loadStat;
        this.term = term;
        this.damageType = damageType;
        this.bonus = bonus;
        this.times = times;
        this.blast = blast;
        this.speedFactor = speedFactor;
        this.ground = ground;
        this.applies = applies;
    }

    public ShellLook look() {
        return this.look;
    }

    public DamageType damageType() {
        return this.damageType;
    }

    /** How its blast differs from a Normal shell's. */
    public Blast blast() {
        return this.blast;
    }

    /** How fast it flies, as a share of a Normal shell's speed. */
    public float speedFactor() {
        return this.speedFactor;
    }

    public Optional<Ground> ground() {
        return this.ground;
    }

    /** Whether it flashes as it lands, giving every enemy on the board Radiation: a Nuke. */
    public boolean irradiatesTheBoard() {
        return this == NUKE;
    }

    /** Whether the ground bursts again after it lands, with Aftershock: a light shell, a Normal or a Flare. */
    public boolean shakesTheGround() {
        return this.isLight();
    }

    /** Whether, landing, it calls shells onto itself with Fire for Effect: a Flare, the mark it leaves. */
    public boolean callsFire() {
        return this == FLARE;
    }

    /** What its flash gives every enemy on the board, said after "its flash gives every enemy on the board". */
    public TermText flashText() {
        return TermText.of(EffectKind.IRRADIATED).plus(" of " + TermNumbers.number(RADIATION_POINTS_PER_SECOND)
                + " magic damage a second, halving every "
                + TermNumbers.seconds(RADIATION_HALF_LIFE_TICKS / TickRate.TICKS_PER_SECOND));
    }

    /** The stat that says how long loading it takes: a Flare loads as a Normal, Napalm, Tar and Cryo as Payloads. */
    public TowerStat loadStat() {
        return this.loadStat;
    }

    /** A shell that loads as a Normal, a Normal or a Flare: it chains when loaded right after another. */
    public boolean isLight() {
        return this.loadStat == TowerStat.NORMAL_LOAD;
    }

    /** A shell that loads as a Payload, Napalm, Tar or Cryo: the kinds a Payload node adds. */
    public boolean isPayload() {
        return this.loadStat == TowerStat.PAYLOAD_LOAD;
    }

    /**
     * What it deals, in hundredths of a point, for a Mortar at {@code stats}: the Mortar's damage and its bonus stat's
     * points, so many times; a Normal's and a Flare's bonus is the Mortar's Normal damage, a Heavy's its Heavy damage, a
     * Nuke's {@link #NUKE_HEAVIES} Heavies'.
     */
    public int damage(TowerStats stats) {
        return Math.round(this.times * (stats.damage() + this.bonus.map(stats::value).orElse(0f)));
    }

    /** What it hits for, said after "each deals": "the Mortar's damage", "the Mortar's damage as magic". */
    public String damageText() {
        return "the Mortar's damage" + (this.damageType == DamageType.MAGIC ? " as magic" : "")
                + (this.isPayload() ? " (no Normal bonus)" : "");
    }

    /** Its name as the player reads it: "Normal", or its term. */
    public TermText mention() {
        return this.term().map(TermText::of).orElse(TermText.of(this.title()));
    }

    /** Its name, plain: "Normal", or its term's title. */
    public String title() {
        return this.term().map(TowerTerm::title).orElse("Normal");
    }

    /** The term that names it; a Normal shell has none. */
    public Optional<TowerTerm> term() {
        return this.term;
    }

    /** The effects its blast and ground put on enemies, past the Crack every shell leaves. */
    public Set<EffectKind> applies() {
        return this.applies;
    }

    /**
     * Where it lands, said after "each": "leaves tar ... wide for ... that, every ..., adds ... to Poison and slows by
     * ... (Tar) for ..., holding Wither on whatever stands in it".
     */
    public TermText groundText() {
        Ground left = this.ground.orElseThrow(() -> new IllegalStateException(this + " leaves no ground"));
        String extent = left.blastShare() > 0f ? "over " + TermNumbers.percent(left.blastShare()) + " of its blast"
                : TermNumbers.cells(left.radiusCells()) + " wide";
        String lasting = left.lastsTheWave() ? "that lasts until the wave ends" : "for " + seconds(left);
        TermText text = TermText.of("leaves " + left.noun() + " " + extent + " " + lasting).plus(pulseText(left));
        return left.kind().marks().map(mark -> text.plus(", holding ").plus(mark).plus(" on whatever stands in it"))
                .orElse(text);
    }

    private static String seconds(Ground ground) {
        return seconds(ground.lifetimeTicks());
    }

    private static String seconds(int ticks) {
        return TermNumbers.seconds(ticks / TickRate.TICKS_PER_SECOND);
    }

    /** What each pulse of {@code ground} does, from " that, every 0.5 s, " on; empty for one that does nothing. */
    private static TermText pulseText(Ground ground) {
        ZonePulse pulse = ground.pulse();
        List<TermText> parts = new ArrayList<>();
        String points = TermNumbers.number(DamageUnits.inPoints(pulse.strength()));
        if (pulse.strength() > 0) {
            ground.kind().fuels().ifPresent(pool -> parts.add(TermText.of("adds " + points + " to ").plus(pool)));
            if (ground.kind().hitsDirectly()) {
                parts.add(TermText.of("deals " + points + " magic damage"));
            }
        }
        if (pulse.slow().slows()) {
            ground.kind().slows().ifPresent(by -> parts.add(TermText.of("slows by "
                    + TermNumbers.percent(pulse.slow().strength()) + " (").plus(by).plus(") for "
                    + seconds(pulse.slow().holdTicks()))));
        }
        if (parts.isEmpty()) {
            return TermText.empty();
        }
        TermText text = TermText.of(" that, every " + seconds(ZonePulse.PULSE_TICKS) + ", ");
        for (int i = 0; i < parts.size(); i++) {
            text = text.plus(i == 0 ? "" : i == parts.size() - 1 ? " and " : ", ").plus(parts.get(i));
        }
        if (pulse.frozenTimes() != 1f && pulse.strength() > 0) {
            text = text.plus(", " + TermNumbers.number(pulse.frozenTimes()) + " times as much on an enemy under ")
                    .plus(EffectKind.FREEZE);
        }
        ZonePulse.Freeze freeze = pulse.freeze();
        return freeze.freezes() ? text.plus("; every " + ordinal(freeze.pulses())
                + " pulse of frost an enemy takes from any ground while it has no ").plus(EffectKind.FREEZE)
                .plus(" gives it ").plus(EffectKind.FREEZE).plus(" for " + seconds(freeze.ticks())) : text;
    }

    /** "4th", for every so many pulses. */
    private static String ordinal(int n) {
        String suffix = n % 100 >= 11 && n % 100 <= 13 ? "th" : switch (n % 10) {
            case 1 -> "st";
            case 2 -> "nd";
            case 3 -> "rd";
            default -> "th";
        };
        return n + suffix;
    }

    /**
     * A blast against a Normal shell's: its full-damage zone and its edge are each wider by so many cells (narrower when
     * negative) and by the cells of a stat it widens by, and its edge deals {@code edgeShare} of the shell's damage; an
     * edge no wider than the zone is none.
     *
     * @param widenedBy the stat whose cells widen both; none for a blast no stat widens
     */
    public record Blast(float extraCoreCells, float extraEdgeCells, float edgeShare, Optional<TowerStat> widenedBy) {

        static final Blast NORMAL = Blast.of(0f, 0f, 0.5f);

        static Blast of(float extraCoreCells, float extraEdgeCells, float edgeShare) {
            return new Blast(extraCoreCells, extraEdgeCells, edgeShare, Optional.empty());
        }

        /** The same blast, its core and edge each wider by the cells {@code stat} holds. */
        Blast widenedBy(TowerStat stat) {
            return new Blast(this.extraCoreCells, this.extraEdgeCells, this.edgeShare, Optional.of(stat));
        }

        /** The cells its core and edge each reach further for a Mortar at {@code stats}. */
        public float wideningCells(TowerStats stats) {
            return this.widenedBy.map(stats::value).orElse(0f);
        }
    }

    /**
     * The ground a shell leaves where it lands: {@code radiusCells} wide, or {@code blastShare} of its blast's edge when
     * that is above zero. Each pulse puts its points on what stands in it as its kind takes them (a pool's fuel, or
     * magic damage at once), holds its slow on, and counts toward a freeze.
     *
     * @param noun          what the player calls it: "tar", "a flare"
     * @param lifetimeTicks how long it lasts
     * @param pulse         what each of its pulses does to an enemy inside
     */
    public record Ground(ZoneKind kind, String noun, float radiusCells, float blastShare, int lifetimeTicks,
                         ZonePulse pulse) {

        /** Ground {@code radiusCells} wide whose pulses deal {@code pulsePoints} points of magic damage; 0 for none. */
        static Ground fixed(ZoneKind kind, String noun, float radiusCells, int lifetimeTicks, float pulsePoints) {
            return new Ground(kind, noun, radiusCells, 0f, lifetimeTicks, ZonePulse.of(DamageUnits.ofPoints(pulsePoints)));
        }

        /** Ground over {@code blastShare} of the blast whose pulses deal {@code pulsePoints}; 0 for none. */
        static Ground ofBlast(ZoneKind kind, String noun, float blastShare, int lifetimeTicks, float pulsePoints) {
            return new Ground(kind, noun, 0f, blastShare, lifetimeTicks, ZonePulse.of(DamageUnits.ofPoints(pulsePoints)));
        }

        /** The same ground, each pulse holding a slow of {@code strength} on for {@code seconds}. */
        Ground withSlow(float strength, float seconds) {
            return this.withPulse(this.pulse.withSlow(
                    new ZonePulse.Slow(strength, Math.round(seconds * TickRate.TICKS_PER_SECOND))));
        }

        /** The same ground, every {@code pulses}th of its pulses an enemy counts freezing it for {@code seconds}. */
        Ground withFreeze(int pulses, float seconds) {
            return this.withPulse(this.pulse.withFreeze(
                    new ZonePulse.Freeze(pulses, Math.round(seconds * TickRate.TICKS_PER_SECOND))));
        }

        /** The same ground, its pulses {@code times} as strong on a frozen enemy. */
        Ground withFrozenTimes(float times) {
            return this.withPulse(this.pulse.withFrozenTimes(times));
        }

        private Ground withPulse(ZonePulse changed) {
            return new Ground(this.kind, this.noun, this.radiusCells, this.blastShare, this.lifetimeTicks, changed);
        }

        /** Whether it lasts until the wave is over rather than for a time. */
        public boolean lastsTheWave() {
            return this.lifetimeTicks == Zone.UNTIL_WAVE_END;
        }
    }
}
