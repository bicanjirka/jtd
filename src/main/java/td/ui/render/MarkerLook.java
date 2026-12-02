package td.ui.render;

/**
 * How a mark on or round an enemy, or on a tower, is drawn, keeping the frame model AWT-free; {@code td.ui.paint.MarkerLooks}
 * holds each one's colour. An effect kind's mark is the ring of an aura or a cast of it, and its tone in text.
 */
public enum MarkerLook implements ColorRole {
    CHILL,
    BURN,
    FREEZE,
    DAZED,
    DOOM,
    BLIGHT,
    BACKLASH,
    SILENCED,
    ANCHORED,
    UNRAVELED,
    TOLL,
    DRAGGED,
    DEAD_ZONE,
    WITHERED,
    CRACKED,
    SINGED,
    TARRED,
    BLEEDING,
    SOULFIRE,
    SHIELD,
    INVISIBLE,
    SPRINTING,
    HASTENED,
    SPELLPROOF,
    UNYIELDING,
    RESOLVE,
    HEAL,
    VULNERABLE,
    REVEALED,
    POISON,
    IRRADIATED,
    SCORCHED,
    SICKENED,
    SUNDERED,
    EXPOSED,
    PRIORITY,
    /** The ring around the enemy the player is inspecting. */
    SELECTION,
    /** An enemy's disruption ring and the mark on a tower it weakens. */
    DISRUPTION,
    /** The ring where an ability spawn arrived. */
    SPAWN_BURST,
    /** The spark where a critical hit landed. */
    CRIT_SPARK,
    /** The glint on an Exposed enemy. */
    EXPOSED_GLINT,
    /** The word beside an enemy that dodged. */
    MISS,
    /** Every affix: its pips over an enemy and its icon. */
    AFFIXED,
    /** Rank badges: the two chevron ranks share one; star and skull each have their own. */
    RANK_CHEVRON,
    RANK_ELITE,
    RANK_BOSS,
    /** The mark on a tower a Beacon lights. */
    LIT
}
