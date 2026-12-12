/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 11th, 2026
Description: Runs the simulator window and saves trains on exit.
*/

package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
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

    /**
     * Connects the panels to the engine and timer.
     * @param engine Dispatch engine with the initial trains loaded.
     * @param files Reader that saves the remaining trains on exit.
     * @param loadWarning Warning text from loading the saved trains.
     * @throws IOException if the sprites cannot be loaded
     */
    public MainFrame(DispatchEngine engine, TrainFileReader files, String loadWarning) throws IOException {
        super("Train Dispatch & Rail Switching Simulator");
        this.engine = engine;
        this.files = files;
        tracks = new TrackPanel(engine);
        controls = new ControlPanel(engine, this);
        timer = new Timer(SimulationConfig.timerDelay, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                tick();
            }
        });

        setSize(SimulationConfig.windowWidth, SimulationConfig.windowHeight);
        setMinimumSize(new Dimension(SimulationConfig.windowWidth, SimulationConfig.windowHeight - 60));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            /**
             * Saves the remaining trains before closing.
             * @param event Swing notification that the user requested to close the window.
             */
            @Override
            public void windowClosing(WindowEvent event) {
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

    /** Starts dispatch and the timer. */
    void startSimulation() {
        // Keep the same timer running if Start is pressed again.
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

    /** Advances dispatch and redraws the display. */
    private void tick() {
        long currentTick = System.nanoTime();
        engine.advance((currentTick - lastTick) / 1_000_000_000.0);
        lastTick = currentTick;
        refresh();
    }

    /** Updates the simulator display. */
    void refresh() {
        status.refresh(engine, started);
        tracks.repaint();
    }

    /** Saves and closes the window, or resumes after a save failure. */
    void shutdown() {
        boolean wasRunning = timer.isRunning();
        timer.stop();

        // Save the remaining trains before closing.
        try {
            files.save(engine);
        } catch (IOException exception) {
            // Keep the window open if saving fails.
            status.setFileWarning("Save failed. " + exception.getMessage());
            // Resume the timer only if it was running before the save.
            if (wasRunning) {
                lastTick = System.nanoTime();
                timer.start();
            }
            return;
        }

        dispose();
    }
}
