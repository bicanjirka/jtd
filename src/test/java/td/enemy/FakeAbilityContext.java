package td.enemy;

import td.effect.EffectKind;
import td.effect.EffectTemplate;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

final class FakeAbilityContext implements AbilityContext, AbilityActions {

    final List<AppliedEffect> appliedEffects = new ArrayList<>();
    final List<SpawnCall> spawnCalls = new ArrayList<>();
    final List<LeaveZoneAction> zoneCalls = new ArrayList<>();
    final List<ShoveAlliesAction> shoveCalls = new ArrayList<>();
    final List<RestoringAction> restoreCalls = new ArrayList<>();
    final List<FreezeTowersAction> freezeCalls = new ArrayList<>();
    private final Set<String> kinAlive = new HashSet<>();
    private final Set<EffectKind> justGained = EnumSet.noneOf(EffectKind.class);
    private final Set<EffectKind> justLost = EnumSet.noneOf(EffectKind.class);
    private float healthFraction = 1f;
    private int ticksSinceLastHit = Integer.MAX_VALUE / 2;
    private boolean justDied;
    private boolean justTookCriticalHit;
    private boolean justTookDamage;
    private boolean justDodged;
    private OptionalInt ticksSinceKinFell = OptionalInt.empty();

    void setJustGained(EffectKind kind, boolean gained) {
        if (gained) {
            this.justGained.add(kind);
        } else {
            this.justGained.remove(kind);
        }
    }

    void setJustLost(EffectKind kind, boolean lost) {
        if (lost) {
            this.justLost.add(kind);
        } else {
            this.justLost.remove(kind);
        }
    }

    /** Every kin's fall is heard, whatever its id and reach. */
    void setTicksSinceKinFell(OptionalInt ticksSince) {
        this.ticksSinceKinFell = ticksSince;
    }

    void setKinAlive(String definitionId, boolean alive) {
        if (alive) {
            this.kinAlive.add(definitionId);
        } else {
            this.kinAlive.remove(definitionId);
        }
    }

    void setHealthFraction(float healthFraction) {
        this.healthFraction = healthFraction;
    }

    void setTicksSinceLastHit(int ticksSinceLastHit) {
        this.ticksSinceLastHit = ticksSinceLastHit;
    }

    void setJustDied(boolean justDied) {
        this.justDied = justDied;
    }

    void setJustTookCriticalHit(boolean justTookCriticalHit) {
        this.justTookCriticalHit = justTookCriticalHit;
    }

    void setJustDodged(boolean justDodged) {
        this.justDodged = justDodged;
    }

    void setJustTookDamage(boolean justTookDamage) {
        this.justTookDamage = justTookDamage;
    }

    @Override
    public float healthFraction() {
        return this.healthFraction;
    }

    @Override
    public int ticksSinceLastHit() {
        return this.ticksSinceLastHit;
    }

    @Override
    public boolean justGained(EffectKind kind) {
        return this.justGained.contains(kind);
    }

    @Override
    public boolean justLost(EffectKind kind) {
        return this.justLost.contains(kind);
    }

    @Override
    public boolean justLitItsCandles() {
        return false;
    }

    @Override
    public OptionalInt ticksSinceKinFellWithin(String definitionId, float radiusCells) {
        return this.ticksSinceKinFell;
    }

    @Override
    public int phaseReached() {
        return 0;
    }

    @Override
    public boolean justLeft() {
        return false;
    }

    @Override
    public boolean justCameHalfWay() {
        return false;
    }

    @Override
    public boolean justCameBack() {
        return false;
    }

    @Override
    public boolean justCaughtItsShadow() {
        return false;
    }

    @Override
    public boolean justDied() {
        return this.justDied;
    }

    @Override
    public boolean justTookCriticalHit() {
        return this.justTookCriticalHit;
    }

    @Override
    public boolean justDodged() {
        return this.justDodged;
    }

    @Override
    public boolean justTookDamage() {
        return this.justTookDamage;
    }

    @Override
    public OptionalInt brokenShieldPhase() {
        return OptionalInt.empty();
    }

    @Override
    public boolean kinAlive(String definitionId) {
        return this.kinAlive.contains(definitionId);
    }

    @Override
    public void applyEffect(EffectTemplate template, EffectTarget target) {
        this.appliedEffects.add(new AppliedEffect(template, target));
    }

    @Override
    public void leaveZone(LeaveZoneAction zone) {
        this.zoneCalls.add(zone);
    }

    @Override
    public void shoveAllies(ShoveAlliesAction shove) {
        this.shoveCalls.add(shove);
    }

    @Override
    public void restore(RestoringAction restoring) {
        this.restoreCalls.add(restoring);
    }

    @Override
    public void freezeTowers(FreezeTowersAction freezing) {
        this.freezeCalls.add(freezing);
    }

    @Override
    public void bringForth(BirthAction birth) {
        switch (birth) {
            case SpawnEnemiesAction spawn ->
                    this.spawnCalls.add(new SpawnCall(spawn.definitionId(), spawn.shape(), spawn.consumesSelf()));
            case SplitAction _, MarchAction _, SendInPlaceAction _, HauntAction _, SquadAction _ ->
                    throw new UnsupportedOperationException("no test of a trigger fires " + birth);
        }
    }

    @Override
    public void turnLights(BlackoutAction blackout) {
        throw new UnsupportedOperationException("no test of a trigger turns lights: " + blackout);
    }

    @Override
    public void signal(SignalAction signal) {
        throw new UnsupportedOperationException("no test of a trigger sends " + signal);
    }

    @Override
    public void fellCalled() {
        throw new UnsupportedOperationException("no test of a trigger fells what its caster called");
    }

    record AppliedEffect(EffectTemplate template, EffectTarget target) {
    }

    record SpawnCall(String definitionId, AbilitySpawnShape shape, boolean consumesSelf) {
    }
}
