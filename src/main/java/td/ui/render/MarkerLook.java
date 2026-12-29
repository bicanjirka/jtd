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
    EFFIGY,
    SILENCED,
    ANCHORED,
    UNRAVELED,
    TOLL,
    DRAGGED,
    DEAD_ZONE,
    WITHERED,
    AGES,
    AMBERED,
    WET,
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
    EN_GARDE,
    KNEELING,
    SEALED,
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
    /** Every affix: its pips over an enemy and its icon. */
    AFFIXED,
    /** Rank badges: the two chevron ranks share one; star, crown and skull each have their own. */
    RANK_CHEVRON,
    RANK_ELITE,
    RANK_CHAMPION,
    RANK_BOSS,
    /** The spell in the player's hand: what it would reach, take and land on. */
    AIM,
    /** Where nothing goes: a placement that builds nothing and an aim that would cast nothing. */
    BLOCKED
}
