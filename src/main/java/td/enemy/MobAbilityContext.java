package td.enemy;

import td.damage.AttackOrigin;
import td.damage.Damage;
import td.effect.EffectKind;
import td.effect.EffectTemplate;
import td.enemy.MobMoments.Moment;
import td.stat.EnemyStat;
import td.stat.TowerFreeze;
import td.world.GameWorld;

import java.util.List;
import java.util.OptionalInt;

/** Resolves ability data against one caster's world, position and definition, for one tick. */
final class MobAbilityContext implements AbilityContext, AbilityActions {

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

    DefinedEnemyMob caster() {
        return this.caster;
    }

    GameWorld world() {
        return this.world;
    }

    int gameTime() {
        return this.gameTime;
    }

    AttackOrigin source() {
        return this.source;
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
        return this.caster.life().phase().reached();
    }

    @Override
    public boolean justDied() {
        return this.caster.isDead() && this.caster.fate() != EnemyInspection.Fate.LEAKED
                && this.just(Moment.DEATH);
    }

    @Override
    public boolean just(Moment moment) {
        return this.caster.moments().isNow(moment, this.gameTime);
    }

    @Override
    public boolean came(Moment moment) {
        return this.caster.moments().ticksSince(moment, this.gameTime).isPresent();
    }

    @Override
    public OptionalInt brokenShieldPhase() {
        return this.just(Moment.SHIELD_BROKEN) ? this.caster.life().phase().firstBrokenOfPhase() : OptionalInt.empty();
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
            DefinedEnemyMob kin = other.accept(EnemyMobVisitor.AS_DEFINED);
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
                    this.caster.life().phase().brokeGoingUp();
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

    /** Whether {@code other} called the caster and walks it in its retinue: what a retinue spreads around never reaches it. */
    private boolean attendedBy(EnemyMob other) {
        if (this.caster.caller().isEmpty()) {
            return false;
        }
        DefinedEnemyMob mob = other.accept(EnemyMobVisitor.AS_DEFINED);
        return mob.id() == this.caster.caller().getAsLong()
                && mob.mechanics().find(MobAttendance.class).map(attendance -> attendance.attends(this.caster)).orElse(false);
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
            if (dx * dx + dy * dy <= radius2 && !this.attendedBy(other)) {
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
                DefinedEnemyMob shoved = other.accept(EnemyMobVisitor.AS_DEFINED);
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
        float reach = switch (restoring.target()) {
            case RadiusTarget radiusTarget -> this.pixels(radiusTarget);
            case SelfTarget _, BoundTarget _ -> 0f;
        };
        new MobRestores(this.caster, this.world, this.gameTime).restore(restoring, reach);
        this.released(restoring, reach);
    }

    /** Records that {@code action} took effect here, reaching {@code radius} pixels, for the frame build to show. */
    private void released(AbilityAction action, float radius) {
        this.caster.moments().recordAbilityCast(AbilityCast.of(action, radius, this.gameTime));
    }

    /** It tells of itself where it lies, so it does not show as released. */
    @Override
    public void freezeNear(FreezeNearAction freezing) {
        this.world.towerFreezes().freezeAround(TowerFreeze.around(this.caster.getX(), this.caster.getY(),
                freezing.radiusCells() * this.world.getBoard().scale(), this.gameTime, this.gameTime + freezing.ticks()));
    }

    @Override
    public void setOff(CastMechanic mechanic) {
        if (mechanic.cast(this)) {
            this.released(new MechanicAction(mechanic), 0f);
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
        this.caster.life().calledBodies().forEach(DefinedEnemyMob::fallWithCaller);
    }
}
