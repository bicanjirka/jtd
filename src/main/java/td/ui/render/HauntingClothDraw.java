package td.ui.render;

/**
 * The Haunting's cloth with nobody left in it to hold it up: dropped where it stood, its hood on top.
 *
 * @param stood   the boss as it stood there
 * @param lies    whether this is what lies flat on the ground round the rest, rather than the rest
 * @param holds   whether it still stands as it did, its lamp going out
 * @param down    how far it has come down, 0 to 1
 * @param rests   how much of its height it keeps once it is down
 * @param tips    whether its hood tips over as it comes down
 * @param flame   how large a flame burns in its hood, 1 as large as its lamp; 0 for none
 * @param left    how much of it still shows, 1 to 0
 */
public record HauntingClothDraw(EnemyBodyDraw stood, boolean lies, boolean holds, float down, float rests, boolean tips, float flame,
        float left, float seconds) implements HauntingBossDraw {

    /** The part of it that lies on the ground. */
    public HauntingClothDraw lying() {
        return new HauntingClothDraw(this.stood, true, this.holds, this.down, this.rests, this.tips, this.flame, this.left, this.seconds);
    }

    @Override
    public DrawHeight drawHeight() {
        return this.lies ? DrawHeight.GROUND : DrawHeight.STANDING;
    }
}
