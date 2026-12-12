package td.enemy;

import td.effect.EffectKind;
import td.stat.DisruptionAura;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;
import td.zone.Zone;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * What an ability says: when it fires, how long it takes to cast, a colon, and what it does, every number from its own
 * data.
 */
final class AbilityText {

    static final String ICED_OVER = "; a tower in ice neither turns nor acts";

    /**
     * What a sentence needs from the world: enemy names by id, and where the squads its enemy calls come in, as its
     * mechanics say.
     */
    record Words(Function<String, String> enemyName, String squadsCome) {

        /** Where a squad comes in unless a mechanic of its caller says otherwise. */
        static final String LANE_START = "to where its lane begins";

        Words(Function<String, String> enemyName) {
            this(enemyName, LANE_START);
        }
    }

    private AbilityText() {
    }

    static TermText of(Ability ability, Words words) {
        return TriggerText.of(ability.trigger(), words.enemyName()).plus(in(ability.phases())).plus(rest(ability.cooldownTicks()))
                .plus(CastText.of(ability.cast()) + ": ").plus(what(ability.action(), words));
    }

    /** What {@code arm} of a signal does. */
    static TermText of(SignalArm arm) {
        return what(arm, new Words(id -> id));
    }

    private static String in(PhaseSpan phases) {
        return phases.equals(PhaseSpan.all()) ? "" : ", " + phases.told();
    }

    /** How long it rests after answering, when it does. */
    private static String rest(int cooldownTicks) {
        return cooldownTicks == 0 ? "" : ", at most once every " + seconds(cooldownTicks);
    }

    /** A Jammer's disruption, as the trait the player sees. */
    static TermText jam(DisruptionAura aura) {
        return TermText.of("towers within " + TermNumbers.cells(aura.radiusCells()) + ": Fire rate "
                + TermNumbers.signedPercent(-aura.attackSpeedPenalty()) + ", Range "
                + TermNumbers.signed(-aura.rangePenaltyCells()) + " cells");
    }

    private static TermText what(AbilityAction action, Words words) {
        return switch (action) {
            case ApplyEffectAction apply -> (switch (apply.target()) {
                case SelfTarget _ -> TermText.of("gains ");
                case RadiusTarget _, BoundTarget _ -> TermText.of("gives " + TargetText.of(apply.target()) + " ");
            }).plus(GivenEffectText.of(apply.template()));
            case LeaveZoneAction zone -> zoneText(zone);
            case RewindAction rewind -> TermText.of("turns " + TargetText.healthOf(rewind.target()) + " back to what it was "
                    + seconds(rewind.windowTicks()) + " before, as a ").plus(EffectKind.HEAL);
            case TurnBackTimeAction turning -> TermText.of((turning.still().isEmpty() ? "" : "while the game stands still, ")
                    + "turns every other enemy on the board back to where it stood " + seconds(turning.windowTicks())
                    + " before, and every one, itself too, to the health it had, as a ").plus(EffectKind.HEAL)
                    .plus(", and raises those killed since, unpaid" + (turning.target().evenInDaylight() ? ", whatever daylight it stands in" : ""));
            case ShoveAlliesAction shove -> {
                TermText shoves = TermText.of("shoves every other enemy within "
                        + TermNumbers.cells(shove.radiusCells()) + " " + TermNumbers.cells(shove.distanceCells())
                        + " further along its path");
                yield shove.lifts().isEmpty() ? shoves
                        : shoves.plus(", lifting ").plus(shove.lifts().describe()).plus(" from each");
            }
            case CleanseAction cleanse -> TermText.of("lifts ").plus(cleanse.lifts().describe())
                    .plus(" from " + TargetText.of(cleanse.target()));
            case MechanicAction set -> set.mechanic().says().plus(brought(set.mechanic().brings(), words));
            case FreezeNearAction freeze -> TermText.of("ices over every tower within " + TermNumbers.cells(freeze.radiusCells())
                    + " for " + seconds(freeze.ticks()) + ICED_OVER);
            case BirthAction birth -> BirthText.of(birth, words.enemyName().apply(birth.definitionId()), words.squadsCome());
            case FellCalledAction _ -> TermText.of("everything it called dies with it");
        };
    }

    /** Whether {@code action} sets off a mechanic that says itself on the sheet, so the ability need not. */
    static boolean saidByItsMechanic(AbilityAction action) {
        return switch (action) {
            case MechanicAction set -> set.mechanic().entry().isPresent();
            case ApplyEffectAction _, BirthAction _, LeaveZoneAction _, ShoveAlliesAction _, RestoringAction _, FreezeNearAction _,
                 FellCalledAction _, SignalArm _ -> false;
        };
    }

    /** The enemies a mechanic brings, by name, so the sheet says what comes. */
    static String brought(List<String> ids, Words words) {
        return ids.isEmpty() ? "" : " (" + ids.stream().map(words.enemyName()).collect(Collectors.joining(", ")) + ")";
    }

    private static TermText zoneText(LeaveZoneAction zone) {
        String reach = TermNumbers.cells(zone.radiusCells());
        String lasts = zone.lifetimeTicks() == Zone.UNTIL_WAVE_END ? "until the wave is over"
                : "for " + seconds(zone.lifetimeTicks());
        return switch (zone.kind()) {
            case HEALING_GROUND -> TermText.of("leaves ground " + reach + " wide that gives enemies on it ")
                    .plus(EffectKind.HEAL).plus(" of " + TermNumbers.number(zone.power() * TickRate.TICKS_PER_SECOND)
                            + " a second, " + lasts);
            case HASTE_GROUND -> TermText.of("leaves ground " + reach + " wide that gives enemies on it ")
                    .plus(EffectKind.HASTENED).plus(", " + lasts);
            case WARD_MINE -> TermText.of("lays a mine " + reach + " wide that gives the first enemy to step on it a ")
                    .plus(EffectKind.SHIELD).plus(" of " + TermNumbers.number(zone.power()) + ", " + lasts);
            case BLINDING_FIELD -> TermText.of("blinds the towers within " + reach + ": "
                    + TermNumbers.percent(zone.onTowers().missChance()) + " miss chance, " + lasts);
            case JAMMING_FIELD -> TermText.of("jams the towers within " + reach + ": Fire rate "
                    + TermNumbers.signedPercent(-zone.onTowers().attackSpeed()) + ", Range "
                    + TermNumbers.signed(-zone.onTowers().rangeCells()) + " cells, " + lasts);
            case HARDENING_GROUND -> TermText.of("leaves ground " + reach + " wide that gives enemies on it ")
                    .plus(EffectKind.HEAL).plus(" of " + TermNumbers.number(zone.power() * TickRate.TICKS_PER_SECOND)
                            + " a second and ").plus(EffectKind.SPELLPROOF).plus(", " + lasts);
            case RAIN -> TermText.of("leaves rain " + reach + " wide that gives enemies in it ")
                    .plus(EffectKind.HEAL).plus(" of " + TermNumbers.number(zone.power() * TickRate.TICKS_PER_SECOND)
                            + " a second and puts out their ").plus(EffectKind.BURN).plus(", " + lasts);
            case PARCEL -> TermText.of("drops a parcel " + reach + " wide that gives the first enemy to step on it ")
                    .plus(EffectKind.SPRINTING).plus(" for " + seconds(Math.round(zone.power())) + ", " + lasts);
        };
    }

    private static String seconds(int ticks) {
        return TermNumbers.seconds(ticks / TickRate.TICKS_PER_SECOND);
    }
}
