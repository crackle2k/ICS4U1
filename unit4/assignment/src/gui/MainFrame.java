/*
Authors: Dinesh Sinnathamby and Roy Lu
Last modified: December 11, 2026
Description: Assembles the simulator window and uses a Swing timer to advance the dispatch engine
and refresh the displays. Saves the remaining trains when the application closes.
*/

package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.Timer;
import simulation.DispatchEngine;
import simulation.SimulationConfig;
import util.TrainFileReader;

/** Connects the Swing panels, dispatch engine, timer, and save operation. */
public final class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    private final transient DispatchEngine engine;
    private final transient TrainFileReader files;
    private final ControlPanel controls;
    private final StatusPanel status = new StatusPanel();
    private final TrackPanel tracks;
    private final Timer timer;
    private boolean started;
    private long lastTick;

    public MainFrame(DispatchEngine engine, TrainFileReader files, String loadWarning) throws IOException {
        /*
         * Builds the simulator window and connects the panels and timer.
         * @param engine Dispatch engine with the initial trains loaded.
         * @param files Reader that saves the remaining trains on exit.
         * @param loadWarning Warning text from loading the saved trains.
         * No return value.
         */
        super("Train Dispatch & Rail Switching Simulator");
        this.engine = engine;
        this.files = files;
        tracks = new TrackPanel(engine);
        controls = new ControlPanel(engine, this::refresh, this::startSimulation, this::shutdown);
        timer = new Timer(SimulationConfig.timerDelay, event -> tick());

        setSize(SimulationConfig.windowWidth, SimulationConfig.windowHeight);
        setMinimumSize(new Dimension(SimulationConfig.windowWidth - 40, SimulationConfig.windowHeight - 60));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                /*
                 * Saves the remaining trains when the user closes the window.
                 * @param event Swing notification that the user requested to close the window.
                 * No return value.
                 */
                shutdown();
            }
        });

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        content.add(controls, BorderLayout.NORTH);
        JPanel display = new JPanel(new BorderLayout(0, 10));
        display.add(tracks, BorderLayout.NORTH);
        display.add(status, BorderLayout.CENTER);
        content.add(display, BorderLayout.CENTER);
        setContentPane(content);
        status.setFileWarning(loadWarning);
        refresh();
    }

    private void startSimulation() {
        /*
         * Starts the timer and dispatches any train that is already ready.
         * No parameters or return value.
         */
        if (started) {
            return;
        }
        started = true;
        controls.disableStartButton();
        lastTick = System.nanoTime();
        engine.advance(0);
        refresh();
        timer.start();
    }

    private void tick() {
        /*
         * Advances the engine by the time since the previous tick and redraws the display.
         * No parameters or return value.
         */
        long currentTick = System.nanoTime();
        engine.advance((currentTick - lastTick) / 1_000_000_000.0);
        lastTick = currentTick;
        refresh();
    }

    private void refresh() {
        /*
         * Updates the status panel and schedules a repaint of the tracks.
         * No parameters or return value.
         */
        status.refresh(engine, started);
        tracks.repaint();
    }

    private void shutdown() {
        /*
         * Saves and closes the window. Resumes the timer if saving fails and the timer was running.
         * No parameters or return value.
         */
        boolean wasRunning = timer.isRunning();
        timer.stop();

        try {
            files.save(engine);
        } catch (IOException exception) {
            status.setFileWarning("Could not save train data. " + exception.getMessage());
            if (wasRunning) {
                lastTick = System.nanoTime();
                timer.start();
            }
            return;
        }

        dispose();
    }
}
