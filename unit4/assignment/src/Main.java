/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 9th, 2026
Description: Starts the Train Dispatch & Rail Switching Simulator. Loads saved incoming and held
             trains, then opens the Swing window where users can register trains and watch them move
             through the junction.
*/

import gui.MainFrame;
import java.io.IOException;
import java.nio.file.Path;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import simulation.DispatchEngine;
import util.TrainFileReader;

/** Launches the train dispatch simulator. */
public final class Main {
    private Main() {}

    /** Loads train data and opens the application window on the Swing event thread. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            DispatchEngine engine = new DispatchEngine();
            TrainFileReader files = new TrainFileReader(Path.of("data"));
            try {
                String warning = files.load(engine);
                new MainFrame(engine, files, warning).setVisible(true);
            } catch (IOException exception) {
                JOptionPane.showMessageDialog(null, "Could not start the train simulator. " + exception.getMessage(),
                        "Train Dispatch", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
