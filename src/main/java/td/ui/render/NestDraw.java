package td.ui.render;

import java.util.List;

/**
 * An Aerie's nest at its foot: one place for each missile it can hold, each holding one, empty or sending one off.
 * While {@code releaseReady} the release waits; {@code hatching} runs 0 to 1 as a new missile grows.
 */
public record NestDraw(TowerLook look, int tier, float centerX, float centerY, List<NestEgg> places,
                       boolean releaseReady, float hatching) implements TowerLifeDraw {

    public NestDraw {
        places = List.copyOf(places);
    }
}
