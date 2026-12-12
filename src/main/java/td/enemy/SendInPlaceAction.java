package td.enemy;

/**
 * Sends {@code sent} in its caster's place, all at once in a row {@code apartCells} apart along the path, the first of
 * them {@code behindCells} behind where it stands, or round where it stands at none; a row that would start before the
 * lane does starts where the lane does. The caster is away until the last of them has ended and comes back where that one did, behind a shield
 * against the damage type that hurt them more ({@link MobErrand}).
 *
 * @param shieldShare the share of the caster's full health the shield holds, however much more the one type did
 * @param hardening   what each earlier sending adds to those sent
 */
public record SendInPlaceAction(SpawnEnemiesAction sent, float apartCells, float shieldShare, SentHardening hardening,
                                float behindCells) implements BirthAction {

    public SendInPlaceAction {
        if (sent.consumesSelf()) {
            throw new IllegalArgumentException("A caster that comes back is not consumed by what it sends");
        }
    }

    /** Those that send in their place as they are, none harder than the first. */
    public SendInPlaceAction(SpawnEnemiesAction sent, float apartCells, float shieldShare) {
        this(sent, apartCells, shieldShare, SentHardening.none(), 0f);
    }

    /** This sending with {@code next} added to those sent for each earlier one. */
    public SendInPlaceAction hardening(SentHardening next) {
        return new SendInPlaceAction(this.sent, this.apartCells, this.shieldShare, next, this.behindCells);
    }

    /** This sending with the first of those sent {@code cells} behind where its caster stands. */
    public SendInPlaceAction behind(float cells) {
        return new SendInPlaceAction(this.sent, this.apartCells, this.shieldShare, this.hardening, cells);
    }

    @Override
    public int sendsInPlace() {
        return this.sent.shape().members();
    }

    @Override
    public String definitionId() {
        return this.sent.definitionId();
    }
}
