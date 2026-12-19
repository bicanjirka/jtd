package td.ui.tower;

import td.tower.Tower;
import td.tower.TowerVisitor;
import td.tower.ability.AbilityState;
import td.tower.aerie.AerieTower;
import td.tower.beacon.BeaconTower;
import td.tower.burst.BurstTower;
import td.tower.mortar.MortarTower;
import td.tower.mortar.ShellKind;
import td.tower.obelisk.ObeliskTower;
import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.TankLevel;
import td.tower.sniper.SniperTower;
import td.ui.render.EffectLook;
import td.ui.render.LoadedShell;
import td.ui.render.TowerGaugeDraw;

import java.util.List;

/**
 * Describes the gauge at a tower's foot: what of its inner state the Info pane shows that its art gives only as mood.
 * A tower shows one only while it tells something; each visit returns {@code null} when there is nothing to draw.
 */
final class TowerGaugeFrameBuilder implements TowerVisitor<TowerGaugeDraw.Gauge> {

    private final int gameTime;

    TowerGaugeFrameBuilder(int gameTime) {
        this.gameTime = gameTime;
    }

    /** Steady Aim's stacks; none while it holds none. */
    static TowerGaugeDraw.Gauge tally(int stacks, float fadeShare) {
        return stacks > 0 ? new TowerGaugeDraw.Tally(stacks, Math.clamp(fadeShare, 0f, 1f)) : null;
    }

    /**
     * A pip per ability in {@code abilities}; none for a tower that owns none, or while every one is ready and no enemy
     * is in range, so it waits with nothing to say.
     */
    static TowerGaugeDraw.Gauge charges(List<AbilityState> abilities, boolean seesAnEnemy, EffectLook tone) {
        if (abilities.isEmpty()) {
            return null;
        }
        Float[] fills = new Float[abilities.size()];
        boolean allReady = true;
        for (int i = 0; i < fills.length; i++) {
            fills[i] = abilities.get(i).bar().readyShare();
            allReady &= abilities.get(i).bar().isReady();
        }
        return allReady && !seesAnEnemy ? null : new TowerGaugeDraw.Charges(tone, List.of(fills));
    }

    /**
     * The whole magazine, front first, the next firing's {@code loading} shells ahead; none while it holds only Normals,
     * since plain shells tell nothing the tower's art does not.
     */
    static TowerGaugeDraw.Gauge queue(List<ShellKind> magazine, int loading) {
        LoadedShell[] shells = new LoadedShell[magazine.size()];
        boolean special = false;
        for (int i = 0; i < shells.length; i++) {
            ShellKind kind = magazine.get(i);
            special |= kind != ShellKind.NORMAL;
            shells[i] = ProjectileFrameBuilder.loadedShellOf(kind.look());
        }
        return special ? new TowerGaugeDraw.Queue(List.of(shells), Math.min(loading, shells.length)) : null;
    }

    /** How full the tank is; none while it is full and no enemy is in range, so it waits with nothing to say. */
    static TowerGaugeDraw.Gauge fill(TankLevel tank, boolean seesAnEnemy) {
        return tank.isFull() && !seesAnEnemy ? null : new TowerGaugeDraw.Fill(tank.share());
    }

    @Override
    public TowerGaugeDraw.Gauge visitSniperTower(Tower tower, SniperTower sniper) {
        return tally(sniper.steadyAimStacks(), sniper.steadyAimFadeShare());
    }

    @Override
    public TowerGaugeDraw.Gauge visitBurstTower(Tower tower, BurstTower burst) {
        return switch (burst.fork()) {
            case NONE -> null;
            case STORMCALLER -> charges(tower.abilities(), burst.seesAnEnemy(), EffectLook.ARC);
            case HEXER -> charges(tower.abilities(), burst.seesAnEnemy(), EffectLook.CURSE_DOOM);
        };
    }

    @Override
    public TowerGaugeDraw.Gauge visitMortarTower(Tower tower, MortarTower mortar) {
        return queue(mortar.magazine().shells(), mortar.loadingCount());
    }

    @Override
    public TowerGaugeDraw.Gauge visitObeliskTower(Tower tower, ObeliskTower obelisk) {
        int days = obelisk.dayNotches();
        return days > 0 ? new TowerGaugeDraw.Notches(days, obelisk.fullNotches(this.gameTime),
                obelisk.shadowRunsBackward(this.gameTime, 0.0)) : null;
    }

    @Override
    public TowerGaugeDraw.Gauge visitBeaconTower(Tower tower, BeaconTower beacon) {
        return null;
    }

    @Override
    public TowerGaugeDraw.Gauge visitAerieTower(Tower tower, AerieTower aerie) {
        return null;
    }

    @Override
    public TowerGaugeDraw.Gauge visitScorcherTower(Tower tower, ScorcherTower scorcher) {
        return fill(scorcher.tank(), scorcher.seesAnEnemy());
    }
}
