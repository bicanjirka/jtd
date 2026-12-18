package td.tower.sniper;

import td.effect.Effect;
import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.util.TickRate;

import java.util.Set;

/** Hollow Point's Bleed: its round makes the enemy it hits Bleed, a share of what the hit dealt for every cell it walks. */
final class HollowPointMechanic implements SniperMechanic {

    private final float sharePerCell;

    /** Bleeds {@code sharePerCell} of what the round dealt, after the target's defences, for each cell walked. */
    HollowPointMechanic(float sharePerCell) {
        this.sharePerCell = sharePerCell;
    }

    @Override
    public void react(ShotResult result, ShotActions actions) {
        if (result.firedAs(TowerTerm.HOLLOW_POINT) && !result.killed()) {
            actions.bleed(result.target(), this.sharePerCell, Effect.BLEED_TICKS);
        }
    }

    @Override
    public Set<Term> applies() {
        return Set.of(EffectKind.BLEEDING);
    }

    @Override
    public TermText describe() {
        return TermText.of("its ").plus(TowerTerm.HOLLOW_POINT).plus(" makes the enemy it hits ")
                .plus(EffectKind.BLEEDING).plus(": " + TermNumbers.percent(this.sharePerCell)
                        + " of the damage it deals a cell for "
                        + TermNumbers.seconds(Effect.BLEED_TICKS / TickRate.TICKS_PER_SECOND));
    }
}
