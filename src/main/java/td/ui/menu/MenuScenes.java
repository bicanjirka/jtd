package td.ui.menu;

import td.board.GroundMotif;
import td.ui.paint.Hud;

import java.util.List;

/** Which place each ground's motif belongs to. */
public final class MenuScenes {

    private MenuScenes() {
    }

    /** What lies behind the cards of levels whose floors carry {@code motifs}, in their order. */
    public static MenuBackdrop backdropOf(List<GroundMotif> motifs) {
        return new MenuBackdrop(motifs.stream().map(MenuScenes::sceneOf).toList());
    }

    private static MenuScene sceneOf(GroundMotif motif) {
        return switch (motif) {
            case COMB -> new CombScene();
            case FLAGSTONES -> new MazeScene();
            case DUNES -> new HourglassScene();
            case RAIN -> new StormScene();
            case FISSURES -> new RiftScene();
            case PLATES -> new ForgeScene();
            case NONE -> (g, view, _) -> SceneInk.backdrop(g, view, Hud.BACKGROUND, Hud.RAISED);
        };
    }
}
