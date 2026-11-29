package td.tower;

/**
 * Double dispatch over the concrete {@link Tower} types, so rendering needs no type checks. Adding
 * a method forces every visitor to handle the new tower.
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
