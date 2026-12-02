package td.ui.render;

import java.util.Optional;

/**
 * What every tower shows of its life. Progress values rest at 1 when nothing runs.
 *
 * @param wake         how far the tower has woken: 0 asleep, 1 awake
 * @param drained      how much of its strength something takes from it: 0 none
 * @param blinded      whether something has put out its sight
 * @param lit          whether a light stands on it
 * @param answer       how far its answer to what just happened has run
 * @param glint        how far the glint running over it has run
 * @param glintPart    the part the glint runs over
 * @param change       how far its change of look has run
 * @param changedFrom  the look it is changing from, while a change runs
 * @param nextTierNear whether its next tier is nearly within reach
 * @param wind         how hard the wind pulls at what hangs off it: 0 still
 * @param taught       whether a light that lights it teaches it as its apprentice
 * @param sanctuary    whether a light that lights it keeps every jam and blinding off it
 * @param tierWaiting  whether a tier it has opened waits with nothing bought in it
 */
public record TowerLife(float wake, float drained, boolean blinded, boolean lit, float answer, float glint,
                        GlintPart glintPart, float change, Optional<TowerLook> changedFrom, boolean nextTierNear,
                        float wind, boolean taught, boolean sanctuary, boolean tierWaiting) {

    private static final TowerLife AWAKE = new TowerLife(1f, 0f, false, false, 1f, 1f, GlintPart.FOOTING, 1f,
            Optional.empty(), false, 0f, false, false, false);

    /** A tower awake and at rest: nothing runs. */
    public static TowerLife awake() {
        return AWAKE;
    }

    /** Where on a tower a glint runs. */
    public enum GlintPart {
        FOOTING,
        BODY,
        HEAD,
        LAMP
    }
}
