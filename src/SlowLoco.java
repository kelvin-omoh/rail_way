import uk.ac.leedsbeckett.oop.GameWorld;
import uk.ac.leedsbeckett.oop.Position;

/**
 * SlowLoco — a slower variant of NewLoco.
 * Inherits all behaviour from NewLoco (including the "-" console print on tick)
 * but moves at half speed by setting animationStepPixels to 2 instead of the
 * default 4.  This makes it visually slower on the track without changing any
 * other behaviour.
 */
public class SlowLoco extends NewLoco {

    // The number of pixels the locomotive advances per animation frame.
    // NewLoco (and the library default) use 4; halving it to 2 makes it slower.
    private static final int SLOW_ANIMATION_STEP = 2;

    /**
     * Constructor that places the slow locomotive at a specific grid column and row.
     * After calling the parent constructor, the animation step is reduced so the
     * loco moves at half speed.
     *
     * @param world the GameWorld (track canvas) this locomotive belongs to
     * @param x     the grid column to place the locomotive at
     * @param y     the grid row to place the locomotive at
     */
    public SlowLoco(GameWorld world, int x, int y) {
        super(world, x, y);
        // Override the default movement speed to make this loco visually slower
        setAnimationStepPixels(SLOW_ANIMATION_STEP);
    }

    /**
     * Constructor that places the slow locomotive at a pre-built Position object.
     * After calling the parent constructor, the animation step is reduced so the
     * loco moves at half speed.
     *
     * @param world the GameWorld (track canvas) this locomotive belongs to
     * @param pos   the Position object describing where to place the locomotive
     */
    public SlowLoco(GameWorld world, Position pos) {
        super(world, pos);
        // Override the default movement speed to make this loco visually slower
        setAnimationStepPixels(SLOW_ANIMATION_STEP);
    }
}
