/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 11th, 2026
Description: Loads and saves train data.
*/

package util;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import model.Train;
import simulation.DispatchEngine;

/** Loads and saves the incoming queues and siding in the project's data directory. */
public final class TrainFileReader {
    private final File directory;
    private final File incoming;
    private final File siding;
    private String incomingDelimiter = ",";
    private String sidingDelimiter = ",";

    /**
     * Locates the two train files.
     * @param directory Train data folder.
     */
    public TrainFileReader(File directory) {
        this.directory = directory;
        incoming = new File(directory, "incoming.txt");
        siding = new File(directory, "siding.txt");
    }

    /**
     * Loads incoming and held trains.
     * @param engine Engine to load.
     * @return Load warnings, or an empty string.
     */
    public String load(DispatchEngine engine) {
        return (readFile(incoming, false, engine) + readFile(siding, true, engine)).trim();
    }

    /**
     * Saves the remaining trains.
     * @param engine Engine to save.
     * @throws IOException if the files cannot be written
     */
    public void save(DispatchEngine engine) throws IOException {
        // Create the data folder if it is missing.
        if (!directory.isDirectory() && !directory.mkdirs()) {
            throw new IOException("Could not create " + directory.getPath() + ".");
        }
        writeFile(incoming, engine.getIncomingForSave(), incomingDelimiter);
        writeFile(siding, engine.getSidingForSave(), sidingDelimiter);
    }

    private String readFile(File file, boolean held, DispatchEngine engine) {
        // Open one train file and close it when finished.
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            return readTrains(reader, file, held, engine);
        } catch (IOException exception) {
            // Report an unreadable file so the other file can still load.
            return "Could not read " + file.getName() + ". ";
        }
    }

    /**
     * Loads valid records and remembers their separator.
     * @param reader Reader for the saved records.
     * @param file Path used to identify the records in warnings.
     * @param held Whether the records contain held trains.
     * @param engine Dispatch engine that receives the loaded trains.
     * @return A count of skipped records and the first problem, or an empty string.
     * @throws IOException if the records cannot be read
     */
    private String readTrains(BufferedReader reader, File file, boolean held, DispatchEngine engine) throws IOException {
        int lineNumber = 0;
        int skippedRows = 0;
        int firstProblemLine = 0;
        String firstProblem = "";
        boolean foundFormat = false;
        String line;
        // Read one train record at a time.
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            line = line.trim();
            // Skip blank lines between records.
            if (line.isEmpty()) {
                continue;
            }
            boolean usesCommas = line.contains(",");
            // Check each record so a bad row does not stop the load.
            try {
                // Accept comma-separated and older space-separated records.
                String[] fields = usesCommas ? line.split(",", -1) : line.split("\\s+");
                // Reject rows with the wrong number of fields.
                if (fields.length != 3 && (usesCommas || fields.length != 2)) {
                    throw new IllegalArgumentException("Expected ID, length, and arrival time.");
                }
                // Older space-separated rows can omit the arrival time.
                Train train = Train.parseTrain(fields[0], fields[1], fields.length == 3 ? fields[2] : "0");
                // Load siding records as parked trains.
                if (held) {
                    engine.loadHeldTrain(train);
                } else {
                    // Register incoming records in their train queues.
                    engine.register(train);
                }

                // Remember the format of the first valid row for saving later.
                if (!foundFormat) {
                    // Update the separator for the siding file.
                    if (held) {
                        // Keep commas or spaces to match the source file.
                        sidingDelimiter = usesCommas ? "," : " ";
                    } else {
                        // Update the separator for the incoming file.
                        incomingDelimiter = usesCommas ? "," : " ";
                    }
                    foundFormat = true;
                }
            } catch (IllegalArgumentException exception) {
                // Report the first bad row and count the rest.
                if (skippedRows == 0) {
                    firstProblem = exception.getMessage();
                    firstProblemLine = lineNumber;
                }
                skippedRows++;
            }
        }

        // Leave the warning blank if every row loaded.
        if (skippedRows == 0) {
            return "";
        }
        String summary = "Skipped " + skippedRows + " in " + file.getName() + ". ";
        return summary + "Line " + firstProblemLine + " — " + firstProblem + " ";
    }

    private void writeFile(File file, Iterable<Train> trains, String delimiter) throws IOException {
        // Open the output file and close it after saving.
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            // Write one train record per line in save order.
            for (Train train : trains) {
                writer.write(train.getId() + delimiter + train.getLength() + delimiter + train.getRemainingArrivalTime());
                writer.newLine();
            }
        }
    }
}
