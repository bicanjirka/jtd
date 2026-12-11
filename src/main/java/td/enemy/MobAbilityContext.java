package td.enemy;

import td.damage.AttackOrigin;
import td.damage.Damage;
import td.effect.EffectKind;
import td.effect.EffectTemplate;
import td.enemy.MobMoments.Moment;
import td.stat.EnemyStat;
import td.world.GameWorld;

import java.util.List;
import java.util.OptionalInt;

/** Resolves ability data against one caster's world, position and definition, for one tick. */
final class MobAbilityContext implements AbilityContext, AbilityActions {

    private static final EnemyMobVisitor<DefinedEnemyMob> AS_DEFINED = mob -> mob;

    private final DefinedEnemyMob caster;
    private final GameWorld world;
    private final int gameTime;
    /** The ability running: what its heals and shields count as coming from. */
    private final AttackOrigin source;

    MobAbilityContext(DefinedEnemyMob caster, GameWorld world, int gameTime, AttackOrigin source) {
        this.caster = caster;
        this.world = world;
        this.gameTime = gameTime;
        this.source = source;
    }

    @Override
    public float healthFraction() {
        return this.caster.getHealthFraction();
    }

    @Override
    public int ticksSinceLastHit() {
        return this.caster.ticksSinceLastHit();
    }

    @Override
    public int phaseReached() {
        return this.caster.appearance().phase().reached();
    }

    @Override
    public boolean justDied() {
        return this.caster.isDead() && this.caster.fate() != EnemyInspection.Fate.LEAKED
                && isNow(this.caster.moments().ticksSince(Moment.DEATH, this.gameTime));
    }

    @Override
    public boolean justTookCriticalHit() {
        return isNow(this.caster.moments().ticksSince(Moment.CRITICAL_HIT, this.gameTime));
    }

    @Override
    public boolean justDodged() {
        return isNow(this.caster.moments().ticksSince(Moment.DODGE, this.gameTime));
    }

    @Override
    public boolean justTookDamage() {
        return isNow(this.caster.moments().ticksSince(Moment.DAMAGE_TAKEN, this.gameTime));
    }

    @Override
    public OptionalInt brokenShieldPhase() {
        return isNow(this.caster.moments().ticksSince(Moment.SHIELD_BROKEN, this.gameTime))
                ? OptionalInt.of(this.caster.appearance().phase().shieldedSince()) : OptionalInt.empty();
    }

    @Override
    public boolean kinAlive(String definitionId) {
        return this.world.enemies().anyAlive(definitionId, this.caster);
    }

    @Override
    public OptionalInt ticksSinceKinFellWithin(String definitionId, float radiusCells) {
        double radius = radiusCells * this.world.getBoard().scale();
        double radius2 = radius * radius;
        OptionalInt latest = OptionalInt.empty();
        for (EnemyMob other : this.world.enemies().getEnemies()) {
            if (other == this.caster || !other.wasKilled()) {
                continue;
            }
            DefinedEnemyMob kin = other.accept(AS_DEFINED);
            double dx = kin.getX() - this.caster.getX();
            double dy = kin.getY() - this.caster.getY();
            if (!kin.definition().id().equals(definitionId) || dx * dx + dy * dy > radius2) {
                continue;
            }
            OptionalInt since = kin.moments().ticksSince(Moment.DEATH, this.gameTime);
            if (since.isPresent() && (latest.isEmpty() || since.getAsInt() < latest.getAsInt())) {
                latest = since;
            }
        }
        return latest;
    }

    @Override
    public boolean justGained(EffectKind kind) {
        return isNow(this.caster.moments().ticksSinceEffectGained(kind, this.gameTime));
    }

    @Override
    public boolean justLost(EffectKind kind) {
        return isNow(this.caster.moments().effectLostWithin(kind, this.gameTime, 0));
    }

    @Override
    public boolean justLitItsCandles() {
        return isNow(this.caster.moments().ticksSince(Moment.CANDLES_LIT, this.gameTime));
    }

    @Override
    public boolean justLeft() {
        return isNow(this.caster.moments().ticksSince(Moment.CROSSED, this.gameTime));
    }

    @Override
    public boolean justCameHalfWay() {
        return isNow(this.caster.moments().ticksSince(Moment.HALF_WAY, this.gameTime))
                || this.justCameBack() && this.caster.appearance().isPastHalfOfPiece();
    }

