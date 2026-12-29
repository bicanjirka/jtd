package td.effect;

import td.damage.DamageUnits;
import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.Side;
import td.term.Term;
import td.term.TermText;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Every kind of effect, each one row: its {@link EffectRule}, which every classification method reads. */
public enum EffectKind implements Term {
    CHILL("Chill", EffectRule.of(EffectCategory.SOFT_CC)),
    BURN("Burn", EffectRule.of(EffectCategory.DAMAGE_OVER_TIME).asAPool()
            .perStack(EnemyStat.STEALTH, StatModifier.setTo(0f)).tagged(EffectTag.BURNING)),
    FREEZE("Freeze", EffectRule.of(EffectCategory.HARD_CC)
            .perStack(EnemyStat.MOVE_SPEED, StatModifier.setTo(0f)).perStack(EnemyStat.AGILITY, StatModifier.capAtShareOfBase(0f))
            .tagged(EffectTag.STOPS, EffectTag.NOT_RENEWED)),
    SHIELD("Shield", EffectRule.of(EffectCategory.RESTORATIVE).inShares().helpsCarrier()),
    INVISIBLE("Invisibility", EffectRule.of(EffectCategory.STEALTH).perStack(EnemyStat.STEALTH, StatModifier.setTo(1f)).helpsCarrier()),
    HEAL("Heal", EffectRule.of(EffectCategory.RESTORATIVE).inShares().helpsCarrier()),
    /** Each stack, one per source, takes extra damage of either type. */
    VULNERABLE("Vulnerable", EffectRule.of(EffectCategory.DEBUFF).inSharesUpTo(3)
            .perStack(EnemyStat.PHYSICAL_DAMAGE_TAKEN, 0.15f).perStack(EnemyStat.MAGIC_DAMAGE_TAKEN, 0.15f)),
    REVEALED("Reveal", EffectRule.of(EffectCategory.STEALTH)
            .perStack(EnemyStat.STEALTH, StatModifier.setTo(0f))),
    POISON("Poison", EffectRule.of(EffectCategory.DAMAGE_OVER_TIME).asAPool()),
    /** The lasting mark of burning: each stack lowers resilience by one. */
    SCORCHED("Scorch", EffectRule.of(EffectCategory.DEBUFF).countingUpTo(200)
            .perStack(EnemyStat.RESILIENCE, -1f)),
    /** The lasting mark of poison: each stack lowers spirit by one. */
    SICKENED("Sicken", EffectRule.of(EffectCategory.DEBUFF).countingUpTo(200)
            .perStack(EnemyStat.SPIRIT, -1f)),
    /** Each stack lowers armor by five. */
    SUNDERED("Sunder", EffectRule.of(EffectCategory.DEBUFF).countingUpTo(EffectKind.MOST_DEFENCE_STACKS)
            .perStack(EnemyStat.ARMOR, -5f)),
    /** Each stack, one per source, takes agility and resilience: it dodges less, and crits come more often and hit harder. */
    EXPOSED("Expose", EffectRule.of(EffectCategory.SPOTTED).inSharesUpTo(3)
            .perStack(EnemyStat.AGILITY, -25f).perStack(EnemyStat.RESILIENCE, -25f)),
    /** Takes extra damage from every tower, and single-target towers aim at it. */
    PRIORITY("Priority", EffectRule.of(EffectCategory.SPOTTED)
            .perStack(EnemyStat.PHYSICAL_DAMAGE_TAKEN, 0.3f).perStack(EnemyStat.MAGIC_DAMAGE_TAKEN, 0.3f)),
    /** Stops the enemy and its abilities, like a freeze. */
    DAZED("Daze", EffectRule.of(EffectCategory.HARD_CC).perStack(EnemyStat.MOVE_SPEED, StatModifier.setTo(0f))
            .perStack(EnemyStat.AGILITY, StatModifier.capAtShareOfBase(0f)).tagged(EffectTag.STOPS)),
    /** When it ends, the target takes a share of all the damage it took while it lasted. */
    DOOM("Doom", EffectRule.of(EffectCategory.HEX)),
    /** The target is poisoned for as long as it lasts. */
    BLIGHT("Blight", EffectRule.of(EffectCategory.HEX)),
    /** Heals and shields it receives are dealt to it as damage instead. */
    BACKLASH("Backlash", EffectRule.of(EffectCategory.HEX)),
    /** It also loses a share of what the enemies round it lose: a spell of its own, no hex. */
    EFFIGY("Effigy", EffectRule.of(EffectCategory.DAMAGE_OVER_TIME)),
    /** Its abilities don't fire; death abilities and auras still do. */
    SILENCED("Silence", EffectRule.of(EffectCategory.SOFT_CC).tagged(EffectTag.STOPS_CASTS)),
    /** Its speed is held to a share of its base, whatever raises it. */
    ANCHORED("Anchor", EffectRule.of(EffectCategory.SOFT_CC)
            .slowingBy(0.25f).tagged(EffectTag.SPEED_CEILING)),
    /** Each stack lowers magic resist by five. */
    UNRAVELED("Unravel", EffectRule.of(EffectCategory.DEBUFF).countingUpTo(EffectKind.MOST_DEFENCE_STACKS)
            .perStack(EnemyStat.MAGIC_RESIST, -5f)),
    /**
     * Time spent in a field, held by the fields it stands in and lost a stack at a time outside every one; each stack
     * is Frailty, more damage taken from every source.
     */
    TOLL("Toll", EffectRule.of(EffectCategory.DEBUFF).countingUpTo(10)
            .perStack(EnemyStat.PHYSICAL_DAMAGE_TAKEN, 0.04f).perStack(EnemyStat.MAGIC_DAMAGE_TAKEN, 0.04f)
            .tagged(EffectTag.TALLIED)),
    /** The field's slow, as strong as the field that gives it; of two fields the deeper holds. */
    DRAGGED("Drag", EffectRule.of(EffectCategory.SOFT_CC).tagged(EffectTag.SLOWS_CASTS)),
    /** Spirit at its lowest while it lasts, so heals, shields and rewinds are worth nothing. */
    DEAD_ZONE("Dead Zone", EffectRule.of(EffectCategory.DEBUFF)
            .perStack(EnemyStat.SPIRIT, StatModifier.setTo(-100f))),
    /** Each stack takes five points of plating; each source keeps its own share. */
    CRACKED("Crack", EffectRule.of(EffectCategory.DEBUFF).inSharesUpTo(EffectKind.MOST_DEFENCE_STACKS)
            .perStack(EnemyStat.PLATING, -DamageUnits.ofPoints(5f))),
    /** Each stack takes five points of insulation; each source keeps its own share. */
    SINGED("Singe", EffectRule.of(EffectCategory.DEBUFF).inSharesUpTo(EffectKind.MOST_DEFENCE_STACKS)
            .perStack(EnemyStat.INSULATION, -DamageUnits.ofPoints(5f))),
    /** Stuck in tar: a plain slow, as strong as its source gives. */
    TARRED("Tar", EffectRule.of(EffectCategory.DEBUFF).tagged(EffectTag.ONLY_SLOWS)),
    /** Takes physical damage for every cell it travels, and never less than at a slow walk, whatever holds it. */
    BLEEDING("Bleed", EffectRule.of(EffectCategory.DAMAGE_OVER_TIME).inShares()),
    /** A third fuel pool: it stacks with burn and poison, burns what is immune to fire and marks resilience and spirit. */
    SOULFIRE("Soulfire", EffectRule.of(EffectCategory.DAMAGE_OVER_TIME).asAPool()
            .perStack(EnemyStat.STEALTH, StatModifier.setTo(0f)).tagged(EffectTag.BURNING)),
    /** A short burst of speed an enemy gives itself. */
    SPRINTING("Sprint", EffectRule.of(EffectCategory.BUFF).perStack(EnemyStat.MOVE_SPEED, StatModifier.percent(0.6f)).helpsCarrier()),
    /** Twice the speed; a freeze or daze still stops it. */
    HASTENED("Hasten", EffectRule.of(EffectCategory.BUFF).perStack(EnemyStat.MOVE_SPEED, StatModifier.times(2f))
            .perStack(EnemyStat.CAST_SPEED, StatModifier.times(2f)).helpsCarrier()),
    /** Magic resist that stacks, a point a stack. */
    SPELLPROOF("Spellproof", EffectRule.of(EffectCategory.BUFF).countingUpTo(200)
            .perStack(EnemyStat.MAGIC_RESIST, 1f).helpsCarrier()),
    /** A last stand: far more armor, magic resist, resilience, tenacity and spirit. */
    UNYIELDING("Unyielding", EffectRule.of(EffectCategory.BUFF).perStack(EnemyStat.RESILIENCE, 100f)
            .perStack(EnemyStat.SPIRIT, 100f).perStack(EnemyStat.MAGIC_RESIST, 100f)
            .perStack(EnemyStat.TENACITY, 100f).perStack(EnemyStat.ARMOR, 100f).helpsCarrier()),
    /** No regeneration above zero while it lasts, so a heal over time gives nothing. */
    WITHERED("Wither", EffectRule.of(EffectCategory.DEBUFF)
            .perStack(EnemyStat.REGENERATION, StatModifier.capAtShareOfBase(0f))),
    /** Radiation: true damage that halves as it runs, and no regeneration above zero while it does. */
    IRRADIATED("Radiation", EffectRule.of(EffectCategory.DAMAGE_OVER_TIME).asADose()
            .perStack(EnemyStat.REGENERATION, StatModifier.capAtShareOfBase(0f))),
    /** Less damage taken of either type, a stack a point; what gives it holds it at its own stacks. */
    RESOLVE("Resolve", EffectRule.of(EffectCategory.BUFF).countingUpTo(100)
            .perStack(EnemyStat.PHYSICAL_DAMAGE_TAKEN, -0.01f).perStack(EnemyStat.MAGIC_DAMAGE_TAKEN, -0.01f)
            .helpsCarrier()),
    /** Far harder to hit, for good: each stance it takes adds a stack. */
    EN_GARDE("En Garde", EffectRule.of(EffectCategory.BUFF).countingUpTo(100).perStack(EnemyStat.AGILITY, 100f).helpsCarrier()),
    /**
     * On its knees: it neither moves nor acts. Nothing makes it longer or shorter,
     * or breaks it but death.
     */
    KNEELING("Kneel", EffectRule.of(EffectCategory.BUFF).perStack(EnemyStat.MOVE_SPEED, StatModifier.setTo(0f))
            .tagged(EffectTag.STOPS, EffectTag.NOT_RENEWED).helpsCarrier()),
    /**
     * Sealed in a shell it lies in: it neither moves nor acts. Nothing makes it longer or shorter, or breaks it but
     * death.
     */
    SEALED("Seal", EffectRule.of(EffectCategory.BUFF).perStack(EnemyStat.MOVE_SPEED, StatModifier.setTo(0f))
            .tagged(EffectTag.STOPS, EffectTag.NOT_RENEWED).helpsCarrier()),
    /** Less tenacity, the only thing that lowers it: what is put on it lasts longer, and its fuel comes in stronger. */
    AGES("Ages", EffectRule.of(EffectCategory.DEBUFF).perStack(EnemyStat.TENACITY, -15f)),
    /** Stuck in amber: every slow holds it harder, it does not dodge, and what is put on it lasts, until it dies or sheds it. */
    AMBERED("Ambered", EffectRule.of(EffectCategory.DEBUFF).slowingBy(0.15f)
            .perStack(EnemyStat.AGILITY, -200f).perStack(EnemyStat.TENACITY, -50f)),
    /** Soaked: a freeze holds it longer, no heal takes, no flier stays above the ground, and the hive no longer smells its own. */
    WET("Wet", EffectRule.of(EffectCategory.DEBUFF));

