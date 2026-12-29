package td.ui.render;

public sealed interface ProjectileDraw extends BoardDraw permits MissileDraw, ShellDraw, PlaneDraw,
        PlaneShadowDraw, ArrowDraw {
}
