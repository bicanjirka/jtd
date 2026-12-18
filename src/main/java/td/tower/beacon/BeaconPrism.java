package td.tower.beacon;

import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.StackingDebuff;
import td.enemy.EffectStatus;
import td.enemy.EnemyMob;
import td.tower.PrismMark;
import td.tower.Tower;
import td.tower.TowerHits;
import td.tower.TowerSite;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * What a Beacon's Prism carries from the towers it lights: one mark per Lit type that leaves one, the arcs the light
 * draws toward them, and how each mark lands on an enemy in the light.
 */
final class BeaconPrism {

    private final TowerSite site;
    private final TowerHits hits;
    /** Prism's marks and arcs, as the Lit towers they were derived from give them; published whole. */
    private volatile Carried carried = new Carried(List.of(), List.of(), List.of());

    BeaconPrism(TowerSite site, TowerHits hits) {
        this.site = site;
        this.hits = hits;
    }

    /** The marks Prism carries from {@code lit} while {@code spec} has it, in the pane's order; none without it. */
    List<PrismMark> marks(LightSpec spec, List<Tower> lit) {
        return spec.prism() ? this.carriedFrom(lit).marks() : List.of();
    }

    /** What Prism's light carries toward each tower in {@code lit} that leaves a mark; none without Prism. */
    List<PrismArc> arcs(LightSpec spec, List<Tower> lit) {
        return spec.prism() ? this.carriedFrom(lit).arcs() : List.of();
    }

    /** What Prism would carry from {@code lit}, derived again only when the Lit towers changed. */
    private Carried carriedFrom(List<Tower> lit) {
        Carried last = this.carried;
        if (last.lit() == lit) {
            return last;
        }
        Carried derived = new Carried(lit, everyMarkOf(lit), this.arcsToward(lit));
        this.carried = derived;
        return derived;
    }

    private List<PrismArc> arcsToward(List<Tower> lit) {
        List<PrismArc> toward = new ArrayList<>();
        for (Tower tower : lit) {
            tower.prismMark().ifPresent(mark -> toward.add(new PrismArc(
                    (float) Math.atan2(tower.getY() - this.site.centerY(), tower.getX() - this.site.centerX()), mark)));
        }
        return List.copyOf(toward);
    }

    private static List<PrismMark> everyMarkOf(List<Tower> lit) {
        Set<PrismMark> marks = EnumSet.noneOf(PrismMark.class);
        for (Tower tower : lit) {
            tower.prismMark().ifPresent(marks::add);
        }
        return List.copyOf(marks);
    }

    /**
     * The light's stack of a mark that stacks lands on top of what the enemy carries, up to the mark's own cap, as it
     * enters, and again while it stays once the mark has worn off it; a timed mark is renewed while it stays, for
     * {@code lingerTicks} after.
     */
    void carry(PrismMark mark, EnemyMob enemy, boolean entered, int lingerTicks) {
        switch (mark) {
            case SUNDER -> {
                if (landsAgain(enemy, EffectKind.SUNDERED, entered)) {
                    this.hits.applyStacks(enemy, StackingDebuff.SUNDERED, mark.stacks());
                }
            }
            case UNRAVEL -> {
                if (landsAgain(enemy, EffectKind.UNRAVELED, entered)) {
                    this.hits.applyStacks(enemy, StackingDebuff.UNRAVELED, mark.stacks());
                }
            }
            case TOLL -> {
                if (landsAgain(enemy, EffectKind.TOLL, entered)) {
                    this.hits.apply(enemy, _ -> Effect.toll(mark.stacks()));
                }
            }
            case CRACK -> this.hits.apply(enemy, sink -> Effect.cracked(mark.stacks(), EffectKind.CRACKED_TICKS, sink));
            case SINGE -> this.hits.apply(enemy, sink -> Effect.shares(EffectKind.SINGED, mark.stacks(), lingerTicks, sink));
            case VULNERABLE -> this.hits.apply(enemy, sink -> Effect.vulnerable(mark.stacks(), lingerTicks, sink));
        }
    }

    /** A stacking mark lands as the enemy enters, and again while it stays once the mark has worn off it. */
    private static boolean landsAgain(EffectStatus enemy, EffectKind mark, boolean entered) {
        return entered || enemy.effectStacks(mark) == 0;
    }

    private record Carried(List<Tower> lit, List<PrismMark> marks, List<PrismArc> arcs) {
    }
}
