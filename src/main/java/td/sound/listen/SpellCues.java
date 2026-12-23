package td.sound.listen;

import td.effect.EffectKind;
import td.sound.scene.Cue;
import td.term.Term;
import td.tower.TowerTerm;

import java.util.Map;
import java.util.Optional;

import static java.util.Map.entry;

/** How each spell the player casts says that it is ready. One without a row is ready in silence. */
final class SpellCues {

    private final Map<Term, Cue> rows;

    private SpellCues(Map<Term, Cue> rows) {
        this.rows = rows;
    }

    static SpellCues builtIn() {
        return new SpellCues(Map.ofEntries(
                entry(TowerTerm.LONG_SHOT, Cue.UI_SPELL_READY_LONGSHOT),
                entry(TowerTerm.STORM_CLOUD, Cue.UI_SPELL_READY_STORMCLOUD),
                entry(EffectKind.EFFIGY, Cue.UI_SPELL_READY_EFFIGY),
                entry(TowerTerm.AIR_STRIKE, Cue.UI_SPELL_READY_AIRSTRIKE),
                entry(TowerTerm.SOUL_HUNT, Cue.UI_SPELL_READY_SOULHUNT),
                entry(TowerTerm.DRAGON_FLIGHT, Cue.UI_SPELL_READY_DRAGONFLIGHT),
                entry(TowerTerm.WHITEOUT, Cue.UI_SPELL_READY_WHITEOUT),
                entry(TowerTerm.EAGLES, Cue.UI_SPELL_READY_EAGLES),
                entry(TowerTerm.ICE_SHOCKWAVE, Cue.UI_SPELL_READY_ICESHOCKWAVE),
                entry(TowerTerm.MENHIR, Cue.UI_SPELL_READY_MENHIR),
                entry(TowerTerm.LIGHTFALL, Cue.UI_SPELL_READY_LIGHTFALL)));
    }

    /** What is heard as {@code spell} becomes ready. */
    Optional<Cue> readyOf(Term spell) {
        return Optional.ofNullable(this.rows.get(spell));
    }
}
