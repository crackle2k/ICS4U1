/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 9th, 2026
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

    /** Builds a window for an engine whose initial train data has already been loaded. */
    public MainFrame(DispatchEngine engine, TrainFileReader files, String loadWarning) throws IOException {
        super("Train Dispatch & Rail Switching Simulator");
        this.engine = engine;
        this.files = files;
        tracks = new TrackPanel(engine);
        controls = new ControlPanel(engine, this::refresh, this::startSimulation, this::shutdown);
        timer = new Timer(SimulationConfig.TIMER_DELAY, event -> tick());

        setSize(SimulationConfig.WINDOW_WIDTH, SimulationConfig.WINDOW_HEIGHT);
        setMinimumSize(new Dimension(SimulationConfig.WINDOW_WIDTH - 40, SimulationConfig.WINDOW_HEIGHT - 60));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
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

    private void startSimulation() {
        if (started) {
            return;
        }
        started = true;
        controls.markStarted();
        lastTick = System.nanoTime();
        engine.advance(0);
        refresh();
        timer.start();
    }

    private void tick() {
        long now = System.nanoTime();
        engine.advance((now - lastTick) / 1_000_000_000.0);
        lastTick = now;
        refresh();
    }

    private void refresh() {
        status.refresh(engine, started);
        tracks.repaint();
    }

    private void shutdown() {
        boolean running = timer.isRunning();
        timer.stop();
        try {
            files.save(engine);
            dispose();
        } catch (IOException exception) {
            status.setFileWarning("Could not save train data. " + exception.getMessage());
            if (running) {
                lastTick = System.nanoTime();
                timer.start();
            }
        }
    }
}
