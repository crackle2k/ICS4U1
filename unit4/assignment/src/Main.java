/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 11th, 2026
Description: Loads saved trains and starts the simulator.
*/

/* Note: All train assets were drawn by us */

import java.io.File;
import java.io.IOException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** Launches the train dispatch simulator. */
public final class Main {
    /**
     * Schedules startup on the Swing event thread.
     * @param arguments Command-line arguments. The simulator uses none.
     */
    public static void main(String[] arguments) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                launchSimulator();
            }
        });
    }

    /** Loads the saved trains and opens the window. */
    private static void launchSimulator() {
        DispatchEngine engine = new DispatchEngine();
        File dataDirectory = new File("data");
        if (!new File("media/train").isDirectory()) {
            dataDirectory = new File("../data");
        }
        TrainFileReader files = new TrainFileReader(dataDirectory);
        MainFrame window;
        // Load the saved trains before opening the window.
        try {
            String loadWarning = files.load(engine);
            window = new MainFrame(engine, files, loadWarning);
        } catch (IOException exception) {
            // Show why startup failed and leave the window closed.
            JOptionPane.showMessageDialog(null, "Startup failed. " + exception.getMessage(),
                    "Train Dispatch", JOptionPane.ERROR_MESSAGE);
            return;
        }

        window.setVisible(true);
    }
}
