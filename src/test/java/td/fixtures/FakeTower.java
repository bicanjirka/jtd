package td.fixtures;

import td.damage.DamageType;
import td.stat.StatBreakdown;
import td.stat.StatModifiers;
import td.stat.StatPart;
import td.tower.AttackRows;
import td.tower.BuffEmitter;
import td.tower.ComposedTower;
import td.tower.FightReadout;
import td.tower.PrismMark;
import td.tower.SheetHeading;
import td.tower.Tower;
import td.tower.TowerBaseStats;
import td.tower.TowerBlueprint;
import td.tower.TowerFactory;
import td.tower.TowerKind;
import td.tower.TowerParts;
import td.tower.TowerSheetContent;
import td.tower.TowerStat;
import td.tower.TowerStatLine;
import td.tower.TowerStats;
import td.tower.TowerVisitor;
import td.tower.ability.AbilityUnits;
import td.tower.proc.Proc;
import td.tower.spell.SpellCaster;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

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
    private Optional<SpellCaster> caster = Optional.empty();
    private boolean passive;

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
        return offering(context, x, y, tree, mechanics, TowerFactory.Type.SNIPER);
    }

    private static ComposedTower<FakeTower> offering(GameWorld context, int x, int y, UpgradeTree tree,
                                                     MechanicCatalogue<Mechanic> mechanics, TowerFactory.Type type) {
        return new ComposedTower<>(new TowerBlueprint<>(type, tree, BASE, parts -> new FakeTower(context, parts, mechanics)),
                context, x, y, context.towers().priceOf(type));
    }

    /** A tower with no upgrades that gives every other tower {@code buff}, as an aura would, and doubles what each learns. */
    public static ComposedTower<FakeTower> giving(GameWorld context, int x, int y, StatModifiers<TowerStat> buff) {
        ComposedTower<FakeTower> tower = offering(context, x, y, UpgradeTree.none());
        tower.kind().given = buff;
        return tower;
    }

    /** A tower with no upgrades whose player's spell {@code caster} casts. */
    public static ComposedTower<FakeTower> casting(GameWorld context, int x, int y, SpellCaster caster) {
        return casting(context, x, y, caster, TowerFactory.Type.SNIPER);
    }

    /** The same, reporting itself as a tower of {@code type}. */
    public static ComposedTower<FakeTower> casting(GameWorld context, int x, int y, SpellCaster caster,
                                                   TowerFactory.Type type) {
        ComposedTower<FakeTower> tower = offering(context, x, y, UpgradeTree.none(), MechanicCatalogue.empty(), type);
        tower.kind().caster = Optional.of(caster);
        return tower;
    }

    /** A tower with no upgrades that never attacks, as one that only gives does. */
    public static ComposedTower<FakeTower> passive(GameWorld context, int x, int y) {
        ComposedTower<FakeTower> tower = offering(context, x, y, UpgradeTree.none());
        tower.kind().passive = true;
        return tower;
    }

    @Override
    public Optional<SpellCaster> spellCaster() {
        return this.caster;
    }

    /** A tower with no upgrades and {@code procs} of its own, as if born with them. */
    public static ComposedTower<FakeTower> bornWith(GameWorld context, int x, int y, List<Proc> procs) {
        ComposedTower<FakeTower> tower = offering(context, x, y, UpgradeTree.none());
        tower.kind().parts.arming().bornWith(procs);
        return tower;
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

    /** The mark a plain tower of the type it reports leaves, as it is visited as one. */
    @Override
    public Optional<PrismMark> prismMark() {
        return TowerFixtures.tower(TowerFactory.Type.SNIPER, this.world, 0, 0).prismMark();
    }

    /** A fake fires nothing of its own, so it aims no shot. */
    @Override
    public boolean aimsSingleShots() {
        return false;
    }

    @Override
    public boolean isPassive() {
        return this.passive;
    }

    @Override
    public String displayName() {
        return TowerFactory.Type.SNIPER.displayName();
    }

    /** Earns {@code units} of its currency, as its attack would. */
    public void earn(AbilityUnits units) {
        this.parts.abilityBars().earn(units);
    }

    @Override
    public StatModifiers<TowerStat> buffFor(Tower other) {
        return other.origin() == this.parts.hits().origin() ? StatModifiers.none() : this.given;
    }

    @Override
    public boolean emitsBuffs() {
        return !this.given.isNone();
    }

    @Override
    public float xpBonusFor(Tower earner) {
        return this.emitsBuffs() ? 1f : 0f;
    }

    @Override
    public void settle(int gameTime) {
    }

    @Override
    public void standDown(int gameTime) {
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
