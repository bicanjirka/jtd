package td.wave;

import td.enemy.Affix;
import td.enemy.TrickAffix;

import java.util.Comparator;
import java.util.Set;

/**
 * Where the suggestions list an affix, declared in the order they list the groups: its family, but for the tricks that
 * change how the body looks. It only helps whoever writes a script to find one; no rule asks it.
 */
enum AffixGroup {
    KIND("Kind aff."),
    BODY("Body aff."),
    /** The sign says it takes a strength in percent. */
    STAT("Stat aff. %"),
    AURA("Aura aff."),
    TRICK("Trick aff."),
    PROOF("Proof aff.");

    private static final Set<Affix> ON_THE_BODY = Set.of(TrickAffix.HUGE, TrickAffix.EXALTED, TrickAffix.INVISIBLE);

    private final String hint;

    AffixGroup(String hint) {
        this.hint = hint;
    }

    static AffixGroup of(Affix affix) {
        return switch (affix.family()) {
            case KIND -> KIND;
            case STAT -> STAT;
            case AURA -> AURA;
            case TRICK -> ON_THE_BODY.contains(affix) ? BODY : TRICK;
            case PROOF -> PROOF;
        };
    }

    /** Group by group; a stable sort keeps each group in the order given. */
    static Comparator<Affix> order() {
        return Comparator.comparing(AffixGroup::of);
    }

    String hint() {
        return this.hint;
    }
}
