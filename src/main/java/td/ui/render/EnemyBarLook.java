package td.ui.render;

/** What a bar under an enemy measures, which is all that sets its colour. */
public enum EnemyBarLook {
    SHIELD,
    HEALTH,
    /** The health of what it holds, as that would come out now, with the least it keeps notched. */
    HEIR,
    CAST_HEAL,
    CAST_WARD,
    CAST_BOON,
    CAST_SUMMON,
    CAST_SHOVE,
    CAST_REWIND,
    CAST_HEX,
    CAST_FROST,
    /** A cast the moment it takes effect. */
    CAST_RELEASED,
    /** A cast that was broken, draining away. */
    CAST_BROKEN
}
