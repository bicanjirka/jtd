package td.tower.beacon;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Cooldown;
import td.tower.ability.SpellCooldown;
import td.util.TickRate;

import java.util.Optional;
import java.util.Set;

/** Lightfall: the player throws the Beacon's light anywhere for a while. */
public final class LightfallMechanic implements BeaconMechanic {

    static final float COOLDOWN_SECONDS = 35f;
    /** What each tower in its own light, the Beacon too, takes off the cooldown as that starts. */
    public static final float LIT_SECONDS_OFF = 1f;
    /** How long a thrown light stands. */
    static final int TICKS = Math.round(5f * TickRate.TICKS_PER_SECOND);

    private static final Cooldown COOLDOWN = Cooldown.of(TowerTerm.LIGHTFALL, COOLDOWN_SECONDS, TermText.of(
            "each tower in its own light, itself too, takes " + TermNumbers.seconds(LIT_SECONDS_OFF) + " off as it starts"));

    // Asked for every tick: kept, so asking builds nothing.
    private final Optional<SpellCooldown> cooldown = Optional.of(new SpellCooldown(COOLDOWN));

    @Override
    public Optional<SpellCooldown> cooldown() {
        return this.cooldown;
    }

    @Override
    public Set<Term> applies() {
        return Set.of(TowerTerm.LIT, EffectKind.REVEALED);
    }

    @Override
    public TermText describe() {
        return TermText.of("throws its ").plus(TowerTerm.LIGHT)
                .plus(" where the player casts it, for " + TermNumbers.seconds(TICKS / TickRate.TICKS_PER_SECOND)
                        + "; its beam, its watch and its lessons stay with the Beacon; ").plus(COOLDOWN.words());
    }
}
