package td.effect;

import td.damage.DamageUnits;
import td.stat.EnemyStat;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;

import java.util.List;
import java.util.Set;

/** What each effect kind says about itself, every number read from its rule, the interaction tables or its constants. */
final class EffectSentences {

    private EffectSentences() {
    }

    /** {@code kind}'s sentence, every number read from its rule, the interaction tables or its constants. */
    static TermText of(EffectKind kind) {
        return switch (kind) {
            case CHILL -> slowing("slows by what its source gives");
            case IRRADIATED -> TermText.of("true physical damage that halves at a steady pace; a second dose adds to what is left of the "
                    + "first; while it lasts its ").plus(EnemyStat.REGENERATION).plus(" can't rise above 0, as under ")
                    .plus(EffectKind.WITHERED);
            case AGES -> changes(TermNumbers.signed(perStack(kind, EnemyStat.TENACITY)), EnemyStat.TENACITY)
                    .plus(": what is put on it while it lasts lasts longer, and its fuel comes in stronger");
            case WITHERED -> TermText.of("while it lasts its ").plus(EnemyStat.REGENERATION)
                    .plus(" can't rise above 0, so a ").plus(EffectKind.HEAL).plus(" restores nothing");
            case BURN -> pool("magic").plus("; it adds ")
                    .plus(earned(kind)).plus(" while it lasts, and every tower can see and aim at it");
            case FREEZE -> TermText.of("stops it, keeps its abilities from firing and breaks what it is casting; it can't dodge; "
                    + "time under it shortens the next one, and walking wins that back, more slowly at higher rank");
            case SHIELD -> TermText.of("takes a hit before armor does, until it is spent or runs out; more ")
                    .plus(EnemyStat.SPIRIT).plus(" makes it hold more, shields add up, and damage over time goes past it");
            case INVISIBLE -> TermText.of("towers can't aim at it, though damage on an area still reaches it");
            case HEAL -> TermText.of("adds to its ").plus(EnemyStat.REGENERATION)
                    .plus(" while it lasts; heals from different sources add up");
            case VULNERABLE -> TermText.of("each stack: ")
                    .plus(changes(TermNumbers.signedPercent(perStack(kind, EnemyStat.PHYSICAL_DAMAGE_TAKEN)),
                            EnemyStat.PHYSICAL_DAMAGE_TAKEN, EnemyStat.MAGIC_DAMAGE_TAKEN))
                    .plus(inShares(kind));
            case REVEALED -> TermText.of("every tower can see and aim at it, and it can't gain ")
                    .plus(EffectKind.INVISIBLE);
            case POISON -> pool("physical").plus("; it adds ")
                    .plus(earned(kind)).plus(" while it lasts");
            case SCORCHED -> TermText.of("each stack: ")
                    .plus(changes(TermNumbers.signed(perStack(kind, EnemyStat.RESILIENCE)), EnemyStat.RESILIENCE))
                    .plus(counted(kind));
            case SICKENED -> TermText.of("each stack: ")
                    .plus(changes(TermNumbers.signed(perStack(kind, EnemyStat.SPIRIT)), EnemyStat.SPIRIT))
                    .plus(counted(kind));
            case SUNDERED -> stacked(kind, EnemyStat.ARMOR).plus(counted(kind));
            case EXPOSED -> TermText.of("each stack: ")
                    .plus(changes(TermNumbers.signed(perStack(kind, EnemyStat.RESILIENCE)), EnemyStat.AGILITY, EnemyStat.RESILIENCE))
                    .plus(", more and stronger crits on it").plus(inShares(kind));
            case PRIORITY -> changes(TermNumbers.signedPercent(perStack(kind, EnemyStat.PHYSICAL_DAMAGE_TAKEN)),
                    EnemyStat.PHYSICAL_DAMAGE_TAKEN, EnemyStat.MAGIC_DAMAGE_TAKEN)
                    .plus(", and a tower that picks one target picks it first, whatever state it is in, even over one about to leak");
            case DAZED -> TermText.of("stops it, keeps its abilities from firing and breaks what it is casting; it can't dodge");
            case DOOM -> TermText.of("when it ends, it takes a share of all the damage it took while it lasted, as true magic"
                    + " damage that goes past ").plus(EffectKind.SHIELD);
            case BLIGHT -> TermText.of("it brings ").plus(EffectKind.POISON)
                    .plus(", and a slow that grows to its strongest as it ends");
            case BACKLASH -> TermText.of("what its ").plus(EnemyStat.REGENERATION).plus(", a ").plus(EffectKind.HEAL)
                    .plus(" or a ").plus(EffectKind.SHIELD).plus(" would give it strikes it as magic damage instead, up to the"
                            + " points the hex holds; once they are spent the hex ends");
            case EFFIGY -> TermText.of("it also loses a share of the health every other enemy round it loses,"
                    + " as true magic damage that goes past ").plus(EffectKind.SHIELD)
                    .plus("; what it loses so is not passed on again");
            case SILENCED -> TermText.of("its abilities don't fire and what it is casting breaks; abilities on death and auras still do");
            case ANCHORED -> TermText.of("holds ").plus(EnemyStat.MOVE_SPEED)
                    .plus(" to at most " + TermNumbers.percent(1f - kind.rule().slowPerStack())
                            + " of its base, whatever raises it, and it comes back over its last "
                            + seconds(ActiveEffects.SLOW_FADE_TICKS));
            case UNRAVELED -> stacked(kind, EnemyStat.MAGIC_RESIST).plus(counted(kind));
            case TOLL -> TermText.of("grows with time in an Obelisk's field, and from its shadow; each stack: ")
                    .plus(changes(TermNumbers.signedPercent(perStack(kind, EnemyStat.PHYSICAL_DAMAGE_TAKEN)),
                            EnemyStat.PHYSICAL_DAMAGE_TAKEN, EnemyStat.MAGIC_DAMAGE_TAKEN))
                    .plus(counted(kind));
            case DRAGGED -> TermText.of("slows by as much as the field gives, deeper with every stack of ")
                    .plus(EffectKind.TOLL).plus(", and stretches what it casts as much; only the strongest slow counts");
            case DEAD_ZONE -> changes(TermNumbers.signed(kind.rule().perStack().get(EnemyStat.SPIRIT).setTo()), EnemyStat.SPIRIT)
                    .plus(", so ").plus(EnemyStat.REGENERATION).plus(", ").plus(EffectKind.HEAL).plus(" and ").plus(EffectKind.SHIELD).plus(" are worth nothing");
            case CRACKED -> TermText.of("each stack: ")
                    .plus(changes(TermNumbers.signed(DamageUnits.inPoints(perStack(kind, EnemyStat.PLATING))), EnemyStat.PLATING))
                    .plus(inShares(kind));
            case SINGED -> TermText.of("each stack: ")
                    .plus(changes(TermNumbers.signed(DamageUnits.inPoints(perStack(kind, EnemyStat.INSULATION))),
                            EnemyStat.INSULATION))
                    .plus(inShares(kind));
            case TARRED -> slowing("slows by what its source gives");
            case BLEEDING -> TermText.of("physical damage for every cell it travels, ignoring ").plus(EnemyStat.ARMOR)
                    .plus(" and ").plus(EnemyStat.PLATING).plus("; slowed or held, it never takes less than if it walked "
                            + TermNumbers.cells(Effect.BLEED_LEAST_PACE) + " a second; each one put on it runs its own time, and"
                            + " they all add up");
            case SOULFIRE -> pool("magic").plus("; it runs beside ").plus(EffectKind.BURN)
                    .plus(" and ").plus(EffectKind.POISON).plus(", adds ")
                    .plus(earned(kind)).plus(" while it lasts, and every tower can see and aim at it");
            case SPRINTING -> changes(
                    TermNumbers.signedPercent(kind.rule().perStack().get(EnemyStat.MOVE_SPEED).percentAdd()),
                    EnemyStat.MOVE_SPEED);
            case SPELLPROOF -> stacked(kind, EnemyStat.MAGIC_RESIST).plus(counted(kind));
            case RESOLVE -> TermText.of("each stack: ")
                    .plus(changes(TermNumbers.signedPercent(perStack(kind, EnemyStat.PHYSICAL_DAMAGE_TAKEN)),
                            EnemyStat.PHYSICAL_DAMAGE_TAKEN, EnemyStat.MAGIC_DAMAGE_TAKEN))
                    .plus(", as many stacks as the ally that gives it has to give; away from it they fade");
            case UNYIELDING -> TermText.join(", ", List.of(
                    changes(TermNumbers.signed(perStack(kind, EnemyStat.ARMOR)), EnemyStat.ARMOR),
                    changes(TermNumbers.signed(perStack(kind, EnemyStat.RESILIENCE)), EnemyStat.RESILIENCE),
                    changes(TermNumbers.signed(perStack(kind, EnemyStat.TENACITY)), EnemyStat.TENACITY),
                    changes(TermNumbers.signed(perStack(kind, EnemyStat.SPIRIT)), EnemyStat.SPIRIT),
                    changes(TermNumbers.signed(perStack(kind, EnemyStat.MAGIC_RESIST)), EnemyStat.MAGIC_RESIST)));
            case EN_GARDE -> TermText.of("each stack: ")
                    .plus(changes(TermNumbers.signed(perStack(kind, EnemyStat.AGILITY)), EnemyStat.AGILITY))
                    .plus(" until it dies");
            case KNEELING, SEALED -> TermText.of("it neither moves nor acts, and nothing ends it early or makes it last longer");
            case AMBERED -> slowing("slows by " + TermNumbers.percent(kind.rule().slowPerStack()) + " and makes every slow on it, its own too, "
                    + TermNumbers.percent(EffectInteractions.deepening(Set.of(kind)) - 1f) + " stronger").plus("; ")
                    .plus(changes(TermNumbers.signed(perStack(kind, EnemyStat.AGILITY)), EnemyStat.AGILITY))
                    .plus(", ").plus(changes(TermNumbers.signed(perStack(kind, EnemyStat.TENACITY)), EnemyStat.TENACITY))
                    .plus("; it holds until its carrier dies or steps off the board for others to fight in its place, "
                            + "and then falls where it stood");
            case WET -> TermText.of("a ").plus(EffectKind.FREEZE).plus(" put on it holds for "
                    + TermNumbers.times(EffectInteractions.lengthening(EffectKind.FREEZE, Set.of(kind)))
                    + " its time; no ").plus(EffectKind.HEAL).plus(" takes on it; every ground reaches it, also if it floats; and the enemies"
                    + " round it no longer harden it");
            case HASTENED -> changes(TermNumbers.times(kind.rule().perStack().get(EnemyStat.MOVE_SPEED).multiply()),
                    EnemyStat.MOVE_SPEED).plus(" and ").plus(EnemyStat.CAST_SPEED).plus("; ").plus(EffectKind.FREEZE).plus(" and ")
                    .plus(EffectKind.DAZED).plus(" still stop it");
        };
    }

