package td.stat;

/**
 * What an enemy does to every tower within {@code radiusCells} cells of it: lowers attack speed by a fraction and
 * range by cells, added to the tower's other buffs.
 */
public record DisruptionAura(float radiusCells, float attackSpeedPenalty, float rangePenaltyCells) {
}
