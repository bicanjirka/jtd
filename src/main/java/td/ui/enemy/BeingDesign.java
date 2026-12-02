package td.ui.enemy;

import td.ui.being.Being;

/** How one look's being is built: its masses in a pose. A design is a pure function of its pose. */
@FunctionalInterface
interface BeingDesign {

    Being drawn(BeingPose pose);
}
