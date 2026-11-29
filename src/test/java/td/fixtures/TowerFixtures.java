package td.fixtures;

import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermText;
import td.tower.ComposedTower;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.TowerRecord;
import td.tower.TowerStat;
import td.tower.TowerTally;
import td.tower.aerie.AerieTower;
import td.tower.beacon.BeaconTower;
import td.tower.burst.BurstTower;
import td.tower.mortar.MortarTower;
import td.tower.obelisk.ObeliskTower;
import td.tower.scorcher.ScorcherTower;
import td.tower.sniper.SniperTower;
import td.world.GameWorld;

import java.util.List;

public final class TowerFixtures {

    private TowerFixtures() {
    }

    /**
     * A tower of {@code type} at cell {@code x}, {@code y}, built the way the game builds one and not yet on the
     * board. The way in for a test that needs any tower of a type; the typed factories below are for a test that
     * reads the tower's own queries.
     */
    public static Tower tower(TowerFactory.Type type, GameWorld world, int x, int y) {
        return TowerFactory.createTower(type, world, x, y, world.towers().priceOf(type));
    }

    public static ComposedTower<SniperTower> sniper(GameWorld world, int x, int y) {
        return TowerFactory.sniper(world, x, y, world.towers().priceOf(TowerFactory.Type.SNIPER));
    }

    public static ComposedTower<BurstTower> burst(GameWorld world, int x, int y) {
        return TowerFactory.burst(world, x, y, world.towers().priceOf(TowerFactory.Type.BURST));
    }

    public static ComposedTower<ObeliskTower> obelisk(GameWorld world, int x, int y) {
        return TowerFactory.obelisk(world, x, y, world.towers().priceOf(TowerFactory.Type.OBELISK));
    }

    public static ComposedTower<MortarTower> mortar(GameWorld world, int x, int y) {
        return TowerFactory.mortar(world, x, y, world.towers().priceOf(TowerFactory.Type.MORTAR));
    }

    public static ComposedTower<AerieTower> aerie(GameWorld world, int x, int y) {
        return TowerFactory.aerie(world, x, y, world.towers().priceOf(TowerFactory.Type.AERIE));
    }

    public static ComposedTower<ScorcherTower> scorcher(GameWorld world, int x, int y) {
        return TowerFactory.scorcher(world, x, y, world.towers().priceOf(TowerFactory.Type.SCORCHER));
    }

    public static ComposedTower<BeaconTower> beacon(GameWorld world, int x, int y) {
        return TowerFactory.beacon(world, x, y, world.towers().priceOf(TowerFactory.Type.BEACON));
    }

    /**
     * {@code tower} with {@code buff} from a neighbour, as an aura would give it: a stat changed without
     * the node that changes it in the game.
     */
    public static <T extends Tower> T buffed(T tower, GameWorld world, StatModifiers<TowerStat> buff) {
        world.towers().add(FakeTower.giving(world, 0, 0, buff));
        tower.recalculateStats();
        return tower;
    }

    /** {@code amount} more of {@code stat}, for a stat change no content makes this way. */
    public static StatModifiers<TowerStat> flat(TowerStat stat, float amount) {
        return StatModifiers.of(stat, StatModifier.flat(amount));
    }

    /** {@code stat} {@code fraction} larger, for a stat change no content makes this way. */
    public static StatModifiers<TowerStat> percent(TowerStat stat, float fraction) {
        return StatModifiers.of(stat, StatModifier.percent(fraction));
    }

    /** Sets {@code tower}'s kill count directly, skipping real damage, the way a loaded game brings it back. */
    public static void setKillCount(Tower tower, int killCount) {
        TowerRecord now = tower.record();
        TowerTally tally = TowerTally.of(now.tally().xp(), now.tally().damageDealt(), killCount);
        tower.restore(new TowerRecord(tally, now.paid(), now.use()));
    }

    /**
     * Ticks until no projectile is left, capped at 50 ticks so a test that never fires fails fast.
     */
    public static void flyProjectilesToCompletion(GameWorld world) {
        flyProjectilesToCompletion(world, 1);
    }

    /** Flies every projectile until none is left, on ticks counted from {@code firstTick}; the tick after the last. */
    public static int flyProjectilesToCompletion(GameWorld world, int firstTick) {
        int tick = firstTick;
        while (tick < firstTick + 50 && !world.projectiles().getProjectiles().isEmpty()) {
            world.projectiles().doTick(tick++);
        }
        return tick;
    }

    /** Each text as its plain words, mentions as their titles. */
    public static List<String> plain(List<TermText> texts) {
        return texts.stream().map(TermText::plain).toList();
    }
}
