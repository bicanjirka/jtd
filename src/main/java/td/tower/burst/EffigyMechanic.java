package td.tower.burst;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Cooldown;
import td.tower.ability.SpellCooldown;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Effigy: the Hexer throws a doll at the enemy the player casts it on, which binds it: it and the others round it are laid
 * under every hex, and it loses a share of all the health those others lose. No other node changes what the doll does.
 */
public final class EffigyMechanic implements BurstMechanic {

    static final float COOLDOWN_SECONDS = 30f;

    private static final Cooldown COOLDOWN = Cooldown.of(EffectKind.EFFIGY, COOLDOWN_SECONDS,
            WispYield.shortens("soul"));

    // Asked for every tick: kept, so asking builds nothing.
    private final Optional<SpellCooldown> cooldown = Optional.of(new SpellCooldown(COOLDOWN));
    private final float seconds;
    private final float share;
    private final float radiusCells;

    /**
     * An Effigy that holds for {@code seconds}: its enemy loses {@code share} of what every other enemy within
     * {@code radiusCells} of it loses.
     */
    public EffigyMechanic(float seconds, float share, float radiusCells) {
        this.seconds = seconds;
        this.share = share;
        this.radiusCells = radiusCells;
    }

    @Override
    public Optional<SpellCooldown> cooldown() {
        return this.cooldown;
    }

    @Override
    public Optional<BurstSpell> playerSpell() {
        return Optional.of(new BurstSpell.Effigy(this.seconds, this.share, this.radiusCells));
    }

    @Override
    public Set<Term> applies() {
        return Stream.concat(Stream.of(EffectKind.EFFIGY), HexRoster.ALL.stream().flatMap(hex -> hex.applies().stream()))
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public TermText describe() {
        return TermText.of("puts ").plus(EffectKind.DOOM).plus(", ").plus(EffectKind.BLIGHT).plus(" and ").plus(EffectKind.BACKLASH)
                .plus(" on the enemy it is cast on, anywhere in sight, and on every enemy within " + TermNumbers.cells(this.radiusCells)
                        + " of it, each as its own node gives it, whatever else the tower owns; and it binds the first for "
                        + TermNumbers.seconds(this.seconds) + ": that one also loses "
                        + TermNumbers.percent(this.share) + " of the health every other enemy round it loses, as magic ")
                .plus(TowerTerm.TRUE_DAMAGE).plus(" that goes past ").plus(EffectKind.SHIELD)
                .plus("; an enemy carries one ").plus(EffectKind.EFFIGY).plus(" at a time, and it leaves nobody ").plus(EffectKind.VULNERABLE).plus("; ").plus(COOLDOWN.words());
    }
}
