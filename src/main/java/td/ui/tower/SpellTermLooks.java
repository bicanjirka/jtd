package td.ui.tower;

import td.effect.EffectKind;
import td.spell.LevelSpell;
import td.term.Term;
import td.tower.TowerTerm;
import td.ui.render.SpellLook;

import java.util.Map;

/** The look of each tower spell, by its term: its pip's in the gauge, and its tile's on the spell bar. */
public final class SpellTermLooks {

    private static final Map<Term, SpellLook> SPELLS = Map.ofEntries(
            Map.entry(TowerTerm.SNAP_SHOT, SpellLook.SNAP_SHOT),
            Map.entry(TowerTerm.LONG_SHOT, SpellLook.LONG_SHOT),
            Map.entry(TowerTerm.ARC, SpellLook.ARC),
            Map.entry(TowerTerm.SHOCKWAVE, SpellLook.SHOCKWAVE),
            Map.entry(TowerTerm.THUNDERSTRIKE, SpellLook.THUNDERSTRIKE),
            Map.entry(TowerTerm.STORM_CLOUD, SpellLook.STORM_CLOUD),
            Map.entry(EffectKind.DOOM, SpellLook.DOOM),
            Map.entry(EffectKind.BLIGHT, SpellLook.BLIGHT),
            Map.entry(EffectKind.BACKLASH, SpellLook.BACKLASH),
            Map.entry(EffectKind.EFFIGY, SpellLook.EFFIGY),
            Map.entry(TowerTerm.SOUL_HUNT, SpellLook.SOUL_HUNT),
            Map.entry(TowerTerm.DRAGON_FLIGHT, SpellLook.DRAGON_FLIGHT),
            Map.entry(TowerTerm.WHITEOUT, SpellLook.WHITEOUT),
            Map.entry(TowerTerm.EAGLES, SpellLook.EAGLES),
            Map.entry(TowerTerm.ICE_SHOCKWAVE, SpellLook.ICE_SHOCKWAVE),
            Map.entry(TowerTerm.AIR_STRIKE, SpellLook.AIR_STRIKE),
            Map.entry(TowerTerm.MENHIR, SpellLook.MENHIR),
            Map.entry(TowerTerm.LIGHTFALL, SpellLook.LIGHTFALL),
            Map.entry(LevelSpell.MORALE, SpellLook.MORALE),
            Map.entry(LevelSpell.BREACH, SpellLook.BREACH),
            Map.entry(LevelSpell.AMBER, SpellLook.AMBER),
            Map.entry(LevelSpell.HONEY, SpellLook.HONEY_WALL),
            Map.entry(LevelSpell.ARCHERS, SpellLook.ARCHERS),
            Map.entry(LevelSpell.SPLASH, SpellLook.POND_SPLASH));

    private SpellTermLooks() {
    }

    /** The look of the spell {@code spell} is; a spell without a look of its own is unmarked. */
    public static SpellLook of(Term spell) {
        return SPELLS.getOrDefault(spell, SpellLook.UNMARKED);
    }
}
