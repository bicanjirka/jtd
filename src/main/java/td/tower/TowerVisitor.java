package td.tower;

import td.tower.cinder.CinderTower;
import td.tower.pulse.PulseTower;
import td.tower.seeker.SeekerTower;
import td.tower.sniper.SniperTower;
import td.tower.splash.SplashTower;

/**
 * Double dispatch over the kinds of tower, so rendering needs no type checks: each method is handed the tower and
 * its kind's behaviour, whose own state it reads. Adding a method forces every visitor to handle the new kind.
 */
public interface TowerVisitor<R> {
    R visitSniperTower(Tower tower, SniperTower sniper);

    R visitSplashTower(Tower tower, SplashTower splash);

    R visitPulseTower(Tower tower, PulseTower pulse);

    R visitAuraTower(Tower tower, AuraTower aura);

    R visitMortarTower(Tower tower, MortarTower mortar);

    R visitSeekerTower(Tower tower, SeekerTower seeker);

    R visitCinderTower(Tower tower, CinderTower cinder);
}
