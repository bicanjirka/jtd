package td.tower;

import td.tower.aerie.AerieTower;
import td.tower.beacon.BeaconTower;
import td.tower.burst.BurstTower;
import td.tower.mortar.MortarTower;
import td.tower.obelisk.ObeliskTower;
import td.tower.scorcher.ScorcherTower;
import td.tower.sniper.SniperTower;

import java.util.Optional;

/**
 * Double dispatch over the kinds of tower, so rendering needs no type checks: each method is handed the tower and
 * its kind's behaviour, whose own state it reads. Adding a method forces every visitor to handle the new kind.
 */
public interface TowerVisitor<R> {
    R visitSniperTower(Tower tower, SniperTower sniper);

    R visitBurstTower(Tower tower, BurstTower burst);

    R visitObeliskTower(Tower tower, ObeliskTower obelisk);

    R visitBeaconTower(Tower tower, BeaconTower beacon);

    R visitMortarTower(Tower tower, MortarTower mortar);

    R visitAerieTower(Tower tower, AerieTower aerie);

    R visitScorcherTower(Tower tower, ScorcherTower scorcher);

    /** {@code tower}'s kind, when it is a Beacon. */
    static Optional<BeaconTower> beaconOf(Tower tower) {
        return tower.accept(KindOf.BEACON);
    }

    /** {@code tower}'s kind, when it is a Mortar. */
    static Optional<MortarTower> mortarOf(Tower tower) {
        return tower.accept(KindOf.MORTAR);
    }

    /** {@code tower}'s kind, when it is a Scorcher. */
    static Optional<ScorcherTower> scorcherOf(Tower tower) {
        return tower.accept(KindOf.SCORCHER);
    }

    /** The visitors that find one kind among towers, made once. */
    final class KindOf {
        private static final TowerVisitor<Optional<BeaconTower>> BEACON = new TowerVisitor<>() {
            @Override
            public Optional<BeaconTower> visitSniperTower(Tower tower, SniperTower sniper) {
                return Optional.empty();
            }

            @Override
            public Optional<BeaconTower> visitBurstTower(Tower tower, BurstTower burst) {
                return Optional.empty();
            }

            @Override
            public Optional<BeaconTower> visitObeliskTower(Tower tower, ObeliskTower obelisk) {
                return Optional.empty();
            }

            @Override
            public Optional<BeaconTower> visitBeaconTower(Tower tower, BeaconTower beacon) {
                return Optional.of(beacon);
            }

            @Override
            public Optional<BeaconTower> visitMortarTower(Tower tower, MortarTower mortar) {
                return Optional.empty();
            }

            @Override
            public Optional<BeaconTower> visitAerieTower(Tower tower, AerieTower aerie) {
                return Optional.empty();
            }

            @Override
            public Optional<BeaconTower> visitScorcherTower(Tower tower, ScorcherTower scorcher) {
                return Optional.empty();
            }
        };

        private static final TowerVisitor<Optional<MortarTower>> MORTAR = new TowerVisitor<>() {
            @Override
            public Optional<MortarTower> visitSniperTower(Tower tower, SniperTower sniper) {
                return Optional.empty();
            }

            @Override
            public Optional<MortarTower> visitBurstTower(Tower tower, BurstTower burst) {
                return Optional.empty();
            }

            @Override
            public Optional<MortarTower> visitObeliskTower(Tower tower, ObeliskTower obelisk) {
                return Optional.empty();
            }

            @Override
            public Optional<MortarTower> visitBeaconTower(Tower tower, BeaconTower beacon) {
                return Optional.empty();
            }

            @Override
            public Optional<MortarTower> visitMortarTower(Tower tower, MortarTower mortar) {
                return Optional.of(mortar);
            }

            @Override
            public Optional<MortarTower> visitAerieTower(Tower tower, AerieTower aerie) {
                return Optional.empty();
            }

            @Override
            public Optional<MortarTower> visitScorcherTower(Tower tower, ScorcherTower scorcher) {
                return Optional.empty();
            }
        };

        private static final TowerVisitor<Optional<ScorcherTower>> SCORCHER = new TowerVisitor<>() {
            @Override
            public Optional<ScorcherTower> visitSniperTower(Tower tower, SniperTower sniper) {
                return Optional.empty();
            }

            @Override
            public Optional<ScorcherTower> visitBurstTower(Tower tower, BurstTower burst) {
                return Optional.empty();
            }

            @Override
            public Optional<ScorcherTower> visitObeliskTower(Tower tower, ObeliskTower obelisk) {
                return Optional.empty();
            }

            @Override
            public Optional<ScorcherTower> visitBeaconTower(Tower tower, BeaconTower beacon) {
                return Optional.empty();
            }

            @Override
            public Optional<ScorcherTower> visitMortarTower(Tower tower, MortarTower mortar) {
                return Optional.empty();
            }

            @Override
            public Optional<ScorcherTower> visitAerieTower(Tower tower, AerieTower aerie) {
                return Optional.empty();
            }

            @Override
            public Optional<ScorcherTower> visitScorcherTower(Tower tower, ScorcherTower scorcher) {
                return Optional.of(scorcher);
            }
        };

        private KindOf() {
        }
    }
}
