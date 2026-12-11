package td.enemy;

import td.damage.DamageUnits;
import td.effect.ActiveEffects;
import td.enemy.MobMoments.Moment;
import td.stat.BaseStats;
import td.stat.EnemyStat;
import td.stat.StatAccumulator;
import td.stat.StatModifier;
import td.stat.StatSheet;
import td.stat.StatView;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;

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
    private final boolean readsAllies;
    private final boolean readsEffects;
    private final boolean readsFarmed;
    private final boolean readsCalled;
    private final Optional<RunTrail> trail;
    private final MobHealth health;
    private final MobCasting casting;
    private final MobPhase phase;
    private final ActiveEffects effects;
    private final StatSheet sheet;

    private int alliesNearby;
    private int alliesOnBoard;
    private int critsSurvived;
    private int calledFallen;
    private Farmed farmed = Farmed.nothing();
    /** The tick of its life from which a crit counts towards what it farmed again. */
    private int critCountsFrom;

    /** Holds the mob's one live set of effects, since the stats read the effects and the effects read the stats. */
    MobStats(BaseStats<EnemyStat> base, List<Trait> traits, MobHealth health, MobCasting casting,
             MobPhase phase) {
        this.base = base;
        this.traits = traits;
        this.readsAllies = traits.stream().anyMatch(trait -> trait.reads().contains(TraitInput.ALLIES));
        this.readsEffects = traits.stream().anyMatch(trait -> trait.reads().contains(TraitInput.EFFECTS));
        this.readsFarmed = traits.stream().anyMatch(trait -> trait.reads().contains(TraitInput.FARMED));
        this.readsCalled = traits.stream().anyMatch(trait -> trait.reads().contains(TraitInput.CALLED));
        this.trail = traits.stream().anyMatch(trait -> trait.reads().contains(TraitInput.TRAIL))
                ? Optional.of(new RunTrail()) : Optional.empty();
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

    /** Something a stat follows changed: its health, its phase, an effect, its cast stance. */
    void invalidate() {
        this.sheet.invalidate();
    }

    /** Whether its fight is past its first phase. */
    boolean isPastFirstPhase() {
        return this.phase.reached() > 0;
    }

    /** What it was born with, before any trait or effect. */
    BaseStats<EnemyStat> base() {
        return this.base;
    }

    List<Trait> traits() {
        return this.traits;
    }

    /** What its traits read of it now. */
    TraitContext traitContext() {
        return this.ownContext().withEffects(this.effects.activeKinds());
    }

    /** What its traits read of it now but the effects on it. */
    private TraitContext ownContext() {
        return new TraitContext(this.health.fraction(), this.alliesNearby, this.alliesOnBoard, this.critsSurvived)
                .withPhase(this.phase.reached()).withFarmed(this.farmed)
                .withCalledFallen(this.calledFallen).withLowest(this.health.lowest())
                .withOnTrail(this.trail.map(RunTrail::isOnIt).orElse(false));
    }

    /** Once per live tick of {@code self}: whatever its traits read of it that takes work to gather. */
    void gather(DefinedEnemyMob self, EnemyRoster roster, int gameTime) {
        this.countAllies(self, roster);
        if (this.countFallen(self.appearance().called().killed())) {
            self.moments().record(Moment.CALLED_FELL, gameTime);
        }
        this.farm((float) (self.appearance().walked(1) / self.cellSize()));
        this.trail.ifPresent(line -> this.run(line, self));
    }

    /** For a mob one of whose traits reads it: the line it leaves; coming onto the last lap's re-derives the stats that follow it. */
    private void run(RunTrail line, DefinedEnemyMob self) {
        MobAppearance seen = self.appearance();
        if (line.follow(seen.piece(), seen.walkedInPiece() / self.cellSize(), this.effects.hinderTheWalk())) {
            this.sheet.invalidate();
        }
    }

    /** The line it leaves where it runs unhindered; empty for a mob that leaves none. */
    public Optional<RunTrail> trail() {
        return this.trail;
    }

    /**
     * For a mob one of whose traits reads it: how many of {@code roster} stand near {@code self} now,
     * and how many are on the board, none while it is off it itself; a change re-derives the stats that follow it.
     */
    private void countAllies(DefinedEnemyMob self, EnemyRoster roster) {
        if (!this.readsAllies) {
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

    /**
     * For a mob one of whose traits reads it: how many of the bodies it called have been killed.
     *
     * @return whether that is more than at the last count, which re-derives the stats that follow it
     */
    private boolean countFallen(int killed) {
        boolean more = this.readsCalled && killed > this.calledFallen;
        if (more) {
            this.calledFallen = killed;
            this.sheet.invalidate();
        }
        return more;
    }

    /**
     * A crit landed on it, {@code ticksLived} into its life, and it lived; the stats that follow it are re-derived with
     * the rest of the hit's.
     */
    void critSurvived(int ticksLived) {
        this.critsSurvived++;
        if (this.readsFarmed && ticksLived >= this.critCountsFrom) {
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
        if (!this.readsFarmed) {
            return;
        }
        this.farmed = new Farmed(cellsWalked, this.farmed.critsCounted(), this.value(EnemyStat.SPIRIT),
                this.value(EnemyStat.AGILITY));
        this.sheet.invalidate();
    }

    float speed() {
        return this.sheet.value(EnemyStat.MOVE_SPEED);
    }

    /**
     * Fully stealthed. The one place that reads the stat, so whatever lowers stealth (a reveal)
     * shows through to every tower and to selection at once.
     */
    boolean isHidden() {
        return this.sheet.value(EnemyStat.STEALTH) >= 1f;
    }

    float armorAndPlating() {
        return this.sheet.value(EnemyStat.ARMOR) + DamageUnits.inPoints(this.sheet.value(EnemyStat.PLATING));
    }

    private void contribute(StatAccumulator<EnemyStat> accumulator) {
        if (!this.traits.isEmpty()) {
            TraitContext context = this.readsEffects ? this.traitContext() : this.ownContext();
            for (Trait trait : this.traits) {
                trait.modifiers(context).applyTo(accumulator);
            }
        }
        this.effects.contributeTo(accumulator);
        if (this.casting.isFocused()) {
            accumulator.add(EnemyStat.MOVE_SPEED, STANDING_STILL);
        }
    }
}
