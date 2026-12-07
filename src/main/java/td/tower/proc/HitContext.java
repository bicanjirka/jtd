package td.tower.proc;

import td.enemy.EffectStatus;
import td.tower.TowerStats;

/**
 * One hit as the tower is about to land it, with the stats of the attack it belongs to.
 *
 * @param target      what a condition may read of whom it hits: the effects on it
 * @param kind        what kind of hit it is
 * @param focus       how far the tower's focus had built before this attack, as the tower counts it
 * @param shot        the stats of the attack this hit belongs to
 */
public record HitContext(EffectStatus target, HitKind kind, int focus, TowerStats shot) {

    /** A hit with no focus, as most towers land them. */
    public static HitContext of(EffectStatus target, HitKind kind, TowerStats shot) {
        return new HitContext(target, kind, 0, shot);
    }

    public HitContext withFocus(int focus) {
        return new HitContext(this.target, this.kind, focus, this.shot);
    }
}
