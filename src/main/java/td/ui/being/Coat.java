package td.ui.being;

/** What a kept picture shows of its being: the being itself, or a light or a rim baked onto it once. */
public sealed interface Coat permits Skin, Halo, Edged, Rimmed, Heat, Lit, Flat {

    /** How far past the being's outline the picture reaches, in body radii. */
    float reach();
}
