package td.enemy;

/**
 * Sends {@code sent} in its caster's place, all at once and {@code apartCells} apart along the path round where it
 * stands. The caster is away until the last of them has ended and comes back where that one did, behind a shield
 * against the damage type that hurt them more ({@link MobErrand}).
 *
 * @param shieldShare the share of the caster's full health the shield holds, however much more the one type did
 */
public record SendInPlaceAction(SpawnEnemiesAction sent, float apartCells, float shieldShare) implements BirthAction {

    public SendInPlaceAction {
        if (sent.consumesSelf()) {
            throw new IllegalArgumentException("A caster that comes back is not consumed by what it sends");
        }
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
