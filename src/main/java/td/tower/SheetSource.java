package td.tower;

import td.tower.ability.AbilityState;

import java.util.List;

/** What a tower's sheet is written from. */
public interface SheetSource {
    /** What the info panel shows: stats as authored and now, behaviours, kills, damage and upgrades. */
    TowerInspection inspect();

    /**
     * Every buff and debuff this tower carries now, buffs first, and how far each counting node it owns is toward its
     * next go, worked out together. Game loop only.
     */
    FightReadout liveReadout();

    /** Every effect this tower puts on enemies or gives towers, with what applies it. Game loop only. */
    List<AppliedEffect> applies();

    /** Every ability it owns, in the order they were bought, each with its bar or cooldown. Game loop only. */
    List<AbilityState> abilities();
}
