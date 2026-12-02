package td.ui.render;

/**
 * An enemy's aura breathing out on the ground to {@code radius}: {@code progress} runs 0 to 1 over one breath.
 *
 * @param alpha how strongly it shows: faint round a hidden caster, as its other signs
 */
public record AuraBreathDraw(MarkerLook color, float centerX, float centerY, float radius, float progress, float alpha)
        implements EnemyPulseDraw {
}
