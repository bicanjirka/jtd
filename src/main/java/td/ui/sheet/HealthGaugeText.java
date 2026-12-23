package td.ui.sheet;

import td.damage.DamageType;
import td.effect.EffectKind;
import td.enemy.EnemyInspection;
import td.term.TermNumbers;
import td.term.TermText;
import td.ui.render.GaugeReadout;
import td.ui.render.GaugeReadout.Shields;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;
import td.ui.render.SheetLine.Row;
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** An enemy's health with the shields before it, or what became of the enemy. Pure. */
final class HealthGaugeText {

    private HealthGaugeText() {
    }

    static SheetLine.Gauge gauge(EnemyInspection inspection) {
        Shields shields = shieldsOf(inspection);
        Optional<String> fate = switch (inspection.fate()) {
            case ALIVE -> Optional.empty();
            case KILLED -> Optional.of("Killed");
            case LEAKED -> Optional.of("Leaked");
            case HATCHED -> Optional.of("Hatched");
        };
        List<SheetLine> rows = new ArrayList<>();
        rows.add(Row.plain(Glyph.DOT, "Health", TermNumbers.whole(inspection.health()) + " / "
                + TermNumbers.whole(inspection.maxHealth())).withGloss("hp", ""));
        shield(rows, "Shield", shields.any());
        shield(rows, "Physical shield", shields.physicalOnly());
        shield(rows, "Magic shield", shields.magicOnly());
        return new SheetLine.Gauge(EnemyFigureText.HEALTH, "Health",
                new GaugeReadout.Health(inspection.health(), inspection.maxHealth(), shields, fate),
                new SheetTooltip(TooltipKey.of("standing", "health"), TermSheets.headed(EnemyFigureText.HEALTH, "Health",
                        TermText.of("at none, it dies; a shield takes damage first, a physical or a magic one only that kind"),
                        rows)));
    }

    private static void shield(List<SheetLine> rows, String name, float holds) {
        if (holds > 0f) {
            rows.add(Row.plain(Glyph.FILLED_SHIELD, name, TermNumbers.whole(Math.round(holds))).withGloss("hp", ""));
        }
    }

    /** What the enemy's shields hold, by the damage they take. */
    private static Shields shieldsOf(EnemyInspection inspection) {
        float any = 0f;
        float physical = 0f;
        float magic = 0f;
        for (EnemyInspection.EffectState effect : inspection.effects()) {
            if (effect.kind() != EffectKind.SHIELD || effect.faded()) {
                continue;
            }
            for (EnemyInspection.ShareState share : effect.shares()) {
                if (share.restrictedTo().isEmpty()) {
                    any += share.amount();
                } else if (share.restrictedTo().get() == DamageType.PHYSICAL) {
                    physical += share.amount();
                } else {
                    magic += share.amount();
                }
            }
        }
        return new Shields(any, physical, magic);
    }
}
