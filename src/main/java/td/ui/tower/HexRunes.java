package td.ui.tower;

import td.effect.EffectCategory;
import td.effect.EffectKind;
import td.ui.render.HexGlyph;

import java.util.Map;
import java.util.Optional;

/** The glyph each hex is drawn as: its curse's rune and its aura's colour. */
final class HexRunes {

    private static final Map<EffectKind, HexGlyph> RUNES = Map.of(
            EffectKind.DOOM, HexGlyph.DOOM, EffectKind.BLIGHT, HexGlyph.BLIGHT, EffectKind.BACKLASH, HexGlyph.BACKLASH,
            EffectKind.EFFIGY, HexGlyph.EFFIGY);

    static {
        for (EffectKind kind : EffectKind.values()) {
            if (kind.category() == EffectCategory.HEX && !RUNES.containsKey(kind)) {
                throw new IllegalStateException("No glyph for the hex " + kind);
            }
        }
    }

    private HexRunes() {
    }

    /** The glyph {@code kind} is drawn as; empty for every kind that is not a hex. */
    static Optional<HexGlyph> runeFor(EffectKind kind) {
        return Optional.ofNullable(RUNES.get(kind));
    }
}
