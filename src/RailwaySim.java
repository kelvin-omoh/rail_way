import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.lang.reflect.Field;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import uk.ac.leedsbeckett.oop.Carriage;
import uk.ac.leedsbeckett.oop.Locomotive;
import uk.ac.leedsbeckett.oop.OOPrailwaySim;
import uk.ac.leedsbeckett.oop.WorldRender;

/**
 * RailwaySim — the main application class for the OOP Railway Simulation.
 *
 * Extends OOPrailwaySim (the university-provided library base class) which itself
 * extends JFrame and sets up the track canvas, output box, and command-line field.
 *
 * This class is responsible for:
 *  - Initialising the simulation window and track layout
 *  - Building the left manual panel and right command-button panel
 *  - Handling all user interactions through button clicks and typed commands
 *  - Showing live colour-coded notifications after every action
 *  - Auto-detecting derailed locomotives on every tick
 *  - Providing reset, unstick, and full-restart recovery options
 *
 * Author: Afolabi Ifeoluwa Faiza
 * Module: Object-Oriented Programming — Leeds Beckett University
 */
public class RailwaySim extends OOPrailwaySim {

    // Tracks which locomotive is currently being controlled (ID starts at 1)
    private int    currentLocoId = 1;

    // Tracks the current speed setting for the active locomotive (range 1–10)
    private int    currentSpeed  = 4;

    // Label at the top of the right panel showing active loco ID and speed
    private JLabel statusLabel;

    // Notification banner inside the right panel — shows the last action taken
    private JLabel notifyLabel;

    // Timer that clears the notification banner after 6 seconds of inactivity
    private Timer  notifyTimer;

    // Counter used to limit how often the derailment check runs (every ~60 ticks)
    private int    ticksSinceWarning = 0;

    // ── Entry point ───────────────────────────────────────────────────────────

    /**
     * Application entry point. Creates a new RailwaySim instance which triggers
     * the constructor and builds the entire GUI.
     */
    public static void main(String[] args) {
        new RailwaySim();
    }

    // ── Constructor ───────────────────────────────────────────────────────────

