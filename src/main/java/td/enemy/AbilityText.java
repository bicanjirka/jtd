package td.enemy;

import td.effect.EffectKind;
import td.stat.DisruptionAura;
import td.stat.EnemyStat;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;
import td.zone.Zone;

import java.util.function.Function;

/**
 * What an ability says: when it fires, how long it takes to cast, a colon, and what it does, every number from its own
 * data.
 */
final class AbilityText {

    private static final String ICED_OVER = "; a tower in ice neither turns nor acts";

    /** What a sentence needs from the world: enemy names by id. */
    record Words(Function<String, String> enemyName) {
    }

    private AbilityText() {
    }

    static TermText of(Ability ability, Words words) {
        return TriggerText.of(ability.trigger(), words.enemyName()).plus(rest(ability.cooldownTicks()))
                .plus(CastText.of(ability.cast()) + ": ").plus(what(ability.action(), words));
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
            case ApplyEffectAction apply -> switch (apply.target()) {
                case SelfTarget _ -> TermText.of("gains ").plus(GivenEffectText.of(apply.template()));
                case RadiusTarget radius -> TermText.of("gives every other enemy within "
                        + TermNumbers.number(radius.radiusCells()) + " cells ")
                        .plus(GivenEffectText.of(apply.template()));
                case MarchTarget _ -> TermText.of("gives itself and all it called ").plus(GivenEffectText.of(apply.template()));
                case BoardTarget _ -> TermText.of("gives every enemy on the board ").plus(GivenEffectText.of(apply.template()));
                case CalledTarget _ -> TermText.of("gives all it called ").plus(GivenEffectText.of(apply.template()));
                case TwinTarget _ -> TermText.of("gives the other half of what it broke off ").plus(GivenEffectText.of(apply.template()));
                case CallerTarget _ -> TermText.of("gives what called it ").plus(GivenEffectText.of(apply.template()));
            };
            case LeaveZoneAction zone -> zoneText(zone);
            case RewindAction rewind -> TermText.of(switch (rewind.target()) {
                case SelfTarget _ -> "turns its health back to what it was " + seconds(rewind.windowTicks()) + " before";
                case MarchTarget _ -> "turns its health and that of all it called back to what it was "
                        + seconds(rewind.windowTicks()) + " before";
                case BoardTarget _ -> "turns the health of every enemy on the board back to what it was "
                        + seconds(rewind.windowTicks()) + " before";
                case CalledTarget _ -> "turns the health of all it called back to what it was "
                        + seconds(rewind.windowTicks()) + " before";
                case TwinTarget _ -> "turns the health of the other half of what it broke off back to what it was "
                        + seconds(rewind.windowTicks()) + " before";
                case CallerTarget _ -> "turns the health of what called it back to what it was " + seconds(rewind.windowTicks()) + " before";
                case RadiusTarget radius -> "turns the health of every other enemy within "
                        + TermNumbers.number(radius.radiusCells()) + " cells back to what it was "
                        + seconds(rewind.windowTicks()) + " before";
            }).plus(", as a ").plus(EffectKind.HEAL);
            case ShoveAlliesAction shove -> {
                TermText shoves = TermText.of("shoves every other enemy within "
                        + TermNumbers.cells(shove.radiusCells()) + " " + TermNumbers.cells(shove.distanceCells())
                        + " further along its path");
                yield shove.lifts().isEmpty() ? shoves
                        : shoves.plus(", lifting ").plus(shove.lifts().describe()).plus(" from each");
            }
            case CleanseAction cleanse -> TermText.of("lifts ").plus(cleanse.lifts().describe()).plus(
                    switch (cleanse.target()) {
                        case SelfTarget _ -> " from itself";
                        case MarchTarget _ -> " from itself and all it called";
                        case BoardTarget _ -> " from every enemy on the board";
                        case CalledTarget _ -> " from all it called";
                        case TwinTarget _ -> " from the other half of what it broke off";
                        case CallerTarget _ -> " from what called it";
                        case RadiusTarget radius -> " from every other enemy within "
                                + TermNumbers.number(radius.radiusCells()) + " cells";
                    });
            case PurgeAction purge -> purge.describe();
            case AbsorbShadowAction absorbs -> TermText.of("heals by up to " + TermNumbers.percent(absorbs.most())
                    + " of its full health, less the further its shadow had run");
            case MistAction mist -> TermText.of("if it lost less than " + TermNumbers.percent(mist.enough())
                    + " of its full health on the stretch it leaves, heals its full health divided by the stretches it haunts,"
                    + " and that stretch stays in mist");
            case FreezeAttackersAction freeze -> TermText.of("ices over the tower that hurt it most since the last time, and one"
                    + " more for each phase after the first, for " + seconds(freeze.ticks()) + ICED_OVER);
            case CutAttackersAction cut -> TermText.of("cuts off the towers that hurt it most, one for each "
                    + TermNumbers.number(cut.agilityPerTower()) + " ").plus(EnemyStat.AGILITY).plus(" it has, up to "
                    + cut.most() + ", for " + seconds(cut.ticks()) + "; a tower cut off neither turns nor acts");
            case FreezeNearAction freeze -> TermText.of("ices over every tower within " + TermNumbers.cells(freeze.radiusCells())
                    + " for " + seconds(freeze.ticks()) + ICED_OVER);
            case BirthAction birth -> BirthText.of(birth, words.enemyName().apply(birth.definitionId()));
            case LightsAction lights -> lightsText(lights);
            case SignalAction signal -> signal.arms().stream().map(arm -> what(arm, words))
                    .reduce(TermText.of("signals with one of its lamps after another, the first of which it loses as phase 2 begins and"
                            + " one more as each later phase does"), (said, arm) -> said.plus("; ").plus(arm));
            case FellCalledAction _ -> TermText.of("everything it called dies with it");
        };
    }

    private static TermText lightsText(LightsAction lights) {
        return TermText.of(switch (lights) {
            case BlackoutAction blackout -> "keeps every Beacon dark, which then gives nothing, but for " + TermNumbers.percent(1f / blackout.parts())
                    + " of them more in each phase after the first, the nearest to it";
            case RelightAction _ -> "every Beacon it put out lights again";
        });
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
