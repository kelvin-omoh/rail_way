import uk.ac.leedsbeckett.oop.GameWorld;
import uk.ac.leedsbeckett.oop.Locomotive;
import uk.ac.leedsbeckett.oop.Position;

/**
 * NewLoco — a custom locomotive that extends the library's Locomotive class.
 * Every time the locomotive moves (each animation tick), it prints a dash "-"
 * to the console so you can see activity in the terminal output.
 */
public class NewLoco extends Locomotive {

    /**
     * Constructor that places the locomotive at a specific grid column and row.
     *
     * @param world the GameWorld (track canvas) this locomotive belongs to
     * @param x     the grid column to place the locomotive at
     * @param y     the grid row to place the locomotive at
     */
    public NewLoco(GameWorld world, int x, int y) {
        super(world, x, y);
    }

    /**
     * Constructor that places the locomotive at a pre-built Position object.
     * Used when you already have a Position value rather than raw x/y numbers.
     *
     * @param world the GameWorld (track canvas) this locomotive belongs to
     * @param pos   the Position object describing where to place the locomotive
     */
    public NewLoco(GameWorld world, Position pos) {
        super(world, pos);
    }

    /**
     * Called automatically on every animation tick by the simulation engine.
     * If the locomotive is currently running, a "-" is printed to the console
     * to provide a simple visual indicator of movement in the terminal.
     * super.tick() is always called so the locomotive actually advances along
     * the track.
     */
    @Override
    public void tick() {
        // Print a dash to the console each time the loco moves, for debugging
        if (isRunning()) {
            System.out.print("-");
        }
        // Delegate to the parent class to perform the actual movement logic
        super.tick();
    }
}
