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
    public Optional<AbilityCharge> ability() {
        return this.serving.charge();
    }

    @Override
    public Set<Term> applies() {
        return Set.of(TowerTerm.UNCHAINED);
    }

    @Override
    public TermText describe() {
        return TermText.of("every " + Math.round(this.fuelPerUnit) + " fuel the stream pours from its tank earns a "
                        + "unit of ").plus(TowerTerm.STRAIN).plus(". Once a cast's cost is in, the captive breaks "
                        + "loose in an ").plus(TowerTerm.UNCHAINED).plus(" on the biggest crowd the tower may see, "
                        + "anywhere on the board, inside its own reach too: the enemy it may see with the most others "
                        + "it may see within " + TermNumbers.cells(LooseCaptives.CROWD_CELLS) + ". While it sees no "
                        + "enemy, the full bar waits. "
                        + "A loose captive pours the tower's ").plus(TowerTerm.FLAME).plus(" with what the tower's nodes "
                        + "put on an enemy, but none of its stream's bands. ").plus(TermText.join(". ",
                        Arrays.stream(ScorcherFuel.values())
                                .flatMap(fuel -> fuel.breakout().map(breakout -> cast(fuel, breakout)).stream())
                                .toList()));
    }

    /** What the cast of the captive {@code fuel} is drained from does, and what it costs. */
    private static TermText cast(ScorcherFuel fuel, Breakout breakout) {
        TermText with = TermText.of("With ").plus(fuel.term()).plus(", for " + breakout.cost() + " units, ");
        return with.plus(switch (breakout) {
            case HEAD -> hunt();
            case DRAGON -> flight();
            case YETI -> whiteout();
        });
    }

    private static TermText hunt() {
        return TermText.of("its head goes hunting: it lands on the weakest enemy of the crowd and pours "
                        + TermNumbers.times(SoulHunt.HEAT) + " the tower's ").plus(TowerTerm.FLAME)
                .plus(" into it alone, for " + TermNumbers.seconds(SoulHunt.STAY_SECONDS) + " at most. When its prey is "
                        + "killed, whoever killed it, it eats the soul, pours " + TermNumbers.percent(SoulHunt.MORE_PER_SOUL)
                        + " more, up to " + TermNumbers.percent(SoulHunt.MOST_MORE) + " more, and leaps to the nearest enemy "
                        + "within " + TermNumbers.cells(SoulHunt.LEAP_CELLS) + ", for "
                        + TermNumbers.seconds(SoulHunt.LONGEST_SECONDS) + " in all. Where it lands, every enemy within "
                        + TermNumbers.cells(SoulHunt.TERROR_CELLS) + " gets ").plus(EffectKind.DAZED)
                .plus(" for " + TermNumbers.seconds(SoulHunt.TERROR_SECONDS) + ", each once a hunt");
    }

    private static TermText flight() {
        return TermText.of("it flies at " + TermNumbers.number(DragonFlight.CELLS_PER_SECOND) + " cells a second "
                        + "across the whole board, from the edge behind the tower through the tower and the crowd; each "
                        + "enemy within " + TermNumbers.cells(DragonFlight.WIDTH_CELLS) + " of its line takes "
                        + TermNumbers.seconds(DragonFlight.POUR_SECONDS) + " of the tower's ").plus(TowerTerm.FLAME)
                .plus(" at once, only the first time, and ").plus(EffectKind.DAZED)
                .plus(" for " + TermNumbers.seconds(DragonFlight.DAZE_SECONDS) + "; when the tower's breath leaves a line "
                        + "of ground alight, the flight lays its patches all along its way");
    }

    private static TermText whiteout() {
        return TermText.of("it blows a ").plus(TowerTerm.WHITEOUT).plus(" over the crowd: a storm that grows from "
                        + TermNumbers.cells(Whiteout.FIRST_REACH_CELLS) + " to " + TermNumbers.cells(Whiteout.LAST_REACH_CELLS)
                        + " over " + TermNumbers.seconds(Whiteout.STORM_SECONDS) + " and every "
                        + TermNumbers.seconds(ScorcherFuel.PULSE_SECONDS) + " deals every enemy inside the tower's ")
                .plus(TowerTerm.FLAME).plus(" as magic damage, with its stream's ").plus(EffectKind.CHILL)
                .plus(". At its end it roars: every enemy still inside gets ").plus(EffectKind.FREEZE)
                .plus(" for " + TermNumbers.seconds(Whiteout.FREEZE_SECONDS_PER_GUST) + " a pulse it took, up to "
                        + TermNumbers.seconds(Whiteout.MOST_FREEZE_SECONDS) + ", and "
                        + TermNumbers.seconds(Whiteout.SNAP_MORE_SECONDS) + " longer with ").plus(TowerTerm.COLD_SNAP)
                .plus(", toward which the storm's pulses do not count");
    }

    /** The fuel it charges for, oil (which no captive gives) until a captive's is served, and that captive's charge. */
    private record Serving(ScorcherFuel fuel, Optional<AbilityCharge> charge) {
    }
}
