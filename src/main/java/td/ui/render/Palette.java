package td.ui.render;

/**
 * A draw command's colour role, keeping the frame model AWT-free; the backend maps roles to
 * colours.
 */
public enum Palette implements ColorRole {
    /** A tower's tone in text and icons: the colour of its {@link TowerLook}. */
    TOWER_SNIPER_BODY,
    TOWER_BURST_BODY,
    /** A Burst forked to Arc. */
    TOWER_STORMCALLER_BODY,
    /** A Burst forked to Hex. */
    TOWER_HEXER_BODY,
    TOWER_OBELISK_BODY,
    TOWER_BEACON_BODY,
    TOWER_MORTAR_BODY,
    TOWER_AERIE_BODY,
    TOWER_SCORCHER_BODY,
    /** Perk icon frames, one role per upgrade tier from the bottom. */
    TOWER_UPGRADE_TIER_0,
    TOWER_UPGRADE_TIER_1,
    TOWER_UPGRADE_TIER_2,
    TOWER_UPGRADE_TIER_3,
    /** The Sniper's aim line, brighter with each Steady Aim stack. */
    TOWER_SNIPER_LASER,
    /** A Silver Rounds shot. */
    TOWER_SNIPER_SILVER,
    /** The rune over an enemy carrying a hex. */
    HEX_RUNE,
    /** The flame terms' tone. */
    TOWER_STREAM_MIDDLE,
    /** A Soulfire tank's bar. */
    TOWER_TANK_SOUL,
    /** A cold breath's tank's bar. */
    TOWER_TANK_COLD,
    /** A Normal shell's iron, in a magazine's strip. */
    SHELL_NORMAL,
    /** A Nuke shell's tone in a magazine's strip, its glow's green. */
    BLAST_NUKE_RING,
    /** The tone of an ability that charges a ward. */
    STATUS_MARKER_CHARGED,
    /** Ice over a frozen enemy, whiter than the slow and freeze markers. */
    FREEZE_CRYSTAL,
    /** Trait markers, one role per trait marker plus overflow. */
    TRAIT_ICON_PERCENT_RESIST,
    TRAIT_ICON_HURT_SPEED,
    TRAIT_ICON_HURT_AGILITY,
    TRAIT_ICON_REGENERATION,
    TRAIT_ICON_HIVEMIND,
    TRAIT_ICON_CRUMBLE,
    TRAIT_ICON_AIRBORNE,
    TRAIT_ICON_SURE_FOOTED,
    TRAIT_ICON_TEMPERED,
    /** The frame of a Control effect. */
    TERM_FRAME_CONTROL,
    /** The frame of an Affliction effect. */
    TERM_FRAME_AFFLICTION,
    /** The frame of a Weakness effect. */
    TERM_FRAME_WEAKNESS,
    /** The frame of a Hex. */
    TERM_FRAME_HEX,
    /** The frame of a Mark effect. */
    TERM_FRAME_MARK,
    /** The frame of an effect that helps an enemy. */
    TERM_FRAME_BOON,
    /** The frame of an enemy trait. */
    TERM_FRAME_TRAIT,
    /** The frame of an enemy ability. */
    TERM_FRAME_ABILITY,
    /** The frame of a tower buff. */
    TERM_FRAME_TOWER_BUFF,
    /** The frame of a tower debuff. */
    TERM_FRAME_TOWER_DEBUFF,
    /** The frame of a named tower mechanic. */
    TERM_FRAME_MECHANIC,
    /** The frame of a status bar icon. */
    TERM_FRAME_STATUS,
    /** The round icon. */
    TERM_STATUS_WAVE,
    /** The lives icon, and the lives count at one life. */
    TERM_STATUS_LIVES,
    /** The score icon. */
    TERM_STATUS_SCORE,
    /** The cash icon. */
    TERM_STATUS_CASH,
    /** A round's skull when it sends nothing above Soldier. */
    ROUND_SKULL,
    /** A round's skull when it sends a Veteran. */
    ROUND_SKULL_VETERAN,
    /** A round's skull when it sends an Elite. */
    ROUND_SKULL_ELITE,
    /** A round's skull when it sends a Champion. */
    ROUND_SKULL_CHAMPION,
    /** A round's skull when it sends a Boss, and a Boss's badge on the board. */
    ROUND_SKULL_BOSS,
    /** A round beaten with nothing escaping. */
    ROUND_CLEARED,
    /** A round an enemy escaped. */
    ROUND_LEAKED,
    /** The mark under the round being played or about to be. */
    ROUND_CURRENT,
    /** The slash across an immunity. */
    TERM_IMMUNE,
    /** The tone of an ability that calls enemies. */
    TERM_SPAWN,
    /** Frenzy's tone. */
    TERM_FRENZY,
    /** Haste's tone. */
    TERM_HASTE,
    /** The tone of a level's own spells. */
    TERM_LEVEL_SPELL,
    /** Patience's tone. */
    /** Fourth Shot's tone. */
    TERM_FOURTH_SHOT,
    /** Tar Shell's tone. */
    TERM_TAR_SHELL,
    /** Nuke Shell's tone. */
    TERM_NUKE_SHELL,
    /** Event Horizon's tone. */
    /** Lit's and Kinship's tone. */
    TERM_BEACON,
    /** Ley Line's tone. */
    /** Interference's tone. */
    /** The magazine's and the Volleys' tone. */
    TERM_MAGAZINE,
    /** The tone of the Range lines. */
    TERM_BASE_PERK,
    /** Info-panel tones: a damage type, and an upgrade gate met or not. */
    DAMAGE_PHYSICAL,
    DAMAGE_MAGIC,
    UPGRADE_GATE_MET,
    UPGRADE_GATE_UNMET
}
