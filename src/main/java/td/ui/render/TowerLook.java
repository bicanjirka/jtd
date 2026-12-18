package td.ui.render;

/** How a tower is drawn, keeping the frame model AWT-free; {@code td.ui.paint.TowerLooks} and
 * {@code td.ui.tower.TowerWorks} hold each one's art. A fork or a pick that changes what a tower is has a look of its own. */
public enum TowerLook {
    SNIPER,
    BURST,
    /** A Burst forked to Arc. */
    STORMCALLER,
    /** A Burst forked to Hex. */
    HEXER,
    OBELISK,
    /** An Obelisk whose stone carries the rune of a still point held by four marks. */
    RUNE_OF_STILLNESS,
    /** An Obelisk whose stone carries the rune of rings within rings. */
    RUNE_OF_AGES,
    /** An Obelisk whose stone carries the rune of an eclipsed disc. */
    RUNE_OF_SHADOW,
    BEACON,
    MORTAR,
    AERIE,
    /** An Aerie of red crystal. */
    RUBY,
    /** An Aerie of smoky dark crystal with a pale green light. */
    SHADE,
    /** An Aerie cleansed by its Moonstone: a white marble tower. */
    MOONSTONE,
    /** An Aerie the dark took through its Bloodstone: dark red stone. */
    BLOODSTONE,
    SCORCHER,
    /** A Scorcher of dark metal burning violet. */
    SOULFIRE
}
