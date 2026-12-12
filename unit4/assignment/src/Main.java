/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 11th, 2026
Description: Starts the Train Dispatch & Rail Switching Simulator. Loads saved incoming and held
trains, then opens the Swing window where users can register trains and watch them move
through the junction.
*/

/* Note: All train assets were drawn by us */

import gui.MainFrame;
import java.io.File;
import java.io.IOException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import simulation.DispatchEngine;
import util.TrainFileReader;

/** Launches the train dispatch simulator. */
public final class Main {
    public static void main(String[] arguments) {
        /*
         * Schedules startup on the Swing event thread.
         * @param arguments Command-line arguments. The simulator uses none.
         * No return value.
         */
        SwingUtilities.invokeLater(Main::launchSimulator);
    }

    private static void launchSimulator() {
        /*
         * Loads the saved trains and opens the simulator window.
         * No parameters or return value.
         */
        DispatchEngine engine = new DispatchEngine();
        TrainFileReader files = new TrainFileReader(new File("data"));
        MainFrame window;
        try {
            String loadWarning = files.load(engine);
            window = new MainFrame(engine, files, loadWarning);
        } catch (IOException exception) {
            JOptionPane.showMessageDialog(null, "Startup failed. " + exception.getMessage(),
                    "Train Dispatch", JOptionPane.ERROR_MESSAGE);
            return;
        }

        window.setVisible(true);
    }
}
