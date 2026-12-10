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
                JOptionPane.showMessageDialog(null, "Could not recover the previous train save. " + exception.getMessage(),
                        "Train Dispatch", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
