package td.tower.burst;

/** What an ability may make the Burst do when it casts: each side of its fork casts its own spells. */
interface CastActions {

    /** The Stormcaller's casts. */
    StormCasts storm();

    /** The Hexer's casts. */
    HexCasts hexer();
}
