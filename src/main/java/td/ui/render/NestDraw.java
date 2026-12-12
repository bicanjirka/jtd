package td.ui.render;

import java.util.List;

/**
 * An Aerie's nest at its foot: one place for each missile it can hold, each holding one, empty or sending one off.
 * While {@code releaseReady} the release waits.
 */
public record NestDraw(TowerLook look, int tier, float centerX, float centerY, List<NestEgg> places,
                       boolean releaseReady) implements TowerLifeDraw {

    public NestDraw {
        places = List.copyOf(places);
    }
}
