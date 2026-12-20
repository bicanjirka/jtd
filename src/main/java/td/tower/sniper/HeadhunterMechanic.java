package td.tower.sniper;

import td.enemy.EnemyMob;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerBuffState;
import td.tower.TowerTerm;
import td.tower.targeting.HuntedFirstSelector;
import td.util.ThreadConfined;

import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Headhunter's Grudge: each hit of its Sniper on a hunted enemy that does not crit, a hop's or one in passing too, adds
 * to the damage its shots deal, up to a most; the first crit of a shot it aimed, at anyone, carries it and spends it
 * all. A hop carries the Grudge its shot was fired with and never spends it: the enemy it lands on is not one the
 * Sniper chose. A new wave renews the mechanic, which ends it.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class HeadhunterMechanic implements SniperMechanic {

    private final float step;
    private final float most;
    // The damage it adds now, a share of the shot's.
    private float grudge;

    /** Adds {@code step} of a shot's damage a hit, up to {@code most}. */
    HeadhunterMechanic(float step, float most) {
        this.step = step;
        this.most = most;
    }

    @Override
    public SniperShot shape(SniperShot shot, EnemyMob target) {
        return this.grudge > 0f ? shot.scaledBy(1f + this.grudge) : shot;
    }

    @Override
    public boolean hunts(EnemyMob target) {
        return HuntedFirstSelector.hunts(target.getRank());
    }

    @Override
    public OptionalDouble grudgeShare() {
        return OptionalDouble.of(this.grudge / this.most);
    }

    @Override
    public void react(ShotResult result, ShotActions actions) {
        if (result.critical()) {
            this.grudge = result.hop() ? this.grudge : 0f;
        } else if (this.hunts(result.target())) {
            this.grudge = Math.min(this.most, this.grudge + this.step);
        }
    }

    @Override
    public Optional<TowerBuffState> condition() {
        if (this.grudge <= 0f) {
            return Optional.empty();
        }
        return Optional.of(TowerBuffState.of(TowerTerm.GRUDGE, TermText.of(TermNumbers.signedPercent(this.grudge)
                + " damage, up to " + TermNumbers.signedPercent(this.most) + ", until a shot it aimed crits")));
    }

    @Override
    public TermText describe() {
        return TermText.of("each hit on an Elite, a Champion or a Boss that does not crit adds "
                + TermNumbers.signedPercent(this.step) + " damage to its ").plus(TowerTerm.GRUDGE)
                .plus(", up to " + TermNumbers.signedPercent(this.most)
                        + "; the first crit of a shot it aimed, at any enemy, spends it all");
    }
}
