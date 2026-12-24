package td.tower.scorcher;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Ability;
import td.tower.ability.AbilityCharge;
import td.tower.ability.AbilityUnits;
import td.util.ThreadConfined;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

/**
 * Unchained: the fuel the stream burns charges a bar, and once a cast's cost is in, the captive breaks loose over the
 * biggest crowd the tower may see and pours the tower's own fire in its own shape. Each captive's cast costs its own; a
 * captive switched in starts the bar over, as a new wave does.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class UnchainedMechanic implements ScorcherMechanic {

    /** The fuel from the tank that earns one unit of Strain. */
    public static final float FUEL_PER_UNIT = 160f;

    private final float fuelPerUnit;
    // Earned on the game loop; a save reads the charge from any thread, so the fuel and its charge are one value
    // replaced whole.
    private volatile Serving serving = new Serving(ScorcherFuel.OIL, Optional.empty());

    /** Unchained whose bar earns a unit of Strain for every {@code fuelPerUnit} fuel the stream draws from its tank. */
    public UnchainedMechanic(float fuelPerUnit) {
        this.fuelPerUnit = fuelPerUnit;
    }

    @Override
    public void serve(ScorcherFuel fuel) {
        if (fuel != this.serving.fuel()) {
            this.serving = new Serving(fuel, fuel.breakout().map(breakout -> new AbilityCharge(
                    Ability.of(TowerTerm.UNCHAINED, TowerTerm.STRAIN, breakout.cost()).castByPlayer())));
        }
    }

    @Override
    public void burned(float fuel, int gameTime) {
        this.serving.charge().ifPresent(bar -> bar.earn(AbilityUnits.of(fuel / this.fuelPerUnit), gameTime));
    }

    @Override
    public boolean breaksLoose() {
        return true;
    }

    @Override
    public boolean chargesFor(Breakout captive) {
        return this.serving.fuel().breakout().filter(captive::equals).isPresent();
    }

    @Override
    public Optional<AbilityCharge> ability() {
        return this.serving.charge();
    }

    @Override
    public Set<Term> applies() {
        return Set.of(TowerTerm.UNCHAINED);
    }

    @Override
    public TermText describe() {
        return TermText.of("every " + Math.round(this.fuelPerUnit) + " fuel the stream pours from its tank earns a ")
                .plus(TowerTerm.STRAIN).plus("; the player sets the captive in the tank loose, one at a time: ").plus(TermText.join(", ",
                        Arrays.stream(ScorcherFuel.values())
                                .flatMap(fuel -> fuel.breakout().map(UnchainedMechanic::cast).stream())
                                .toList()));
    }

    /** The cast of the captive {@code breakout} and what it costs; its tooltip here gives the cast's numbers. */
    private static TermText cast(Breakout breakout) {
        return TermText.of(ScorcherSpellCaster.spell(breakout), switch (breakout) {
            case DAEMON -> hunt();
            case DRAGON -> flight();
            case YETI -> whiteout();
        }).plus(" costs " + breakout.cost());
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
                        + TermNumbers.seconds(Whiteout.STORM_SECONDS) + " where it is cast, dealing the tower's ")
                .plus(TowerTerm.FLAME).plus(" as magic damage with its ").plus(EffectKind.CHILL)
                .plus("; everyone still inside as it ends gets ").plus(EffectKind.FREEZE).plus(" for up to "
                        + TermNumbers.seconds(Whiteout.MOST_FREEZE_SECONDS) + ", "
                        + TermNumbers.seconds(Whiteout.SNAP_MORE_SECONDS) + " longer with ").plus(TowerTerm.COLD_SNAP);
    }

    /** The fuel it charges for, oil (which no captive gives) until a captive's is served, and that captive's charge. */
    private record Serving(ScorcherFuel fuel, Optional<AbilityCharge> charge) {
    }
}
