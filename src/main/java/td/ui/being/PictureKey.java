package td.ui.being;

import td.ui.paint.SceneLight;

/**
 * Everything a kept picture's drawing reads: its art, the body's size and the zoom (each in steps), which of
 * {@code facings} turns it shows, its coat and the light.
 */
record PictureKey(BeingArt art, int scaleSteps, int deviceSteps, int facing, int facings, Coat coat, SceneLight light) {

    /** The picture of {@code art} placed {@code at}, in {@code coat} under {@code light}, at a zoom of {@code deviceSteps}. */
    static PictureKey of(BeingArt art, Placement at, Coat coat, SceneLight light, int deviceSteps) {
        return new PictureKey(art, BeingPictures.scaleSteps(at.scale()), deviceSteps, Math.floorMod(at.facing(), at.facings()),
                at.facings(), coat, light);
    }

    PictureKey turnedTo(int other) {
        return new PictureKey(this.art, this.scaleSteps, this.deviceSteps, Math.floorMod(other, this.facings), this.facings,
                this.coat, this.light);
    }

    PictureKey showing(BeingArt other) {
        return new PictureKey(other, this.scaleSteps, this.deviceSteps, this.facing, this.facings, this.coat, this.light);
    }

    PictureKey coated(Coat other) {
        return new PictureKey(this.art, this.scaleSteps, this.deviceSteps, this.facing, this.facings, other, this.light);
    }
}
