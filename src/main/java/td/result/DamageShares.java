package td.result;

import td.damage.DamageCount;

/**
 * All the damage that landed, in hundredths, split so that the three add up to it: {@code pure} is true damage, which is
 * in neither of the others.
 */
public record DamageShares(long physical, long magic, long pure) {

    private static final DamageShares NONE = new DamageShares(0L, 0L, 0L);

    public static DamageShares none() {
        return NONE;
    }

    public static DamageShares of(DamageCount count) {
        return new DamageShares(count.physical() - count.truePhysical(), count.magic() - count.trueMagic(),
                count.truePhysical() + count.trueMagic());
    }
}
