package td.enemy;

/** When a trait keeps an effect kind from taking hold; a stronger rule among an enemy's traits wins. */
public enum ImmunityScope {
    /** It takes hold. */
    NONE,
    /** It can't take hold once the enemy's fight is past its first phase. */
    PAST_FIRST_PHASE,
    /** It can't take hold while a shield holds on the enemy. */
    WHILE_SHIELDED,
    /** It never takes hold. */
    ALWAYS
}
