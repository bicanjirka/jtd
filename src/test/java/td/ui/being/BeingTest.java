package td.ui.being;

import org.junit.jupiter.api.Test;

import java.awt.Color;

import static org.assertj.core.api.Assertions.assertThat;

class BeingTest {

    private static BeingSketch body() {
        return new BeingSketch().ball(0, 0, 0.5, 0.5, Color.GRAY);
    }

    @Test
    void whatABeingShedsIsNoPartOfItsExtent() {
        Being bare = body().done();

        Being shedding = body().shed(0.5, piece -> piece.ball(-3, 0, 4, 0.4, Color.RED)).done();

        assertThat(shedding.extent()).isEqualTo(bare.extent());
    }
}
