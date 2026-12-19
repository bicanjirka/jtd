package td.tower.aerie;

import java.util.List;

/** What an Aerie's spells have sent out, for the board. */
public interface SpellMarks {

    /** Where its eagles are; none while none fly. */
    List<EaglesMark> eagles();

    /** Its rings of ice growing now; none while none do. */
    List<RingMark> rings();
}