    /** The most stacks of a debuff that takes armor, magic resist, plating or insulation. */
    private static final int MOST_DEFENCE_STACKS = 20;

    /** How long a crack lasts, whoever applies it. */
    public static final int CRACKED_TICKS = 100;

    private static final List<EffectKind> STOPPING = Arrays.stream(values()).filter(EffectKind::stopsEnemy).toList();
    private static final List<EffectKind> SLOWING = Arrays.stream(values()).filter(EffectKind::slowsEnemy).toList();
    private static final List<EffectKind> HIDING = Arrays.stream(values()).filter(EffectKind::hidesCarrier).toList();

    private final String title;
    private final EffectRule rule;
    private final List<StatModifiers<EnemyStat>> modifiersByStacks;

    EffectKind(String title, EffectRule rule) {
        this.title = title;
        this.rule = rule;
        int most = Math.max(1, maxStacksOf(rule));
        List<StatModifiers<EnemyStat>> bundles = new ArrayList<>();
        for (int n = 0; n <= most; n++) {
            bundles.add(rule.perStack().times(n));
        }
        this.modifiersByStacks = List.copyOf(bundles);
    }

    @Override
    public String key() {
        return "effect." + this.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String title() {
        return this.title;
    }

    @Override
    public TermText describe() {
        return EffectSentences.of(this);
    }

    /** Whether it works for the enemy that carries it or against it. */
    public Side side() {
        return this.rule.side();
    }

    public EffectRule rule() {
        return this.rule;
    }

    public EffectCategory category() {
        return this.rule.category();
    }

    /** Every kind that {@link #stopsEnemy() stops an enemy}. */
    public static List<EffectKind> stopping() {
        return STOPPING;
    }

    /** Every kind that {@link #slowsEnemy() is a slow}. */
    public static List<EffectKind> slowing() {
        return SLOWING;
    }

    /** Every kind that {@link #hidesCarrier() hides the enemy carrying it}. */
    public static List<EffectKind> hiding() {
        return HIDING;
    }

    /** What {@code stacks} stacks of this kind do to the enemy's stats; precomputed, so nothing allocates. */
    public StatModifiers<EnemyStat> modifiersAt(int stacks) {
        return this.modifiersByStacks.get(Math.max(0, Math.min(this.modifiersByStacks.size() - 1, stacks)));
    }

    /**
     * Whether this kind weakens the enemy that carries it: it takes a stat from it, marks it for the towers or curses it.
     * What slows, stops, hurts or only shows it does not.
     */
    public boolean weakens() {
        return switch (this.category()) {
            case DEBUFF, SPOTTED, HEX -> !this.rule.tags().contains(EffectTag.ONLY_SLOWS);
            case HARD_CC, SOFT_CC, DAMAGE_OVER_TIME, RESTORATIVE, STEALTH, BUFF -> false;
        };
    }

    /** Whether a reapplication leaves one that is active as it is. */
    public boolean isNotRenewed() {
        return this.rule.tags().contains(EffectTag.NOT_RENEWED);
    }

    /** Whether this kind's slow holds speed to a share of base instead of taking a share of what it finds. */
    public boolean isSpeedCeiling() {
        return this.rule.tags().contains(EffectTag.SPEED_CEILING);
    }

    /** Whether this kind's slow stretches the wind-up of a cast as well as the walk. */
    public boolean slowsCasts() {
        return this.rule.tags().contains(EffectTag.SLOWS_CASTS);
    }

    /** Whether a stack of this kind hides the enemy that carries it on its own: it raises its stealth to full. */
    public boolean hidesCarrier() {
        return this.rule.perStack().get(EnemyStat.STEALTH).applyTo(0f) >= 1f;
    }

    /** Whether this kind stops the enemy where it stands and keeps it from casting. */
    public boolean stopsEnemy() {
        return this.rule.tags().contains(EffectTag.STOPS);
    }

    /** Whether this kind is a slow: it takes speed from the enemy and never stops it. */
    public boolean slowsEnemy() {
        return this.rule.tags().contains(EffectTag.ONLY_SLOWS)
                || this.category() == EffectCategory.SOFT_CC && !this.rule.tags().contains(EffectTag.STOPS_CASTS);
    }

    /**
     * Whether this kind is a fuel pool: damage that decays exponentially, and a debuff that grows a
     * stack every {@code Effect.STACK_INTERVAL_TICKS} while it lasts.
     */
    public boolean isFuelPool() {
        return this.rule.stacking() == EffectStacking.POOL;
    }

    /** Whether this kind is a fire: the pools that reveal their carrier. */
    public boolean isBurning() {
        return this.rule.tags().contains(EffectTag.BURNING);
    }

    /** Whether this kind is a shared count that is held, then loses a stack at a time. */
    public boolean isCount() {
        return this.rule.stacking() == EffectStacking.COUNT;
    }

    /** The most stacks a stacking kind holds; 0 for a kind that does not stack or has no cap. */
    public int maxStacks() {
        return maxStacksOf(this.rule);
    }

    private static int maxStacksOf(EffectRule rule) {
        return switch (rule.stacking()) {
            case COUNT, SHARES -> rule.stackCap();
            case TIMED, POOL, DOSE -> 0;
        };
    }
}
