package td.tower.scorcher;

import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Cooldown;
import td.tower.ability.SpellCooldown;
import td.util.ThreadConfined;

import java.util.Arrays;
import java.util.Optional;

/**
 * Unchained: where the player casts it, the captive breaks loose and pours the tower's own fire in its own shape. Each
 * captive's spell has its own cooldown; a captive switched in starts on the whole of its own.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class UnchainedMechanic implements ScorcherMechanic {

    /** What each second of flame takes off the cooldown, over however many streams it is poured. */
    public static final float FLAME_SECONDS_OFF = 0.3f;

    private Serving serving = new Serving(ScorcherFuel.OIL, Optional.empty());

    @Override
    public void serve(ScorcherFuel fuel) {
        if (fuel != this.serving.fuel()) {
            this.serving = new Serving(fuel, fuel.breakout().map(UnchainedMechanic::cooldownOf).map(SpellCooldown::new));
        }
    }

    @Override
    public Optional<SpellCooldown> cooldown() {
        return this.serving.cooldown();
    }

    private static Cooldown cooldownOf(Breakout breakout) {
        return Cooldown.of(ScorcherSpellCaster.spell(breakout), breakout.cooldownSeconds(), shortened());
    }

    private static TermText shortened() {
        return TermText.of("each second of flame takes " + TermNumbers.seconds(FLAME_SECONDS_OFF) + " off");
    }

    @Override
    public TermText describe() {
        return TermText.of("the player sets the captive in the tank loose, one at a time: ").plus(TermText.join(", ",
                Arrays.stream(ScorcherFuel.values())
                        .flatMap(fuel -> fuel.breakout().map(UnchainedMechanic::cast).stream())
                        .toList())).plus("; ").plus(shortened());
    }

    /** The cast of the captive {@code breakout} and its cooldown; its tooltip here gives the cast's numbers. */
    private static TermText cast(Breakout breakout) {
        return TermText.of(ScorcherSpellCaster.spell(breakout), switch (breakout) {
            case DAEMON -> hunt();
            case DRAGON -> flight();
            case YETI -> whiteout();
        }).plus(" (cooldown " + TermNumbers.seconds(breakout.cooldownSeconds()) + ")");
    }

    private static TermText hunt() {
        return TermText.of("a daemon pours " + TermNumbers.times(SoulHunt.HEAT) + " the tower's ").plus(TowerTerm.FLAME)
                .plus(" into the enemy it is cast on alone, and the hunt ends if that outlives "
                        + TermNumbers.seconds(SoulHunt.STAY_SECONDS) + "; when its prey is killed it pours " + TermNumbers.percent(SoulHunt.MORE_PER_SOUL)
                        + " more, up to " + TermNumbers.percent(SoulHunt.MOST_MORE) + ", and leaps to the nearest enemy within "
                        + TermNumbers.cells(SoulHunt.LEAP_CELLS) + ", for " + TermNumbers.seconds(SoulHunt.LONGEST_SECONDS)
                        + " in all; ").plus(EffectKind.DAZED).plus(" for " + TermNumbers.seconds(SoulHunt.TERROR_SECONDS)
                        + " within " + TermNumbers.cells(SoulHunt.TERROR_CELLS) + " of where it lands");
    }

    private static TermText flight() {
        return TermText.of("a dragon flies through the tower and across the whole board, the way it is cast; each enemy within "
                        + TermNumbers.cells(DragonFlight.WIDTH_CELLS) + " of its line takes "
                        + TermNumbers.seconds(DragonFlight.POUR_SECONDS) + " of the tower's ").plus(TowerTerm.FLAME)
                .plus(" at once and ").plus(EffectKind.DAZED).plus(" for " + TermNumbers.seconds(DragonFlight.DAZE_SECONDS)
                        + "; with ").plus(TowerTerm.SCORCHED_EARTH).plus(" its whole way stays alight behind it");
    }

    private static TermText whiteout() {
        return TermText.of("a yeti's storm grows to " + TermNumbers.cells(Whiteout.LAST_REACH_CELLS) + " over "
                        + TermNumbers.seconds(Whiteout.STORM_SECONDS) + " where it is cast; every " + TermNumbers.seconds(ScorcherFuel.PULSE_SECONDS) + " it deals everyone inside the tower's ")
                .plus(TowerTerm.FLAME).plus(" as magic damage with its ").plus(EffectKind.CHILL)
                .plus("; everyone still inside as it ends gets ").plus(EffectKind.FREEZE).plus(" for up to "
                        + TermNumbers.seconds(Whiteout.MOST_FREEZE_SECONDS) + ", "
                        + TermNumbers.seconds(Whiteout.SNAP_MORE_SECONDS) + " longer with ").plus(TowerTerm.COLD_SNAP);
    }

    /** The fuel served, oil (which no captive gives) until a captive's is, and the cooldown of that captive's spell. */
    private record Serving(ScorcherFuel fuel, Optional<SpellCooldown> cooldown) {
    }
}
