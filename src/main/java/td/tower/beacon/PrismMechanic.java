package td.tower.beacon;

import td.effect.EffectKind;
import td.term.TermText;
import td.tower.PrismMark;
import td.tower.TowerTerm;

/** Prism: the light carries the mark of every kind of tower it lights. */
public final class PrismMechanic implements BeaconMechanic {

    @Override
    public LightSpec refineSpec(LightSpec spec) {
        return spec.withPrism();
    }

    @Override
    public TermText describe() {
        return TermText.of(TowerTerm.PRISM).plus(": an enemy in the light carries each ").plus(TowerTerm.LIT)
                .plus(" tower type's mark: Sniper ").plus(stacksOf(PrismMark.SUNDER)).plus(EffectKind.SUNDERED)
                .plus(", Mortar ").plus(stacksOf(PrismMark.CRACK)).plus(EffectKind.CRACKED)
                .plus(", Aerie ").plus(stacksOf(PrismMark.UNRAVEL)).plus(EffectKind.UNRAVELED)
                .plus(", Scorcher ").plus(stacksOf(PrismMark.SINGE)).plus(EffectKind.SINGED)
                .plus(", Burst ").plus(stacksOf(PrismMark.VULNERABLE)).plus(EffectKind.VULNERABLE)
                .plus(", Obelisk ").plus(stacksOf(PrismMark.TOLL)).plus(EffectKind.TOLL)
                .plus("; a type's mark once, however many of it the light holds");
    }

    private static String stacksOf(PrismMark mark) {
        return mark.stacks() + " ";
    }
}
