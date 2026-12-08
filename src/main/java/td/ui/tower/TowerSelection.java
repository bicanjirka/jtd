package td.ui.tower;

import td.cell.CellHighlight;
import td.effect.EffectKind;
import td.tower.AppliedEffect;
import td.tower.Tower;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The tower the player has selected, read once from the highlight a frame is built with.
 *
 * @param highlight the highlight the frame is built with
 * @param scale     the board's pixels a cell
 */
public record TowerSelection(CellHighlight highlight, int scale) {

    private static final TowerSelection NONE = new TowerSelection(CellHighlight.none(), 1);

    static TowerSelection none() {
        return NONE;
    }

    /** What {@code highlight} selects on a board of {@code scale} pixels a cell; none unless it is the selection outline. */
    public static TowerSelection of(CellHighlight highlight, int scale) {
        return new TowerSelection(highlight, scale);
    }

    /** Whether {@code tower} stands on the selected cell. */
    public boolean isOn(Tower tower) {
        return this.highlight.selects(tower, this.scale);
    }

    /** The selected tower among {@code towers}, if one stands on the selected cell. */
    public Optional<Tower> among(List<Tower> towers) {
        return this.highlight.selectedAmong(towers, this.scale);
    }

    /**
     * The statuses the selected tower among {@code towers} puts on enemies, which its selection brings forward on every
     * enemy's belt; none while no tower is selected.
     */
    public Set<EffectKind> focusAmong(List<Tower> towers) {
        return this.among(towers).map(TowerSelection::appliedKinds).orElse(Set.of());
    }

    private static Set<EffectKind> appliedKinds(Tower tower) {
        return tower.applies().stream().map(AppliedEffect::term).filter(EffectKind.class::isInstance)
                .map(EffectKind.class::cast).collect(Collectors.toUnmodifiableSet());
    }
}
