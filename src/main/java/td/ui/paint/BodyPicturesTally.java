package td.ui.paint;

import java.util.Locale;

/**
 * What a painter keeps of bodies, for a report: its plain pictures and its coated ones, each against its own budget, and
 * how many times a picture not kept yet was answered by a stand-in (another facing or pose of it, or the plain body under a
 * coat) since the painter was made; how many different bodies it has named and how many outlines of them it keeps.
 */
public record BodyPicturesTally(PictureShelf.Tally plain, PictureShelf.Tally coated, long standIns, int arts, int outlines) {

    private static final double PIXELS_PER_MEGAPIXEL = 1_000_000.0;

    /** One line of it. */
    public String describe() {
        return "plain " + shelf(this.plain) + "; coated " + shelf(this.coated) + "; " + this.standIns
                + " places answered by a stand-in; " + this.arts + " poses named, " + this.outlines + " outlines";
    }

    private static String shelf(PictureShelf.Tally shelf) {
        return String.format(Locale.ROOT, "%d pictures, %.1f of %.1f Mpx, %d dropped", shelf.pictures(),
                shelf.pixels() / PIXELS_PER_MEGAPIXEL, shelf.pixelBudget() / PIXELS_PER_MEGAPIXEL, shelf.dropped());
    }
}