    @Override
    public boolean justCameBack() {
        return isNow(this.caster.moments().ticksSince(Moment.CAME_BACK, this.gameTime));
    }

    @Override
    public boolean justCaughtItsShadow() {
        return isNow(this.caster.moments().ticksSince(Moment.SHADOW_CAUGHT, this.gameTime));
    }

    private static boolean isNow(OptionalInt ticksSince) {
        return ticksSince.equals(OptionalInt.of(0));
    }

    @Override
    public void applyEffect(EffectTemplate authored, EffectTarget target) {
        EffectTemplate template = authored.sizedFor(this.caster.getMaxHealthPoints(),
                this.caster.stats().value(EnemyStat.AGILITY));
        int targets = switch (target) {
            case SelfTarget ignored -> {
                boolean breaks = this.breaksGoingUp(template);
                this.caster.applyEffect(template.toEffect(MobAbilityContext::creditNoOne).from(this.source));
                if (breaks && !this.caster.isDead()) {
                    this.caster.appearance().phase().brokeGoingUp();
                    this.caster.moments().record(Moment.SHIELD_BROKEN, this.gameTime);
                }
                yield 1;
            }
            case RadiusTarget radiusTarget -> this.applyToOthersInRadius(template, this.pixels(radiusTarget));
            case BoundTarget bound -> this.applyTo(bound.boundTo(this.caster, this.world.enemies()), template);
        };
        float castCells = switch (target) {
            case SelfTarget _, BoundTarget _ -> 0f;
            case RadiusTarget radiusTarget -> radiusTarget.radiusCells();
        };
        this.released(new ApplyEffectAction(template, target), castCells * this.world.getBoard().scale());
        MobObserver observer = this.caster.trace().observer();
        if (observer.isOn()) {
            observer.report(new MobEvent.Cast(template.kind(), castCells, targets));
        }
    }

    /** Whether {@code template} is a shield a Backlash on the caster breaks as it goes up; not where others still stand. */
    private boolean breaksGoingUp(EffectTemplate template) {
        return template.breaksUnderBacklash()
                && this.caster.hasEffect(EffectKind.BACKLASH) && !this.caster.hasEffect(EffectKind.SHIELD);
    }

    /** @return how many it reached: none once they are dead or gone */
    private int applyTo(List<DefinedEnemyMob> targets, EffectTemplate template) {
        targets.forEach(target -> target.applyEffect(template.toEffect(MobAbilityContext::creditNoOne).from(this.source)));
        return targets.size();
    }

    /** How far {@code target} reaches on this board, in the pixels the mobs stand at. */
    private float pixels(RadiusTarget target) {
        return target.radiusCells() * this.world.getBoard().scale();
    }

    /** @return how many it reached: none from a caster in daylight */
    private int applyToOthersInRadius(EffectTemplate template, float radius) {
        if (this.caster.inDaylight()) {
            return 0;
        }
        float radius2 = radius * radius;
        double selfX = this.caster.getX();
        double selfY = this.caster.getY();
        int reached = 0;
        for (EnemyMob other : this.world.enemies().getEnemies()) {
            if (other == this.caster || !other.validTarget()) {
                continue;
            }
            double dx = other.getX() - selfX;
            double dy = other.getY() - selfY;
            if (dx * dx + dy * dy <= radius2) {
                other.applyEffect(template.toEffect(MobAbilityContext::creditNoOne).from(this.source));
                reached++;
            }
        }
        return reached;
    }

    @Override
    public void leaveZone(LeaveZoneAction action) {
        float scale = this.world.getBoard().scale();
        this.world.zones().add(AbilityZoneFactory.build(action, this.caster.getX(), this.caster.getY(), scale));
        this.released(action, action.radiusCells() * scale);
        MobObserver observer = this.caster.trace().observer();
        if (observer.isOn()) {
            observer.report(new MobEvent.ZoneLeft(action.kind().zone(), action.radiusCells()));
        }
    }

