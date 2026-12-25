package td.tower.sniper;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Cooldown;
import td.tower.ability.SpellCooldown;
import td.util.TickRate;

import java.util.Optional;

/**
 * Long Shot: where the player casts it, the rifle falls silent and aims at one enemy in sight anywhere, then fires one
 * shot that hurts it many times over and everyone near its line for a share.
 */
final class LongShotMechanic implements SniperMechanic {

    static final float COOLDOWN_SECONDS = 30f;
    /** What each bullet that hits takes off the cooldown, a hop and a spell's own too; a critical one takes more. */
    static final float HIT_SECONDS_OFF = 0.1f;
    static final float CRIT_SECONDS_OFF = 0.2f;
    private static final Cooldown COOLDOWN = Cooldown.of(TowerTerm.LONG_SHOT, COOLDOWN_SECONDS, TermText.of("each bullet that hits takes "
            + TermNumbers.seconds(HIT_SECONDS_OFF) + " off, a critical one " + TermNumbers.seconds(CRIT_SECONDS_OFF)));

    private final LongShot shot;
    // Asked for every tick: kept, so asking builds nothing.
    private final Optional<LongShot> owned;
    private final Optional<SpellCooldown> cooldown = Optional.of(new SpellCooldown(COOLDOWN));

    /** Aims and deals as {@code shot} says. */
    LongShotMechanic(LongShot shot) {
        this.shot = shot;
        this.owned = Optional.of(shot);
    }

    @Override
    public Optional<SpellCooldown> cooldown() {
        return this.cooldown;
    }

    @Override
    public Optional<LongShot> longShot() {
        return this.owned;
    }

    @Override
    public void react(ShotResult result, ShotActions actions) {
        if (result.firedAs(TowerTerm.LONG_SHOT)) {
            actions.strikeAlong(this.shot.lineShare(), this.shot.widthCells());
        }
    }

    @Override
    public TermText describe() {
        return TermText.of("aims for " + TermNumbers.seconds(this.shot.aimTicks() / TickRate.TICKS_PER_SECOND)
                        + " at the enemy it is cast on, in sight anywhere, then hits it for "
                        + TermNumbers.times(this.shot.damageFactor()) + " the shot's damage, and every other enemy in sight"
                        + " within " + TermNumbers.cells(this.shot.widthCells()) + " of its line for "
                        + TermNumbers.percent(this.shot.lineShare()) + " of that; if the tower is iced over, or the enemy dies or hides, the aim breaks and the cooldown does not start; ")
                .plus(COOLDOWN.words());
    }
}
