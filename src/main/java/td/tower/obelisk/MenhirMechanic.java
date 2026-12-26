package td.tower.obelisk;

import td.effect.EffectKind;
import td.enemy.Rank;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Cooldown;
import td.tower.ability.SpellCooldown;
import td.util.TickRate;

import java.util.Optional;

/**
 * Menhir: the player drops a stone like the Obelisk's own onto a path; no enemy walks into it, and the crowd behind it
 * gains Toll until it wears out or its time is over, when everyone near it takes a burst of Toll.
 */
public final class MenhirMechanic implements ObeliskMechanic {

    static final float COOLDOWN_SECONDS = 60f;
    /** What each day an enemy stood in the field takes off the cooldown, as the next begins. */
    static final float DAY_SECONDS_OFF = 1f;
    static final float SECONDS = 8f;
    static final int TICKS = Math.round(SECONDS * TickRate.TICKS_PER_SECOND);
    static final float FALL_SECONDS = 0.5f;
    /** From the cast to its landing: until then it stops nobody. */
    public static final int FALL_TICKS = Math.round(FALL_SECONDS * TickRate.TICKS_PER_SECOND);
    /** How much wear it takes to break. */
    static final float STRENGTH = 100f;
    static final int DAZE_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    /** How long its crowd waits behind it, and how far round it its burst reaches, in cells. */
    public static final float SPREAD_CELLS = 2f;
    public static final int BURST_STACKS = 5;

    private static final float CHAMPION_WEAR = 16f;

    private static final Cooldown COOLDOWN = Cooldown.of(TowerTerm.MENHIR, COOLDOWN_SECONDS, TermText.of("every "
            + TermNumbers.seconds(SunClock.DAY_TICKS / TickRate.TICKS_PER_SECOND) + " in which an enemy stood in its Obelisk's field takes "
            + TermNumbers.seconds(DAY_SECONDS_OFF) + " off"));

    // Asked for every tick: kept, so asking builds nothing.
    private final Optional<SpellCooldown> cooldown = Optional.of(new SpellCooldown(COOLDOWN));

    /** How much one enemy of {@code rank} waiting at it wears it a second: a Boss breaks it soon, the rest barely. */
    static float wearOf(Rank rank) {
        return switch (rank) {
            case BOSS -> STRENGTH;
            case CHAMPION -> CHAMPION_WEAR;
            case GRUNT, SOLDIER, VETERAN, ELITE -> 1f;
        };
    }

    @Override
    public Optional<SpellCooldown> cooldown() {
        return this.cooldown;
    }

    @Override
    public TermText describe() {
        return TermText.of("a stone dropped on a path for up to " + TermNumbers.seconds(SECONDS)
                        + ", down in " + TermNumbers.seconds(FALL_SECONDS) + "; no enemy walks into it, and the crowd behind it gains ").plus(EffectKind.TOLL)
                .plus(" as in the field; as it ends everyone within " + TermNumbers.cells(SPREAD_CELLS) + " gains "
                        + BURST_STACKS + " more; a waiting Boss breaks it soon, a Champion later; ").plus(COOLDOWN.words());
    }
}