    /**
     * Sets up the entire application:
     *  1. Loads the oval track layout from the layouts folder
     *  2. Maximises the window and brings it to the front
     *  3. Styles the output box and centres the track panel
     *  4. Adds the left manual panel and right button panel
     *  5. Styles the yellow command input field
     *  6. Adds the first locomotive and starts the simulation automatically
     *
     * All GUI work is done inside SwingUtilities.invokeLater to ensure it runs
     * on the Event Dispatch Thread (required for Swing thread safety).
     */
    public RailwaySim() {
        // Load the oval track layout file and initialise the base library
        OOPrailwaySimInitialise("layouts/simple_oval.txt");

        // Maximise the window and bring it to the foreground
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setAlwaysOnTop(true);
        toFront();
        requestFocus();

        // Schedule all GUI customisation on the Swing Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            styleOutputBox();       // make the library's output box visible and styled
            centerTrackPanel();     // wrap the track canvas in a dark background panel
            addManualPanel();       // add the left-side instruction panel
            addButtonPanel();       // add the right-side command buttons panel
            styleCommandField();    // style the yellow text-input field at the bottom
            revalidate();
            repaint();

            // Add the first locomotive at grid position (3, 2) on the track
            NewLoco loco = new NewLoco(getWorld(), 3, 2);
            addLocomotive(loco);

            // Save the current vehicle state so reset can restore it later
            captureVehiclesState();

            // Start loco #1 and the simulation engine so it moves immediately
            startLocomotive(1);
            startSimulation();

            // Refresh the status label to show the correct loco ID and speed
            updateStatus();

            // Show a welcome notification in the banner
            notify("Simulation started  |  Loco #1 is running  |  Use the buttons on the right", new Color(0, 140, 0));
        });
    }

    // ── Style the existing OutputBox so it is clearly visible ─────────────────

    /**
     * Uses Java reflection to access the private OutputBox JTextArea that is
     * defined inside the OOPrailwaySim base class (it is not exposed publicly).
     * Applies a dark background, green text, and a fixed minimum height so the
     * output area is always visible at the bottom of the window.
     */
    private void styleOutputBox() {
        try {
            // Access the private field by name using reflection
            Field f = OOPrailwaySim.class.getDeclaredField("OutputBox");
            f.setAccessible(true);
            JTextArea box = (JTextArea) f.get(this);

            // Apply styling to make text clearly readable on a dark background
            box.setBackground(new Color(10, 10, 30));
            box.setForeground(new Color(0, 230, 100));
            box.setFont(new Font("Consolas", Font.BOLD, 14));
            box.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

            // Force the parent scroll pane to a fixed height so it is always shown
            Container parent = box.getParent();
            if (parent != null) {
                parent.setPreferredSize(new Dimension(0, 120));
                parent.setMinimumSize(new Dimension(0, 120));
            }
        } catch (Exception e) {
            System.out.println("styleOutputBox: " + e.getMessage());
        }
    }

    // ── Called every animation tick — detect problems automatically ───────────

    /**
     * Overrides the base class onTick() method which is called automatically by
     * the simulation engine on every animation frame.
     *
     * To avoid spamming notifications, the derailment check only fires once every
     * 60 ticks. If any locomotive is found to be derailed, a warning notification
     * is displayed in orange and the counter resets.
     */
    @Override
    protected void onTick() {
        ticksSinceWarning++;

        // Only perform the check every 60 ticks to avoid flooding the notification bar
        if (ticksSinceWarning < 60) return;

        // Check every locomotive to see if any has left the track
        ArrayList<Locomotive> locos = getLocomotives();
        for (Locomotive loco : locos) {
            if (loco.isDerailed()) {
                ticksSinceWarning = 0;
                notify("WARNING: A locomotive is DERAILED!  |  Press RESET to fix this", new Color(200, 100, 0));
                return;
            }
        }

        // Reset counter after a clean check
        ticksSinceWarning = 0;
    }

    // ── Robust reset ──────────────────────────────────────────────────────────

    /**
     * Performs a full reset of the simulation:
     *  1. Stops the simulation engine
     *  2. Calls resetSimulation() to restore all vehicles to their saved state
     *  3. Waits 300 ms (via a one-shot Timer) to let the visual reset take effect
     *  4. Restarts loco #1 and the simulation engine
     *
     * The Timer delay is needed because resetSimulation() is asynchronous —
     * calling startLocomotive() immediately after would race the reset.
     */
    private void doReset() {
        // Stop the simulation before resetting to avoid state corruption
        try {
            stopSimulation();
        } catch (Exception ignored) {}

        // Ask the library to restore all vehicles to their captured start state
        try {
            resetSimulation();
        } catch (Exception ignored) {}

        // Reset the local tracking variables back to defaults
        currentLocoId = 1;
        currentSpeed  = 4;

        // Delay the restart slightly so the reset visually completes first
        new Timer(300, e -> {
            ((Timer) e.getSource()).stop();   // one-shot: stop this timer immediately
            try {
                startLocomotive(1);
            } catch (Exception ignored) {}
            try {
                startSimulation();
            } catch (Exception ignored) {}
            updateStatus();
            notify("RESET DONE  |  Loco #1 is back at the start and running", new Color(160, 0, 0));
        }).start();
    }

    // ── Unstick: stop all locos, pause, then restart ──────────────────────────

    /**
     * Emergency recovery when trains are frozen or stuck on the track.
     * Stops every locomotive individually, then stops the simulation engine,
     * waits 1 second for everything to settle, and then calls doReset() to
     * restore the track to a clean starting state.
     */
    private void doUnstick() {
        // Stop every locomotive that is currently on the track
        ArrayList<Locomotive> locos = getLocomotives();
        for (Locomotive loco : locos) {
            try { loco.stop(); } catch (Exception ignored) {}
        }
        // Also stop the simulation engine itself
        stopSimulation();

        notify("Stopping all trains...  |  Restarting in 1 second...", new Color(200, 100, 0));

        // Wait 1 second before resetting so all stop signals have been processed
        new Timer(1000, e -> {
            ((Timer) e.getSource()).stop();   // one-shot timer
            doReset();
        }).start();
    }

    // ── Centre the track in a dark wrapper ────────────────────────────────────

    /**
     * Finds the WorldRender canvas (the track drawing panel) inside the component
     * tree, removes it from its current parent, and re-inserts it inside a new
     * dark-background JPanel. This gives the track a clean dark surround and
     * makes it fill the centre of the window properly.
     */
    private void centerTrackPanel() {
        // Search the entire component tree for the WorldRender panel
        WorldRender wr = findWorldRender(getContentPane());
        if (wr == null) return;

        // Detach it from wherever the library placed it
        Container parent = wr.getParent();
        if (parent == null) return;
        parent.remove(wr);

        // Wrap it in a dark panel so the surrounding area matches the theme
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(new Color(15, 15, 30));
        wrapper.add(wr, BorderLayout.CENTER);

        // Re-add the wrapper into the original parent at centre position
        parent.add(wrapper, BorderLayout.CENTER);
        parent.revalidate();
        parent.repaint();
    }

    /**
     * Recursively searches a Container and all its children for a WorldRender
     * instance. WorldRender is the panel that draws the animated track.
     *
     * @param c the Container to search in
     * @return  the first WorldRender found, or null if none exists
     */
    private WorldRender findWorldRender(Container c) {
        for (Component comp : c.getComponents()) {
            // Check if this component is the track canvas
            if (comp instanceof WorldRender) return (WorldRender) comp;
            // If it is a container, search inside it recursively
            if (comp instanceof Container) {
                WorldRender found = findWorldRender((Container) comp);
                if (found != null) return found;
            }
        }
        return null;
    }

    // ── Notification label (inside right panel, no glass pane) ───────────────

    /**
     * Shows a notification message in the banner label inside the right panel.
     * The background colour of the banner changes to match the type of event
     * (green = started, red = stopped, orange = warning, purple = carriage, etc.).
     * The same message is also sent to the output box via displayOutput().
     * After 6 seconds the banner automatically resets to a neutral "Ready" message.
     *
     * @param message the text to display in the notification banner
     * @param bgColor the background colour to use for the banner
     */
    private void notify(String message, Color bgColor) {
        SwingUtilities.invokeLater(() -> {
            // Also print to the output box at the bottom of the screen
            displayOutput("\u27A4  " + message);

            // Update the notification label inside the right panel
            if (notifyLabel != null) {
                notifyLabel.setText("<html><b>\u27A4</b> " + message.replace("|", "<br>\u00a0\u00a0\u00a0") + "</html>");
                notifyLabel.setOpaque(true);
                notifyLabel.setBackground(bgColor);
                notifyLabel.getParent().revalidate();
                notifyLabel.getParent().repaint();
            }

            // Cancel any previous auto-clear timer before starting a new one
            if (notifyTimer != null && notifyTimer.isRunning()) notifyTimer.stop();

            // After 6 seconds, fade back to the neutral "Ready" state
            notifyTimer = new Timer(6000, e -> {
                if (notifyLabel != null) {
                    notifyLabel.setText("<html><b>\u27A4</b> Ready — use the buttons below</html>");
                    notifyLabel.setBackground(new Color(40, 40, 80));
                    notifyLabel.getParent().repaint();
                }
            });
            notifyTimer.setRepeats(false);
            notifyTimer.start();
        });
    }

    // ── Status label ──────────────────────────────────────────────────────────

    /**
     * Refreshes the status label at the top of the right panel to show the
     * currently active locomotive ID, the total number of locomotives on the
     * track, and the current speed setting.
     */
    private void updateStatus() {
        int total = getLocomotives().size();
        if (statusLabel != null)
            statusLabel.setText("<html>Active Loco: <b>#" + currentLocoId
                + "</b> of <b>" + total + "</b>&nbsp;&nbsp;|&nbsp;&nbsp;Speed: <b>"
                + currentSpeed + " / 10</b></html>");
    }

    // ── Switch to previous loco ───────────────────────────────────────────────

    /**
     * Switches control to the locomotive with the previous ID (wraps around from
     * ID 1 back to the highest ID if already at the beginning of the list).
     * Shows a blue notification confirming which loco is now active.
     */
    private void doPrevTrain() {
        java.util.ArrayList<uk.ac.leedsbeckett.oop.Locomotive> locos = getLocomotives();

        // Nothing to switch to if no locomotives exist yet
        if (locos.isEmpty()) {
            notify("No trains on the track yet. Add a loco first.", new Color(140, 0, 0));
            return;
        }

        // Calculate the index of the previous locomotive (wrap around if needed)
        int idx = currentLocoId - 2; // subtract 2: one for prev, one for 1-based offset
        if (idx < 0) idx = locos.size() - 1;

        currentLocoId = idx + 1;
        currentSpeed  = 4;   // reset the tracked speed for the newly selected loco
        updateStatus();
        notify("Switched to Loco #" + currentLocoId + " (" + (idx + 1) + " of " + locos.size() + ")  |  Use Start/Stop/Speed to control it", new Color(70, 100, 180));
    }

    // ── Switch to next loco ───────────────────────────────────────────────────

    /**
     * Switches control to the locomotive with the next ID (wraps around from the
     * last ID back to ID 1 if already at the end of the list).
     * Shows a blue notification confirming which loco is now active.
     */
    private void doNextTrain() {
        java.util.ArrayList<uk.ac.leedsbeckett.oop.Locomotive> locos = getLocomotives();

        // Nothing to switch to if no locomotives exist yet
        if (locos.isEmpty()) {
            notify("No trains on the track yet. Add a loco first.", new Color(140, 0, 0));
            return;
        }

        // Calculate the index of the next locomotive (wrap around if needed)
        int idx = currentLocoId; // currentLocoId is 1-based, so this is already "next index"
        if (idx >= locos.size()) idx = 0;

        currentLocoId = idx + 1;
        currentSpeed  = 4;   // reset the tracked speed for the newly selected loco
        updateStatus();
        notify("Switched to Loco #" + currentLocoId + " (" + (idx + 1) + " of " + locos.size() + ")  |  Use Start/Stop/Speed to control it", new Color(70, 100, 180));
    }

    // ── Manual panel (left) ───────────────────────────────────────────────────

    /**
     * Builds and adds the left-side manual panel to the window.
     * The panel is 220 px wide and contains:
     *  - A yellow "MANUAL" header label
     *  - A scrollable JTextArea with full usage instructions, colour key,
     *    and advice on what to do if trains get stuck
     *
     * The manual removes the need for users to look at the source code or an
     * external document while the app is running.
     */
    private void addManualPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(15, 15, 40));
        panel.setPreferredSize(new Dimension(220, 0));

        // Yellow header label at the top of the manual panel
        JLabel title = new JLabel("  MANUAL", JLabel.LEFT);
        title.setFont(new Font("Arial", Font.BOLD, 14));
        title.setForeground(Color.YELLOW);
        title.setBackground(new Color(20, 20, 80));
        title.setOpaque(true);
        title.setBorder(BorderFactory.createEmptyBorder(8, 8, 6, 8));

        // Multi-line scrollable text area with all instructions
        JTextArea manual = new JTextArea();
        manual.setEditable(false);
        manual.setBackground(new Color(15, 15, 40));
        manual.setForeground(new Color(190, 210, 255));
        manual.setFont(new Font("Consolas", Font.PLAIN, 12));
        manual.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        manual.setLineWrap(true);
        manual.setWrapStyleWord(true);
        manual.setText(
            "HOW TO USE\n" +
            "══════════════\n\n" +
            "ABOUT\n" +
            "  Shows the author name.\n\n" +
            "ADD LOCO\n" +
            "  Adds a normal loco at\n" +
            "  the track start (3,2).\n" +
            "  The notification bar\n" +
            "  shows the new loco ID.\n\n" +
            "ADD SLOW LOCO\n" +
            "  Adds a slower loco at\n" +
            "  position (7,7).\n\n" +
            "START\n" +
            "  Starts the active loco.\n" +
            "  Notification confirms\n" +
            "  the ID that started.\n\n" +
            "STOP\n" +
            "  Stops the active loco.\n" +
            "  Notification confirms\n" +
            "  which ID was stopped.\n\n" +
            "SPEED UP / DOWN\n" +
            "  Changes speed by 1.\n" +
            "  Range: 1-10.\n\n" +
            "ADD CARRIAGE\n" +
            "  Attaches a carriage to\n" +
            "  the active loco.\n\n" +
            "DETACH CARRIAGE\n" +
            "  Removes the carriage.\n\n" +
            "RESET\n" +
            "  Clears the track and\n" +
            "  puts loco #1 back at\n" +
            "  the start.\n\n" +
            "══════════════\n" +
            "IF TRAINS GET STUCK:\n\n" +
            "  1. Press the orange\n" +
            "     UNSTICK button.\n\n" +
            "  2. If still stuck,\n" +
            "     press RESET.\n\n" +
            "  3. Only run ONE train\n" +
            "     at a time on the\n" +
            "     oval track to avoid\n" +
            "     collisions.\n\n" +
            "══════════════\n" +
            "NOTIFICATION COLOURS:\n\n" +
            "  GREEN  = started/added\n" +
            "  RED    = stopped/reset\n" +
            "  ORANGE = speed/warning\n" +
            "  PURPLE = carriage\n" +
            "  BLUE   = info/about\n\n" +
            "STATUS (top of right\n" +
            "panel) shows which loco\n" +
            "is active and its speed.\n"
        );

        JScrollPane scroll = new JScrollPane(manual);
        scroll.setBorder(null);
        panel.add(title, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);

        // Attach the manual panel to the left edge of the main window
        getContentPane().add(panel, BorderLayout.WEST);
    }

    // ── Button panel (right) ──────────────────────────────────────────────────

    /**
     * Builds and adds the right-side command-button panel to the window.
     * The panel is 190 px wide and contains (top to bottom):
     *  - A "COMMANDS" header
     *  - The status label (active loco + speed)
     *  - Prev / Next Train switcher buttons
     *  - The notification banner label
     *  - Grouped action buttons: INFO, LOCOMOTIVE, CARRIAGE, IF STUCK, SYSTEM
     *
     * Each button calls the appropriate private action method when clicked.
     */
    private void addButtonPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(25, 25, 55));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 10, 8));
        panel.setPreferredSize(new Dimension(190, 0));

        // Section header label at the top of the right panel
        JLabel title = new JLabel("COMMANDS");
        title.setFont(new Font("Arial", Font.BOLD, 16));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(CENTER_ALIGNMENT);
        panel.add(title);
        panel.add(Box.createVerticalStrut(4));

        // Status label showing which loco is active and its speed
        statusLabel = new JLabel("<html>Active Loco: <b>#1</b>&nbsp;|&nbsp;Speed: <b>4/10</b></html>");
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        statusLabel.setForeground(new Color(160, 210, 255));
        statusLabel.setAlignmentX(CENTER_ALIGNMENT);
        panel.add(statusLabel);
        panel.add(Box.createVerticalStrut(6));

        // Row of two buttons to switch the active locomotive left or right
        JPanel switchPanel = new JPanel(new java.awt.GridLayout(1, 2, 4, 0));
        switchPanel.setBackground(new Color(25, 25, 55));
        switchPanel.setMaximumSize(new Dimension(174, 34));
        switchPanel.setAlignmentX(CENTER_ALIGNMENT);
        JButton prevBtn = new JButton("◀ Prev Train");
        prevBtn.setFont(new Font("Arial", Font.BOLD, 11));
        prevBtn.setBackground(new Color(50, 80, 160));
        prevBtn.setForeground(Color.WHITE);
        prevBtn.setFocusPainted(false);
        prevBtn.addActionListener(e -> doPrevTrain());
        JButton nextBtn = new JButton("Next Train ▶");
        nextBtn.setFont(new Font("Arial", Font.BOLD, 11));
        nextBtn.setBackground(new Color(50, 80, 160));
        nextBtn.setForeground(Color.WHITE);
        nextBtn.setFocusPainted(false);
        nextBtn.addActionListener(e -> doNextTrain());
        switchPanel.add(prevBtn);
        switchPanel.add(nextBtn);
        panel.add(switchPanel);
        panel.add(Box.createVerticalStrut(6));

        // Notification banner — colour changes with each action to give feedback
        notifyLabel = new JLabel("<html><b>\u27A4</b> Starting up...</html>");
        notifyLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        notifyLabel.setForeground(Color.WHITE);
        notifyLabel.setBackground(new Color(0, 120, 0));
        notifyLabel.setOpaque(true);
        notifyLabel.setMaximumSize(new Dimension(174, 60));
        notifyLabel.setPreferredSize(new Dimension(174, 60));
        notifyLabel.setAlignmentX(CENTER_ALIGNMENT);
        notifyLabel.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        panel.add(notifyLabel);
        panel.add(Box.createVerticalStrut(10));

        // ── INFO section ──────────────────────────────────────────────────────
        addSectionLabel(panel, "── INFO ──");
        addBtn(panel, "About",             new Color(70, 130, 180),  this::doAbout);
        panel.add(Box.createVerticalStrut(6));

        // ── LOCOMOTIVE section ────────────────────────────────────────────────
        addSectionLabel(panel, "── LOCOMOTIVE ──");
        addBtn(panel, "Add Loco",          new Color(34, 139, 34),   this::doAddLoco);
        addBtn(panel, "Add Slow Loco",     new Color(0, 110, 0),     this::doAddSlowLoco);
        addBtn(panel, "Start",             new Color(0, 170, 0),     this::doStart);
        addBtn(panel, "Stop",              new Color(200, 50, 50),   this::doStop);
        panel.add(Box.createVerticalStrut(3));
        addBtn(panel, "Speed Up  (+1)",    new Color(160, 110, 0),   this::doSpeedUp);
        addBtn(panel, "Speed Down (-1)",   new Color(120, 80, 0),    this::doSpeedDown);
        panel.add(Box.createVerticalStrut(6));

        // ── CARRIAGE section ──────────────────────────────────────────────────
        addSectionLabel(panel, "── CARRIAGE ──");
        addBtn(panel, "Add Carriage",      new Color(100, 60, 160),  this::doAddCarriage);
        addBtn(panel, "Detach Carriage",   new Color(75, 40, 120),   this::doDetachCarriage);
        panel.add(Box.createVerticalStrut(6));

        // ── IF STUCK section ──────────────────────────────────────────────────
        addSectionLabel(panel, "── IF STUCK ──");
        addBtn(panel, "UNSTICK TRAINS",    new Color(200, 100, 0),   this::doUnstick);
        panel.add(Box.createVerticalStrut(6));

        // ── SYSTEM section ────────────────────────────────────────────────────
        addSectionLabel(panel, "── SYSTEM ──");
        addBtn(panel, "RESET",             new Color(180, 0, 0),     this::doReset);
        addBtn(panel, "RESTART APP",       new Color(100, 0, 100),   this::doRestartApp);

        // Attach the button panel to the right edge of the main window
        getContentPane().add(panel, BorderLayout.EAST);
    }

    /**
     * Creates and adds a small grey section-header label to the given panel.
     * These are purely decorative dividers that group related buttons together
     * (e.g., "── LOCOMOTIVE ──", "── CARRIAGE ──").
     *
     * @param panel the panel to add the section label to
     * @param text  the label text to display
     */
    private void addSectionLabel(JPanel panel, String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Arial", Font.BOLD, 11));
        lbl.setForeground(new Color(130, 170, 220));
        lbl.setAlignmentX(CENTER_ALIGNMENT);
        panel.add(lbl);
        panel.add(Box.createVerticalStrut(3));
    }

    /**
     * Creates a styled JButton and adds it to the given panel.
     * All buttons share the same fixed size, white text, and flat style.
     * Clicking the button invokes the provided action (passed as a method reference).
     *
     * @param panel  the panel to add the button to
     * @param label  the text shown on the button face
     * @param color  the background colour of the button
     * @param action the action to run when the button is clicked
     */
    private void addBtn(JPanel panel, String label, Color color, Runnable action) {
        JButton btn = new JButton(label);
        btn.setFont(new Font("Arial", Font.BOLD, 12));
        btn.setBackground(color);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setMaximumSize(new Dimension(174, 34));
        btn.setPreferredSize(new Dimension(174, 34));
        btn.setAlignmentX(CENTER_ALIGNMENT);
        btn.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        // Wire the button click to the provided action method reference
        btn.addActionListener(e -> action.run());
        panel.add(btn);
        panel.add(Box.createVerticalStrut(3));
    }

    // ── Style command field ───────────────────────────────────────────────────

    /**
     * Uses reflection to access the private commandLine JTextField from the base
     * class and styles it with a bright yellow background and orange border so
     * it is clearly visible. Also adds a hint label above it showing all valid
     * typed commands the user can enter.
     */
    private void styleCommandField() {
        try {
            // Access the private field from the base class using reflection
            Field f = OOPrailwaySim.class.getDeclaredField("commandLine");
            f.setAccessible(true);
            JTextField cmdField = (JTextField) f.get(this);

            // Style the text field to stand out with a bright yellow background
            cmdField.setBackground(new Color(255, 255, 150));
            cmdField.setForeground(Color.BLACK);
            cmdField.setFont(new Font("Arial", Font.BOLD, 15));
            cmdField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(255, 80, 0), 3),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)
            ));

            // Add a hint label above the text field showing available commands
            JPanel parent = (JPanel) cmdField.getParent();
            if (parent != null) {
                JLabel hint = new JLabel(
                    "  OR TYPE COMMAND + ENTER:   "
                    + "addloco x y  |  addslowloco x y  |  start  |  stop  |  speed id val  |  reset  |  about");
                hint.setFont(new Font("Arial", Font.BOLD, 12));
                hint.setForeground(new Color(120, 0, 0));
                hint.setBackground(new Color(255, 230, 100));
                hint.setOpaque(true);
                parent.add(hint, BorderLayout.NORTH);
            }
        } catch (Exception e) {
            System.out.println("styleCommandField: " + e.getMessage());
        }
    }

    // ── Button actions ────────────────────────────────────────────────────────

    /**
     * Delegates to the about() method which shows the About popup dialog.
     * This wrapper exists so the button panel can reference it as a method
     * reference (this::doAbout).
     */
    private void doAbout() {
        about();
    }

    /**
     * Adds a new normal-speed NewLoco to the track at grid position (3, 2)
     * (the standard start of the oval). The new locomotive becomes the active
     * loco (currentLocoId is updated to its assigned ID). A green notification
     * is shown confirming the ID and prompting the user to press Start.
     */
    private void doAddLoco() {
        try {
            NewLoco loco = new NewLoco(getWorld(), 3, 2);
            currentLocoId = addLocomotive(loco);    // addLocomotive returns the assigned ID
            updateStatus();
            notify("Loco added  |  ID: #" + currentLocoId + "  |  Press START to make it move", new Color(34, 139, 34));
        } catch (Exception e) {
            notify("Could not add loco: " + e.getMessage() + "  |  Try pressing RESET first", new Color(160, 0, 0));
        }
    }

    /**
     * Adds a new slow-speed SlowLoco to the track at grid position (7, 7)
     * (placed partway around the oval so it does not immediately collide with
     * any loco added at the default start). A green notification confirms the ID.
     */
    private void doAddSlowLoco() {
        try {
            SlowLoco slow = new SlowLoco(getWorld(), 7, 7);
            currentLocoId = addLocomotive(slow);    // addLocomotive returns the assigned ID
            updateStatus();
            notify("Slow Loco added  |  ID: #" + currentLocoId + "  |  Press START to make it move", new Color(0, 110, 0));
        } catch (Exception e) {
            notify("Could not add slow loco: " + e.getMessage() + "  |  Try pressing RESET first", new Color(160, 0, 0));
        }
    }

    /**
     * Starts the currently selected locomotive (identified by currentLocoId).
     * If the simulation engine is not already running it is also started here,
     * because a locomotive will not move without the engine ticking.
     * A green notification confirms which loco started.
     */
    private void doStart() {
        try {
            startLocomotive(currentLocoId);
            // Ensure the simulation engine is running so the loco actually moves
            if (!isSimulationRunning()) startSimulation();
            notify("Loco #" + currentLocoId + " is now RUNNING  |  Watch it move on the track!", new Color(0, 150, 0));
        } catch (Exception e) {
            notify("Could not start: " + e.getMessage() + "  |  Press RESET then try again", new Color(160, 0, 0));
        }
    }

    /**
     * Stops the currently selected locomotive (identified by currentLocoId).
     * The simulation engine keeps running so other locomotives (if any) continue
     * to move. A red notification confirms the stop.
     */
    private void doStop() {
        try {
            stopLocomotive(currentLocoId);
            notify("Loco #" + currentLocoId + " is STOPPED  |  Press START when ready to move again", new Color(180, 50, 50));
        } catch (Exception e) {
            notify("Could not stop: " + e.getMessage(), new Color(160, 0, 0));
        }
    }

    /**
     * Increases the speed of the active locomotive by 1, capped at a maximum
     * of 10. Updates the status label and shows an orange notification with
     * the new speed value.
     */
    private void doSpeedUp() {
        currentSpeed = Math.min(currentSpeed + 1, 10);   // do not exceed 10
        setLocomotiveSpeed(currentLocoId, currentSpeed);
        updateStatus();
        notify("Loco #" + currentLocoId + " speed UP  |  Now at " + currentSpeed + " / 10", new Color(160, 110, 0));
    }

    /**
     * Decreases the speed of the active locomotive by 1, with a minimum of 1
     * (speed 0 would stop the loco, which is handled by the Stop button).
     * Updates the status label and shows an orange notification with the new speed.
     */
    private void doSpeedDown() {
        currentSpeed = Math.max(currentSpeed - 1, 1);    // do not go below 1
        setLocomotiveSpeed(currentLocoId, currentSpeed);
        updateStatus();
        notify("Loco #" + currentLocoId + " speed DOWN  |  Now at " + currentSpeed + " / 10", new Color(120, 80, 0));
    }

    /**
     * Creates a new Carriage and attaches it to the active locomotive.
     * The carriage will trail behind the loco as it moves around the track.
     * A purple notification confirms the attachment.
     */
    private void doAddCarriage() {
        try {
            Carriage carriage = new Carriage(getWorld());
            addCarriageToLocomotive(currentLocoId, carriage);
            notify("Carriage attached to Loco #" + currentLocoId + "  |  It will trail behind on the track", new Color(100, 60, 160));
        } catch (Exception e) {
            notify("Could not add carriage: " + e.getMessage() + "  |  Make sure the loco is running first", new Color(160, 0, 0));
        }
    }

    /**
     * Removes the carriage from the currently active locomotive.
     * A purple notification confirms the detachment. If no carriage is attached,
     * the caught exception message is shown in a red notification instead.
     */
    private void doDetachCarriage() {
        try {
            detachCarriageFromLocomotive(currentLocoId);
            notify("Carriage detached from Loco #" + currentLocoId, new Color(75, 40, 120));
        } catch (Exception e) {
            notify("Could not detach: " + e.getMessage(), new Color(160, 0, 0));
        }
    }

    // ── Full restart — relaunches the JVM fresh ───────────────────────────────

    /**
     * Performs a complete application restart by launching a brand-new JVM
     * process and then exiting the current one. This is the nuclear option for
     * when the simulation state has become completely corrupted and cannot be
     * recovered by RESET or UNSTICK.
     *
     * Uses ProcessBuilder with the current java.home and java.class.path system
     * properties so the new process uses exactly the same JDK and classpath.
     */
    private void doRestartApp() {
        try {
            // Build the path to the java executable used to run this application
            String java = System.getProperty("java.home") + "/bin/java.exe";

            // Use the same classpath so the new JVM can find RailwaySim and the library
            String cp = System.getProperty("java.class.path");

            // Start a fresh JVM running RailwaySim in the same working directory
            new ProcessBuilder(java, "-cp", cp, "RailwaySim")
                .directory(new java.io.File(System.getProperty("user.dir")))
                .start();
        } catch (Exception e) {
            notify("Could not restart: " + e.getMessage(), new Color(160, 0, 0));
            return;
        }

        // Shut down the current JVM instance so only the new window remains
        System.exit(0);
    }

    // ── about() ───────────────────────────────────────────────────────────────

    /**
     * Overrides the abstract about() method required by OOPrailwaySim.
     * Instead of printing to the output box, this shows a styled HTML popup
     * dialog (JOptionPane) containing the project title, the author's name,
     * and a bullet-point list of all features.
     */
    @Override
    public void about() {
        String message =
            "<html>" +
            "<div style='font-family:Arial; padding:10px;'>" +
            "<h2 style='color:#003399;'>OOP Railway Simulation</h2>" +
            "<hr/>" +
            "<p><b>Author:</b> Afolabi Ifeoluwa Faiza</p>" +
            "<hr/>" +
            "<b>Features:</b><br/><br/>" +
            "&nbsp;&nbsp;&#8226; Animated oval railway track<br/>" +
            "&nbsp;&nbsp;&#8226; Add normal and slow locomotives<br/>" +
            "&nbsp;&nbsp;&#8226; Start and stop locomotives<br/>" +
            "&nbsp;&nbsp;&#8226; Adjust locomotive speed (1 to 10)<br/>" +
            "&nbsp;&nbsp;&#8226; Attach and detach carriages<br/>" +
            "&nbsp;&nbsp;&#8226; Reset simulation at any time<br/>" +
            "&nbsp;&nbsp;&#8226; Unstick frozen trains<br/>" +
            "&nbsp;&nbsp;&#8226; Live notification system<br/>" +
            "&nbsp;&nbsp;&#8226; On-screen manual and command guide<br/>" +
            "</div></html>";

        // Display as a modal information popup — nothing is written to the output box
        javax.swing.JOptionPane.showMessageDialog(
            this,
            message,
            "About – OOP Railway Simulation",
            javax.swing.JOptionPane.INFORMATION_MESSAGE
        );
    }

    // ── processCommand() ──────────────────────────────────────────────────────

    /**
     * Overrides the abstract processCommand() method required by OOPrailwaySim.
     * This method is called automatically by the base class whenever the user
     * types a command into the yellow text field and presses Enter.
     *
     * Supported commands:
     *  about                      — shows the About popup
     *  reset                      — resets the simulation
     *  unstick                    — stops all trains and resets
     *  start [id]                 — starts the active (or specified) loco
     *  stop  [id]                 — stops the active (or specified) loco
     *  addloco x y                — adds a NewLoco at grid position (x, y)
     *  addslowloco x y            — adds a SlowLoco at grid position (x, y)
     *  addcarriage                — attaches a carriage to the active loco
     *  detachcarriage             — removes the carriage from the active loco
     *  speed id value             — sets the speed of loco #id to value (1–10)
     *  toggle id                  — toggles crossing #id (for figure-8 layouts)
     *
     * Any unrecognised command shows a red notification pointing the user to
     * the manual panel on the left.
     *
     * @param command the raw text string typed by the user
     */
    @Override
    public void processCommand(String command) {
        // Ignore blank or null input
        if (command == null || command.trim().isEmpty()) return;

        // Split the input into tokens: the first is the command, rest are arguments
        String[] parts = command.trim().split("\\s+");
        String cmd = parts[0].toLowerCase();

        try {
            switch (cmd) {
                case "about":
                    doAbout();
                    break;

                case "reset":
                    doReset();
                    break;

                case "unstick":
                    doUnstick();
                    break;

                case "start":
                    // Optional ID argument: "start 2" switches to loco 2 and starts it
                    if (parts.length >= 2) currentLocoId = Integer.parseInt(parts[1]);
                    doStart();
                    break;

                case "stop":
                    // Optional ID argument: "stop 2" switches to loco 2 and stops it
                    if (parts.length >= 2) currentLocoId = Integer.parseInt(parts[1]);
                    doStop();
                    break;

                case "addloco":
                    // "addloco x y" places a loco at the specified grid position
                    if (parts.length >= 3) {
                        NewLoco loco = new NewLoco(getWorld(), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                        currentLocoId = addLocomotive(loco);
                        updateStatus();
                        notify("Loco added  |  ID: #" + currentLocoId + "  |  Press START to move it", new Color(34, 139, 34));
                    } else {
                        // No position given — fall back to the default position
                        doAddLoco();
                    }
                    break;

                case "addslowloco":
                    // "addslowloco x y" places a slow loco at the specified grid position
                    if (parts.length >= 3) {
                        SlowLoco slow = new SlowLoco(getWorld(), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                        currentLocoId = addLocomotive(slow);
                        updateStatus();
                        notify("Slow Loco added  |  ID: #" + currentLocoId + "  |  Press START to move it", new Color(0, 110, 0));
                    } else {
                        // No position given — fall back to the default position
                        doAddSlowLoco();
                    }
                    break;

                case "addcarriage":
                    doAddCarriage();
                    break;

                case "detachcarriage":
                    doDetachCarriage();
                    break;

                case "speed":
                    // "speed id value" — e.g. "speed 1 8" sets loco 1 to speed 8
                    if (parts.length >= 3) {
                        currentLocoId = Integer.parseInt(parts[1]);
                        currentSpeed  = Integer.parseInt(parts[2]);
                        setLocomotiveSpeed(currentLocoId, currentSpeed);
                        updateStatus();
                        notify("Loco #" + currentLocoId + " speed set to " + currentSpeed + " / 10", new Color(160, 110, 0));
                    }
                    break;

                case "toggle":
                    // "toggle id" flips a level crossing — used on figure-8 track layouts
                    int id = parts.length >= 2 ? Integer.parseInt(parts[1]) : 0;
                    toggleCrossing(id);
                    notify("Crossing #" + id + " toggled", new Color(80, 80, 80));
                    break;

                default:
                    // Unknown command — guide the user to the manual
                    notify("Unknown command: '" + cmd + "'  |  Check the manual on the left for valid commands", new Color(140, 0, 0));
                    break;
            }
        } catch (NumberFormatException e) {
            // User typed a non-numeric value where a number was expected
            notify("Invalid number entered: " + e.getMessage(), new Color(140, 0, 0));
        } catch (Exception e) {
            // Any other error — suggest recovery options
            notify("Error: " + e.getMessage() + "  |  Try pressing UNSTICK or RESET", new Color(140, 0, 0));
        }
    }
}