    /** What every pool does with its fuel, which it deals as {@code type}. */
    private static TermText pool(String type) {
        return TermText.of("a pool of fuel that it deals in full as " + type + " damage, faster the more it holds; fuel adds up with no cap, and ")
                .plus(EnemyStat.TENACITY).plus(" shrinks what comes in");
    }

    /** {@code what}, then the rule every slow keeps. */
    private static TermText slowing(String what) {
        return TermText.of(what + "; only the strongest slow counts, and speed comes back over its last "
                + seconds(ActiveEffects.SLOW_FADE_TICKS));
    }

    /** "each stack: Armor -5", the change read from {@code kind}'s rule. */
    private static TermText stacked(EffectKind kind, EnemyStat stat) {
        return TermText.of("each stack: ").plus(changes(TermNumbers.signed(perStack(kind, stat)), stat));
    }

    /** The rule every shared count keeps: its cap and its fade. */
    private static TermText counted(EffectKind kind) {
        return TermText.of(", up to " + kind.maxStacks() + " stacks; once nothing adds more, they fade");
    }

    /** The rule every kind in shares keeps: a share from each source, each on its own clock. */
    private static TermText inShares(EffectKind kind) {
        return TermText.of(", up to " + kind.maxStacks() + " stacks; each tower keeps up its own share");
    }

    /** Each of {@code stats} named, then {@code change}: "Armor and Magic resist -5". */
    private static TermText changes(String change, EnemyStat... stats) {
        TermText named = TermText.empty();
        for (int i = 0; i < stats.length; i++) {
            named = named.plus(i == 0 ? "" : " and ").plus(stats[i]);
        }
        return named.plus(" " + change);
    }

    /** The flat per-stack modifier {@code kind} puts on {@code stat}. */
    private static float perStack(EffectKind kind, EnemyStat stat) {
        return kind.rule().perStack().get(stat).flat();
    }

    private static String seconds(int ticks) {
        return TermNumbers.seconds(ticks / TickRate.TICKS_PER_SECOND);
    }

    private static TermText earned(EffectKind pool) {
        return list(EffectInteractions.earnedBy(pool), " and ");
    }

    /** "A", "A and B", "A, B and C": mentions with {@code last} before the final one. */
    private static TermText list(List<EffectKind> kinds, String last) {
        TermText text = TermText.empty();
        for (int i = 0; i < kinds.size(); i++) {
            String separator = i == 0 ? "" : i == kinds.size() - 1 ? last : ", ";
            text = text.plus(separator).plus(kinds.get(i));
        }
        return text;
    }
}
