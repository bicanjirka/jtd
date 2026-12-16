package td.ui.render;

/**
 * A thin thread of wax on the ground from the Warden at ({@code fromX, fromY}) to an attendant that walks in step behind
 * her at ({@code toX, toY}), which tells it from one of its kind that only passes.
 */
public record WardenThreadDraw(float fromX, float fromY, float toX, float toY, float alpha) implements WardenBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
