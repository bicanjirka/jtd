package td.ui.render;

import java.util.List;

/** A maze's walls: {@code plan} is what lies in the ground's kept picture, {@code cracks} what changes on it by the frame. */
public record WallsDraw(WallPlan plan, List<CrackDraw> cracks) {
}
