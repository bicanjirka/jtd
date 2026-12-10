package td.enemy;

import td.damage.AttackOrigin;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.EffectTemplate;
import td.enemy.MobMoments.Moment;
import td.stat.EnemyStat;
import td.world.GameWorld;
import td.zone.Zone;
import td.zone.ZoneOwner;

import java.util.List;
import java.util.OptionalInt;
import java.util.stream.Collectors;

/** Resolves ability data against one caster's world, position and definition, for one tick. */
final class MobAbilityContext implements AbilityContext, AbilityActions {

    /** How long the shield a ward mine gives lasts. */
    private static final int WARD_SHIELD_TICKS = 100;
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

    private static boolean isNow(OptionalInt ticksSince) {
        return ticksSince.equals(OptionalInt.of(0));
    }

    @Override
    public void applyEffect(EffectTemplate authored, EffectTarget target) {
        EffectTemplate template = authored.sizedFor(this.caster.getMaxHealthPoints(),
                this.caster.stats().value(EnemyStat.AGILITY));
        int targets = switch (target) {
            case SelfTarget ignored -> {
                this.caster.applyEffect(template.toEffect(MobAbilityContext::creditNoOne).from(this.source));
                yield 1;
            }
            case RadiusTarget radiusTarget -> this.applyToOthersInRadius(template, this.pixels(radiusTarget));
            case TwinTarget _ -> this.applyToTwin(template);
        };
        float castCells = switch (target) {
            case SelfTarget _, TwinTarget _ -> 0f;
            case RadiusTarget radiusTarget -> radiusTarget.radiusCells();
        };
        this.released(new ApplyEffectAction(template, target), castCells * this.world.getBoard().scale());
        MobObserver observer = this.caster.trace().observer();
        if (observer.isOn()) {
            observer.report(new MobEvent.Cast(template.kind(), castCells, targets));
        }
    }

    /** @return how many it reached: none once the twin is dead or gone */
    private int applyToTwin(EffectTemplate template) {
        List<DefinedEnemyMob> twins = this.twins();
        twins.forEach(twin -> twin.applyEffect(template.toEffect(MobAbilityContext::creditNoOne).from(this.source)));
        return twins.size();
    }

    private List<DefinedEnemyMob> twins() {
        return this.world.enemies().bodiesOf(this.caster.appearance().fight()).stream().filter(body -> body != this.caster
                && body.validTarget() && body.appearance().fight().isTwinOf(this.caster.appearance().fight())).toList();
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
        float radius = action.radiusCells() * this.world.getBoard().scale();
        double x = this.caster.getX();
        double y = this.caster.getY();
        int units = DamageUnits.ofPoints(action.power());
        Zone zone = switch (action.kind()) {
            case HEALING_GROUND -> Zone.healing(x, y, radius, action.lifetimeTicks(), units, ZoneOwner.nobody());
            case HASTE_GROUND -> Zone.haste(x, y, radius, action.lifetimeTicks(), ZoneOwner.nobody());
            case WARD_MINE -> {
                AttackOrigin mine = AttackOrigin.fresh();
                yield Zone.wardMine(x, y, radius, action.lifetimeTicks(), ZoneOwner.nobody(),
                        (_, by) -> by.applyEffect(Effect.shield(units, WARD_SHIELD_TICKS, DamageSink.none()).from(mine)));
            }
            case BLINDING_FIELD -> Zone.blinding(x, y, radius, action.lifetimeTicks(), action.onTowers(),
                    ZoneOwner.nobody());
            case HARDENING_GROUND -> Zone.hardening(x, y, radius, action.lifetimeTicks(), units, ZoneOwner.nobody());
            case RAIN -> Zone.rain(x, y, radius, action.lifetimeTicks(), units, ZoneOwner.nobody());
            case PARCEL -> {
                int sprintTicks = Math.round(action.power());
                yield Zone.parcel(x, y, radius, action.lifetimeTicks(), ZoneOwner.nobody(),
                        (_, by) -> by.applyEffect(Effect.sprinting(sprintTicks, DamageSink.none())));
            }
            case JAMMING_FIELD -> Zone.jamming(x, y, radius, action.lifetimeTicks(), action.onTowers(),
                    ZoneOwner.nobody());
        };
        this.world.zones().add(zone);
        this.released(action, radius);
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
        float radius = switch (restoring.target()) {
            case SelfTarget ignored -> {
                restoreOn(this.caster, restoring);
                yield 0f;
            }
            case TwinTarget _ -> {
                this.twins().forEach(twin -> restoreOther(twin, restoring));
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

    private static void restoreOn(DefinedEnemyMob target, RestoringAction restoring) {
        switch (restoring) {
            case RewindAction rewind -> target.rewind(rewind.windowTicks());
            case CleanseAction cleanse -> target.lift(cleanse.lifts());
        }
    }

    /** As {@link #restoreOn}, but a Boss turns back no health except its own. */
    private static void restoreOther(DefinedEnemyMob other, RestoringAction restoring) {
        switch (restoring) {
            case RewindAction _ when other.getRank() == Rank.BOSS -> {
            }
            case RewindAction _, CleanseAction _ -> restoreOn(other, restoring);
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
                restoreOther(other.accept(AS_DEFINED), restoring);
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
    public void spawnEnemies(SpawnEnemiesAction spawn) {
        List<DefinedEnemyMob> built = AbilitySpawnFactory.build(this.world, this.caster, spawn, this.gameTime);
        this.released(spawn, 0f);
        for (DefinedEnemyMob spawned : built) {
            if (spawn.consumesSelf()) {
                this.caster.markHatched();
                this.caster.moments().lastAbilityCast().ifPresent(spawned.moments()::inherit);
                this.world.enemies().replace(this.caster, spawned);
            } else {
                this.world.enemies().add(spawned);
            }
        }
        if (this.caster.isObserved()) {
            this.passObservationOn(built, spawn.consumesSelf());
        }
    }

    @Override
    public void split(SplitAction split) {
        List<DefinedEnemyMob> bodies = AbilitySpawnFactory.split(this.world, this.caster, split, this.gameTime);
        bodies.forEach(this.world.enemies()::add);
        if (this.caster.isObserved()) {
            this.passObservationOn(bodies, false);
        }
    }

    @Override
    public void sendInPlace(SendInPlaceAction sending) {
        // A dying caster's abilities are asked once more, and one that is dead comes back from nowhere.
        if (this.caster.isDead()) {
            return;
        }
        List<DefinedEnemyMob> others = AbilitySpawnFactory.inPlace(this.world, this.caster, sending, this.gameTime);
        others.forEach(this.world.enemies()::add);
        this.caster.appearance().errand().begin(others, sending.shieldShare());
        if (this.caster.isObserved()) {
            this.passObservationOn(others, false);
        }
    }

    /** What an observed enemy spawns is observed too; one that hatches ends its own trace in its hatchling. */
    private void passObservationOn(List<DefinedEnemyMob> built, boolean hatched) {
        List<Long> ids = built.stream().map(DefinedEnemyMob::id).toList();
        this.caster.trace().observer().report(new MobEvent.Spawned(ids, hatched));
        String via = (hatched ? "hatched-from:#" : "spawned-by:#") + this.caster.id();
        built.forEach(spawned -> this.world.enemyObservation().observe(spawned, via));
        if (hatched) {
            this.caster.trace().end("hatched-into:" + ids.stream().map(id -> "#" + id).collect(Collectors.joining(",")));
        }
    }
}
