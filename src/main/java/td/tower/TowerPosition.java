package td.tower;

/**
 * Where a tower stands. {@link #getX()}/{@link #getY()} are its centre in board pixels, which range is measured
 * from; {@link #getBoardX()}/{@link #getBoardY()} are its cell's top-left corner, which it is drawn at.
 */
public interface TowerPosition {
    int getX();

    int getY();

    int getBoardX();

    int getBoardY();
}
