package td.enemy;

import td.damage.AttackProfile;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.effect.ActiveEffects;
import td.effect.EffectKind;
import td.enemy.MobMoments.Moment;
import td.stat.BaseStats;
import td.stat.EnemyStat;
import td.stat.StatAccumulator;
import td.stat.StatModifier;
import td.stat.StatSheet;
import td.stat.StatView;
import td.util.ThreadConfined;

import java.util.EnumSet;
import java.util.List;
import java.util.OptionalDouble;
import java.util.Set;

/**
 * What one mob's stats resolve to: what it was born with, changed by its traits as they read it now, by the effects on
 * it and by standing still to cast. A value is kept until something it follows changes, which whoever changes it says
 * with {@link #invalidate()}.
 * <p>
 * The mob hands this part out as it is: readers outside the package see only a stat's value.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobStats implements StatView {

    private static final StatModifier STANDING_STILL = StatModifier.setTo(0f);

    private final BaseStats<EnemyStat> base;
    private final List<Trait> traits;
    private final Set<TraitInput> reads = EnumSet.noneOf(TraitInput.class);
    private final MobHealth health;
    private final MobCasting casting;
    private final MobPhase phase;
    private final ActiveEffects effects;
    private final StatSheet sheet;

    private int alliesNearby;
    private int alliesOnBoard;
    private int critsSurvived;
    private int calledFallen;
    private int spurredTicks;
    private boolean held;
    private OptionalDouble pace = OptionalDouble.empty();
    private float lift = 1f;
    private float taking = 1f;
    private Farmed farmed = Farmed.nothing();
    /** The tick of its life from which a crit counts towards what it farmed again. */
    private int critCountsFrom;

    /** Holds the mob's one live set of effects, since the stats read the effects and the effects read the stats. */
    MobStats(BaseStats<EnemyStat> base, List<Trait> traits, MobHealth health, MobCasting casting,
             MobPhase phase) {
        this.base = base;
        this.traits = traits;
        traits.forEach(trait -> this.reads.addAll(trait.reads()));
        this.health = health;
        this.casting = casting;
        this.phase = phase;
        this.effects = new ActiveEffects();
        this.sheet = new StatSheet(base, this::contribute);
    }

    /** The one live set: its effects change it, its stats and every query read it. */
    ActiveEffects live() {
        return this.effects;
    }

    @Override
    public float value(EnemyStat stat) {
        return this.sheet.value(stat);
    }

    /** The same if nothing held or set it: what a freeze leaves it to come back to. For a look, no rule reads it. */
    public float uncapped(EnemyStat stat) {
        return this.sheet.uncapped(stat);
    }

    /** Something a stat follows changed: its health, its phase, an effect, its cast stance. */
    void invalidate() {
        this.sheet.invalidate();
    }

    /** The phase its fight has reached, the first being 0. */
    int phase() {
        return this.phase.reached();
    }

    /** What it was born with, before any trait or effect. */
    BaseStats<EnemyStat> base() {
        return this.base;
    }

    List<Trait> traits() {
        return this.traits;
    }

    /** Whether its trait of {@code type} works now, as the sheet tells it; not for a trait it has not. */
    public boolean works(Class<? extends Trait> type) {
        for (Trait trait : this.traits) {
            if (type.isInstance(trait)) {
                return trait.worksIn(this.traitContext());
            }
        }
        return false;
    }

    /** What its traits read of it now. */
    TraitContext traitContext() {
        return this.traitContext(this.effects.activeKinds());
    }

    private TraitContext traitContext(Set<EffectKind> kinds) {
        return new TraitContext(this.health.fraction(), this.alliesNearby, this.alliesOnBoard, this.critsSurvived, this.phase.reached(),
                kinds, this.farmed, this.calledFallen, this.health.lowest(), this.spurredTicks);
    }

    /** Once per live tick of {@code self}: whatever its traits read of it that takes work to gather. */
    void gather(DefinedEnemyMob self, EnemyRoster roster, int gameTime) {
        this.countAllies(self, roster);
        if (this.reads.contains(TraitInput.CALLED)) {
            this.countFallen(self, gameTime);
        }
        this.farm((float) (self.motion().walked(1) / self.cellSize()));
    }

    /**
     * For how many ticks a rule of its fight has driven it on now, 0 for none; a change re-derives the stats that follow
     * it, so a count that grows does each tick.
     */
    void spurred(int ticks) {
        if (ticks != this.spurredTicks) {
            this.spurredTicks = ticks;
            this.sheet.invalidate();
        }
    }

    /** Whether a rule of its fight drives it on now. */
    boolean isSpurred() {
        return this.spurredTicks > 0;
    }

    /**
     * A rule of its fight lets it walk no faster than {@code cap} now, or at its own pace for none. Its own speed
     * stays its stat: whatever slows or stops it still does, under the cap.
     */
    void paced(OptionalDouble cap) {
        this.pace = cap;
    }

    /**
     * Its speed is {@code times} what its stat makes it now, 1 for its walk: whatever slows or stops it still does, in
     * proportion.
     */
    void lifted(float times) {
        this.lift = times;
    }

    /**
     * A rule of its fight lets only {@code share} of every hit through now, 1 for none: of damage over time as much as
     * of a hit, since that is taken by its type before it is taken as periodic.
     */
    void taking(float share) {
        if (share != this.taking) {
            this.taking = share;
            this.sheet.invalidate();
        }
    }

    /** Whether a rule of its fight holds it where it stands; a change re-derives its speed. */
    void held(boolean now) {
        if (now != this.held) {
            this.held = now;
            this.sheet.invalidate();
        }
    }

    /**
     * For a mob one of whose traits reads it: how many of {@code roster} stand near {@code self} now,
     * and how many are on the board, none while it is off it itself; a change re-derives the stats that follow it.
     */
    private void countAllies(DefinedEnemyMob self, EnemyRoster roster) {
        if (!this.reads.contains(TraitInput.ALLIES)) {
            return;
        }
        if (self.validTarget()) {
            this.allies(roster.liveNear(self, TraitContext.ALLY_REACH_CELLS * self.cellSize()), roster.liveBesides(self));
        } else {
            this.allies(0, 0);
        }
    }

    private void allies(int near, int onBoard) {
        if (near != this.alliesNearby || onBoard != this.alliesOnBoard) {
            this.alliesNearby = near;
            this.alliesOnBoard = onBoard;
            this.sheet.invalidate();
        }
    }

    /** Counts the bodies {@code self} called that have been killed; one more re-derives the stats that follow it. */
    private void countFallen(DefinedEnemyMob self, int gameTime) {
        int killed = self.life().called().killed();
        if (killed > this.calledFallen) {
            this.calledFallen = killed;
            self.moments().record(Moment.CALLED_FELL, gameTime);
            this.sheet.invalidate();
        }
    }

    /**
     * A crit landed on it, {@code ticksLived} into its life, and it lived; the stats that follow it are re-derived with
     * the rest of the hit's.
     */
    void critSurvived(int ticksLived) {
        this.critsSurvived++;
        if (this.reads.contains(TraitInput.FARMED) && ticksLived >= this.critCountsFrom) {
            this.farmed = this.farmed.withCrits(this.farmed.critsCounted() + 1);
            this.critCountsFrom = ticksLived + Farmed.CRIT_REST_TICKS;
        }
    }

    /**
     * For a mob one of whose traits reads it: what it has farmed, {@code cellsWalked} of its walk
     * done. The stats it samples are those its last sample led to, so one that follows another is a tick late and the
     * sheet still resolves in one pass.
     */
    private void farm(float cellsWalked) {
        if (!this.reads.contains(TraitInput.FARMED)) {
            return;
        }
        this.farmed = new Farmed(cellsWalked, this.farmed.critsCounted(), this.value(EnemyStat.SPIRIT),
                this.value(EnemyStat.AGILITY));
        this.sheet.invalidate();
    }

    /** Whether something slows or stops it now: its speed, no rule's pace counted, is under what it was born with. */
    boolean isSlowed() {
        return this.sheet.value(EnemyStat.MOVE_SPEED) < this.base.value(EnemyStat.MOVE_SPEED);
    }

    float speed() {
        float walk = this.sheet.value(EnemyStat.MOVE_SPEED) * this.lift;
        return (float) Math.min(walk, this.pace.orElse(walk));
    }

    /**
     * Fully stealthed. The one place that reads the stat, so whatever lowers stealth (a reveal)
     * shows through to every tower and to selection at once.
     */
    boolean isHidden() {
        return this.sheet.value(EnemyStat.STEALTH) >= 1f;
    }

    /**
     * Whether it would be hidden if nothing showed it: stealth of its own, or an effect it carries that hides it. What
     * shows it (a reveal, a burn) only sets stealth to none, so it is left out here.
     */
    boolean hides() {
        if (this.base.value(EnemyStat.STEALTH) >= 1f) {
            return true;
        }
        // Indexed: towers ask it in their turns, so it builds nothing.
        List<EffectKind> hiding = EffectKind.hiding();
        for (int i = 0; i < hiding.size(); i++) {
            if (this.effects.has(hiding.get(i))) {
                return true;
            }
        }
        return false;
    }

    /** The share of a pool's magic damage from {@code attacker} that its resistances let land. */
    float magicShare(AttackProfile attacker) {
        return HitResolution.landingShare(DamageType.MAGIC, attacker, this.sheet);
    }

    float armorAndPlating() {
        return this.sheet.value(EnemyStat.ARMOR) + DamageUnits.inPoints(this.sheet.value(EnemyStat.PLATING));
    }

    private void contribute(StatAccumulator<EnemyStat> accumulator) {
        if (!this.traits.isEmpty()) {
            TraitContext context = this.traitContext(this.reads.contains(TraitInput.EFFECTS) ? this.effects.activeKinds() : Set.of());
            for (Trait trait : this.traits) {
                trait.modifiers(context).applyTo(accumulator);
            }
        }
        this.effects.contributeTo(accumulator);
        if (this.casting.isFocused() || this.held) {
            accumulator.add(EnemyStat.MOVE_SPEED, STANDING_STILL);
        }
        if (this.taking != 1f) {
            StatModifier share = StatModifier.times(this.taking);
            accumulator.add(EnemyStat.PHYSICAL_DAMAGE_TAKEN, share);
            accumulator.add(EnemyStat.MAGIC_DAMAGE_TAKEN, share);
        }
    }
}
