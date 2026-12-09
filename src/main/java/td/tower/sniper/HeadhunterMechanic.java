package td.tower.sniper;

import td.enemy.EnemyMob;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerStat;
import td.tower.targeting.HuntedFirstSelector;

/** Headhunter: a shot at an Elite or a Champion is likelier to crit. */
final class HeadhunterMechanic implements SniperMechanic {

    private static final float BONUS_CRIT_CHANCE = 0.50f;

    @Override
    public SniperShot shape(SniperShot shot, EnemyMob target) {
        return this.hunts(target)
                ? shot.withAttack(attack -> attack.withCritChance(Math.min(1f, attack.critChance() + BONUS_CRIT_CHANCE)))
                : shot;
    }

    @Override
    public boolean hunts(EnemyMob target) {
        return HuntedFirstSelector.hunts(target.getRank());
    }

    @Override
    public TermText describe() {
        return TermText.of(TowerStat.CRIT_CHANCE).plus(" " + TermNumbers.signedPercent(BONUS_CRIT_CHANCE)
                + " against Elites and Champions");
    }
}
