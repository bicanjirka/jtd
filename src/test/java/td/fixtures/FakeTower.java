package td.fixtures;

import td.damage.DamageType;
import td.enemy.EnemyMob;
import td.stat.StatBreakdown;
import td.stat.StatModifiers;
import td.stat.StatPart;
import td.tower.AppliedEffect;
import td.tower.AttackRows;
import td.tower.BuffEmitter;
import td.tower.ComposedTower;
import td.tower.FightReadout;
import td.tower.SheetHeading;
import td.tower.Tower;
import td.tower.TowerBaseStats;
import td.tower.TowerBlueprint;
import td.tower.TowerFactory;
import td.tower.TowerKind;
import td.tower.TowerParts;
import td.tower.TowerRecord;
import td.tower.TowerSheetContent;
import td.tower.TowerStat;
import td.tower.TowerStatLine;
import td.tower.TowerStats;
import td.tower.TowerTally;
import td.tower.TowerVisitor;
import td.tower.ability.AbilityUnits;
import td.tower.proc.HitAdjustment;
import td.tower.proc.HitKind;
import td.tower.proc.Proc;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;

import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * The behaviour of a tower that does nothing on its turn, built into a real tower with test-supplied upgrades: for
 * testing what every tower shares apart from real content. A test holds the tower and reaches this through
 * {@code kind()}.
 */
public final class FakeTower implements TowerKind, TowerSheetContent, BuffEmitter {

    private static final TowerBaseStats BASE = new TowerBaseStats(10, 3f, 20);

    private final GameWorld world;
    private final TowerParts parts;
    private final OwnedMechanics<Mechanic> mechanics;
    private StatModifiers<TowerStat> given = StatModifiers.none();

    private FakeTower(GameWorld world, TowerParts parts, MechanicCatalogue<Mechanic> mechanics) {
        this.world = world;
        this.parts = parts;
        this.mechanics = new OwnedMechanics<>(mechanics);
    }

    /** Buys from {@code tree} through the real upgrade mechanism. */
    public static ComposedTower<FakeTower> offering(GameWorld context, int x, int y, UpgradeTree tree) {
        return offering(context, x, y, tree, MechanicCatalogue.empty());
    }

    /** Buys from {@code tree}, each node bringing what {@code mechanics} says it brings. */
    public static ComposedTower<FakeTower> offering(GameWorld context, int x, int y, UpgradeTree tree,
                                                    MechanicCatalogue<Mechanic> mechanics) {
        TowerFactory.Type type = TowerFactory.Type.SNIPER;
        return new ComposedTower<>(new TowerBlueprint<>(type, tree, BASE, parts -> new FakeTower(context, parts, mechanics)),
                context, x, y, context.towers().priceOf(type));
    }

    /** A tower with no upgrades that gives every other tower {@code buff}, as an Aura would. */
    public static ComposedTower<FakeTower> giving(GameWorld context, int x, int y, StatModifiers<TowerStat> buff) {
        ComposedTower<FakeTower> tower = offering(context, x, y, UpgradeTree.none());
        tower.kind().given = buff;
        return tower;
    }

    /** A tower with no upgrades and {@code procs} of its own, as if born with them. */
    public static ComposedTower<FakeTower> bornWith(GameWorld context, int x, int y, List<Proc> procs) {
        ComposedTower<FakeTower> tower = offering(context, x, y, UpgradeTree.none());
        tower.kind().parts.arming().bornWith(procs);
        return tower;
    }

    /** Sets {@code tower}'s kill count directly, skipping real damage, the way a loaded game brings it back. */
    public static void setKillCount(Tower tower, int killCount) {
        TowerRecord now = tower.record();
        TowerTally tally = TowerTally.of(now.tally().xp(), now.tally().damageDealt(), killCount);
        tower.restore(new TowerRecord(tally, now.paid(), now.use()));
    }

    @Override
    public OwnedMechanics<Mechanic> ownedMechanics() {
        return this.mechanics;
    }

    @Override
    public TowerSheetContent sheet() {
        return this;
    }

    @Override
    public BuffEmitter emitter() {
        return this;
    }

    @Override
    public boolean isPassive() {
        return false;
    }

    @Override
    public String displayName() {
        return TowerFactory.Type.SNIPER.displayName();
    }

    /** Earns {@code units} of its currency, as its attack would. */
    public void earn(AbilityUnits units) {
        this.parts.abilityBars().earn(units);
    }

    /** Tries every ability whose cost is in, as its tick would; {@code cast} says whether one found a target. */
    public void castReady(Predicate<Mechanic> cast) {
        this.parts.abilityBars().castReady(this.mechanics.all(), cast);
    }

    @Override
    public StatModifiers<TowerStat> buffFor(Tower other) {
        return other.origin() == this.parts.hits().origin() ? StatModifiers.none() : this.given;
    }

    @Override
    public boolean emitsBuffs() {
        return !this.given.isNone();
    }

    /** Its focus now stands at {@code steps}, as its attacks would have built it. */
    public void focusOn(int steps) {
        this.parts.published().holdFocus(steps);
    }

    /** What its hit bonuses add to a plain hit on {@code target} fired under {@code focus}. */
    public HitAdjustment hitOn(EnemyMob target, int focus) {
        return this.parts.arming().adjustment(target, HitKind.DIRECT, 1f, this.parts.published().stats(), focus, false);
    }

    /** Tells its procs it landed a plain hit on {@code target}, as an attack would. */
    public void reportHit(EnemyMob target) {
        this.parts.arming().report(target, HitKind.DIRECT, false, false);
    }

    @Override
    public void act(int gameTime) {
    }

    @Override
    public void endFight() {
    }

    @Override
    public List<TowerStatLine> attackRows(AttackRows rows, TowerStats stats, Function<TowerStat, List<StatPart>> parts) {
        return rows.byHit(DamageType.PHYSICAL, stats, parts);
    }

    @Override
    public Set<TowerStat> unlistedRows() {
        return Set.of();
    }

    @Override
    public SheetHeading heading() {
        return SheetHeading.of("", "");
    }

    @Override
    public List<AppliedEffect> baseApplies() {
        return List.of();
    }

    @Override
    public FightReadout readout(Function<TowerStat, StatBreakdown> live) {
        return FightReadout.none();
    }

    /** Visited as a plain tower of the type it reports, standing in its cell. */
    @Override
    public <R> R accept(Tower tower, TowerVisitor<R> visitor) {
        int cell = this.parts.site().cellPixels();
        return TowerFixtures.tower(tower.getType(), this.world, tower.getBoardX() / cell, tower.getBoardY() / cell)
                .accept(visitor);
    }
}
