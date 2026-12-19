package td.tower.obelisk;

import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;

/** Knell: at every noon of the {@link SunClock} the stone's rune strikes every enemy in the field. */
final class KnellMechanic implements ObeliskMechanic {

    @Override
    public ObeliskSpec refineSpec(ObeliskSpec spec) {
        return spec.withKnell();
    }

    @Override
    public TermText describe() {
        return TermText.of("every " + TermNumbers.seconds(SunClock.DAY_TICKS / TickRate.TICKS_PER_SECOND)
                + " the stone rings: its rune strikes every enemy in the field, once however many ringing stones"
                + " bearing it hold the enemy. A ring is extra to the strikes ").plus(EffectKind.TOLL)
                .plus(" brings and brings none of them sooner");
    }
}
