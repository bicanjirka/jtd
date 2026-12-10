package td.enemy;

import td.effect.AgilityShieldTemplate;
import td.effect.CrackTemplate;
import td.effect.DazeTemplate;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.EffectTemplate;
import td.effect.EnGardeTemplate;
import td.effect.HealTemplate;
import td.effect.InvisibleTemplate;
import td.effect.KneelTemplate;
import td.effect.ResolveTemplate;
import td.effect.ShieldTemplate;
import td.effect.SpellproofTemplate;
import td.effect.SprintTemplate;
import td.effect.UnyieldingTemplate;
import td.effect.WitherTemplate;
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
                case SelfTarget _ -> TermText.of("gains ").plus(effect(apply.template()));
                case RadiusTarget radius -> TermText.of("gives every other enemy within "
                        + TermNumbers.number(radius.radiusCells()) + " cells ")
                        .plus(effect(apply.template()));
            };
            case LeaveZoneAction zone -> zoneText(zone);
            case RewindAction rewind -> TermText.of(switch (rewind.target()) {
                case SelfTarget _ -> "turns its health back to what it was " + seconds(rewind.windowTicks()) + " before";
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
                        case RadiusTarget radius -> " from every other enemy within "
                                + TermNumbers.number(radius.radiusCells()) + " cells";
                    });
            case FreezeAttackersAction freeze -> TermText.of("ices over the tower that hurt it most since the last time, and one"
                    + " more for each phase after the first, for " + seconds(freeze.ticks()) + ICED_OVER);
            case CutAttackersAction cut -> TermText.of("cuts off the towers that hurt it most, one for each "
                    + TermNumbers.number(cut.agilityPerTower()) + " ").plus(EnemyStat.AGILITY).plus(" it has, up to "
                    + cut.most() + ", for " + seconds(cut.ticks()) + "; a tower cut off neither turns nor acts");
            case FreezeNearAction freeze -> TermText.of("ices over every tower within " + TermNumbers.cells(freeze.radiusCells())
                    + " for " + seconds(freeze.ticks()) + ICED_OVER);
            case SpawnEnemiesAction spawn -> spawn.consumesSelf()
                    ? TermText.of("turns into " + words.enemyName().apply(spawn.definitionId()))
                    : TermText.of("calls " + spawn.shape().members() + " " + words.enemyName().apply(spawn.definitionId())
                            + (spawn.aheadCells() > 0f ? ", " + TermNumbers.cells(spawn.aheadCells()) + " ahead" : ""));
        };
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

    private static TermText effect(EffectTemplate template) {
        return switch (template) {
            case ShieldTemplate shield -> TermText.of(EffectKind.SHIELD)
                    .plus(" of " + size(shield.points(), shield.healthShare()) + against(shield)
                            + (shield.durationTicks() == Effect.LASTING_TICKS ? " until broken" : lasting(shield.durationTicks())));
            case AgilityShieldTemplate shield -> TermText.of(EffectKind.SHIELD).plus(" of "
                    + TermNumbers.number(100f * shield.healthSharePerPoint()) + "% of its full health for each point of ")
                    .plus(EnemyStat.AGILITY).plus(" it has, until broken");
            case HealTemplate heal -> TermText.of(EffectKind.HEAL)
                    .plus(" of " + size(heal.pointsPerTick() * heal.durationTicks(), heal.healthShare()) + " over "
                            + seconds(heal.durationTicks()));
            case SprintTemplate sprint -> TermText.of(EffectKind.SPRINTING).plus(lasting(sprint.durationTicks()));
            case SpellproofTemplate spellproof -> TermText.of(EffectKind.SPELLPROOF)
                    .plus(" of " + TermNumbers.number(spellproof.stacks()) + " stacks");
            case ResolveTemplate resolve -> TermText.of(EffectKind.RESOLVE)
                    .plus(" of " + TermNumbers.number(resolve.stacks()) + " stacks" + lasting(resolve.durationTicks()));
            case UnyieldingTemplate unyielding -> TermText.of(EffectKind.UNYIELDING)
                    .plus(lasting(unyielding.durationTicks()));
            case EnGardeTemplate _ -> TermText.of("a stack of ").plus(EffectKind.EN_GARDE).plus(lasting(Effect.LASTING_TICKS));
            case InvisibleTemplate invisible -> TermText.of(EffectKind.INVISIBLE)
                    .plus(lasting(invisible.durationTicks()));
            case CrackTemplate crack -> TermText.of(EffectKind.CRACKED)
                    .plus(" of " + TermNumbers.number(crack.stacks()) + " stacks" + lasting(EffectKind.CRACKED_TICKS));
            case WitherTemplate wither -> TermText.of(EffectKind.WITHERED).plus(lasting(wither.durationTicks()));
            case DazeTemplate daze -> TermText.of(EffectKind.DAZED)
                    .plus(lasting(daze.durationTicks()) + " before tenacity");
            case KneelTemplate kneel -> TermText.of(EffectKind.KNEELING).plus(lasting(kneel.durationTicks()));
        };
    }

    /** How much it gives: {@code points}, or a share of its caster's full health. */
    private static String size(float points, float healthShare) {
        return healthShare > 0f ? TermNumbers.percent(healthShare) + " of its full health" : TermNumbers.number(points);
    }

    private static String against(ShieldTemplate shield) {
        if (shield.holdsAll()) {
            return " against all damage, even what goes past other shields,";
        }
        return shield.restrictedTo().map(restricted -> " against " + restricted.name().toLowerCase(java.util.Locale.ROOT)).orElse("");
    }

    private static String lasting(int ticks) {
        return ticks == Effect.LASTING_TICKS ? " for good" : " for " + seconds(ticks);
    }

    private static String seconds(int ticks) {
        return TermNumbers.seconds(ticks / TickRate.TICKS_PER_SECOND);
    }
}