    @Override
    public void shoveAllies(ShoveAlliesAction shove) {
        float scale = this.world.getBoard().scale();
        double radius2 = Math.pow(shove.radiusCells() * scale, 2);
        double distance = shove.distanceCells() * scale;
        double selfX = this.caster.getX();
        double selfY = this.caster.getY();
        int reached = 0;
        for (EnemyMob other : this.world.enemies().getEnemies()) {
            if (other == this.caster || !other.validTarget() || other.getRank() == Rank.BOSS) {
                continue;
            }
            double dx = other.getX() - selfX;
            double dy = other.getY() - selfY;
            if (dx * dx + dy * dy <= radius2) {
                DefinedEnemyMob shoved = other.accept(AS_DEFINED);
                shoved.shoveAlong(distance);
                shoved.lift(shove.lifts());
                shoved.moments().record(Moment.SHOVED, this.gameTime);
                reached++;
            }
        }
        this.released(shove, shove.radiusCells() * scale);
        MobObserver observer = this.caster.trace().observer();
        if (observer.isOn()) {
            observer.report(new MobEvent.Cast(EffectKind.HASTENED, shove.radiusCells(), reached));
        }
    }

    @Override
    public void restore(RestoringAction restoring) {
        if (this.comesToNothing(restoring)) {
            return;
        }
        float radius = switch (restoring.target()) {
            case SelfTarget ignored -> {
                this.restoreOn(this.caster, restoring);
                yield 0f;
            }
            case BoundTarget bound -> {
                bound.boundTo(this.caster, this.world.enemies()).forEach(other -> this.restoreOther(other, restoring));
                yield 0f;
            }
            case RadiusTarget radiusTarget -> {
                float reach = this.pixels(radiusTarget);
                this.restoreOthersWithin(restoring, reach);
                yield reach;
            }
        };
        this.released(restoring, radius);
    }

    private boolean comesToNothing(RestoringAction restoring) {
        return switch (restoring) {
            case MistAction _ -> !this.caster.abilities().haunt().leave(this.caster, this.gameTime);
            case RewindAction _, CleanseAction _, PurgeAction _, AbsorbShadowAction _ -> false;
        };
    }

    private void restoreOn(DefinedEnemyMob target, RestoringAction restoring) {
        switch (restoring) {
            case RewindAction rewind -> target.rewind(rewind.windowTicks());
            case CleanseAction cleanse -> target.lift(cleanse.lifts());
            case PurgeAction purge -> target.abilities().purges().purge(target, purge, this.source, this.gameTime);
            case AbsorbShadowAction absorbs ->
                    target.mend(absorbs.most() * target.abilities().shadow().leftWhenCaught(), "shadow");
            case MistAction _ -> target.mend(1f / target.abilities().haunt().stretches().size(), "mist");
        }
    }

    /** As {@link #restoreOn}, but a Boss turns back no health except its own. */
    private void restoreOther(DefinedEnemyMob other, RestoringAction restoring) {
        switch (restoring) {
            case RewindAction _ when other.getRank() == Rank.BOSS -> {
            }
            case RewindAction _, CleanseAction _, PurgeAction _, AbsorbShadowAction _, MistAction _ ->
                    this.restoreOn(other, restoring);
        }
    }

    /** Records that {@code action} took effect here, reaching {@code radius} pixels, for the frame build to show. */
    private void released(AbilityAction action, float radius) {
        this.caster.moments().recordAbilityCast(AbilityCast.of(action, radius, this.gameTime));
    }

    private void restoreOthersWithin(RestoringAction restoring, float radius) {
        float radius2 = radius * radius;
        for (EnemyMob other : this.world.enemies().getEnemies()) {
            if (other == this.caster || !other.validTarget()) {
                continue;
            }
            double dx = other.getX() - this.caster.getX();
            double dy = other.getY() - this.caster.getY();
            if (dx * dx + dy * dy <= radius2) {
                this.restoreOther(other.accept(AS_DEFINED), restoring);
            }
        }
    }

    /** One on every tower near tells of itself where it lies, so only a breath at picked towers shows as released. */
    @Override
    public void freezeTowers(FreezeTowersAction freezing) {
        this.caster.abilities().freezer().freeze(freezing, this.world, this.caster, this.gameTime);
        if (freezing.answersAttackers()) {
            this.released(freezing, 0f);
        }
    }

    /** Ability effects deal no direct damage, so this sink is never invoked. */
    private static void creditNoOne(Damage damage) {
    }

    @Override
    public void bringForth(BirthAction birth) {
        MobBirths.bringForth(this.caster, birth, this.world, this.gameTime, () -> this.released(birth, 0f));
    }

    @Override
    public void fellCalled() {
        this.caster.appearance().calledBodies().forEach(DefinedEnemyMob::fallWithCaller);
    }
}
