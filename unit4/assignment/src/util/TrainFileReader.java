/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 11th, 2026
Description: Loads and saves trains in the incoming queues and holding siding. Reports invalid
records and saves remaining trains on exit.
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

    public TrainFileReader(File directory) {
        this.directory = directory;
        incoming = new File(directory, "incoming.txt");
        siding = new File(directory, "siding.txt");
    }

    /** Loads the two train files and returns any warnings. */
    public String load(DispatchEngine engine) {
        return (readFile(incoming, false, engine) + readFile(siding, true, engine)).trim();
    }

    /** Saves the remaining trains when the window closes. */
    public void save(DispatchEngine engine) throws IOException {
        if (!directory.isDirectory() && !directory.mkdirs()) {
            throw new IOException("Could not create " + directory.getPath() + ".");
        }
        writeFile(incoming, engine.getIncomingForSave(), incomingDelimiter);
        writeFile(siding, engine.getSidingForSave(), sidingDelimiter);
    }

    private String readFile(File file, boolean held, DispatchEngine engine) {
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            return readTrains(reader, file, held, engine);
        } catch (IOException exception) {
            return "Could not read " + file.getName() + ". ";
        }
    }

    private String readTrains(BufferedReader reader, File file, boolean held, DispatchEngine engine) throws IOException {
        /*
         * Registers valid records and remembers the separator used by the first valid row.
         * @param reader Reader for the saved records.
         * @param file Path used to identify the records in warnings.
         * @param held Whether the records contain held trains.
         * @param engine Dispatch engine that receives the loaded trains.
         * @return A count of skipped records and the first problem, or an empty string.
         */
        int lineNumber = 0;
        int skippedRows = 0;
        int firstProblemLine = 0;
        String firstProblem = "";
        boolean foundFormat = false;
        String line;
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            line = line.trim();
            if (line.isEmpty()) {
                continue;
            }
            boolean usesCommas = line.contains(",");
            try {
                String[] fields = usesCommas ? line.split(",", -1) : line.split("\\s+");
                if (fields.length != 3 && (usesCommas || fields.length != 2)) {
                    throw new IllegalArgumentException("Expected ID, length, and arrival time.");
                }
                // Older space-separated rows can omit the arrival time.
                Train train = InputValidator.parseTrain(fields[0], fields[1], fields.length == 3 ? fields[2] : "0");
                if (held) {
                    engine.loadHeldTrain(train);
                } else {
                    engine.register(train);
                }

                if (!foundFormat) {
                    if (held) {
                        sidingDelimiter = usesCommas ? "," : " ";
                    } else {
                        incomingDelimiter = usesCommas ? "," : " ";
                    }
                    foundFormat = true;
                }
            } catch (IllegalArgumentException exception) {
                if (skippedRows == 0) {
                    firstProblem = exception.getMessage();
                    firstProblemLine = lineNumber;
                }
                skippedRows++;
            }
        }

        if (skippedRows == 0) {
            return "";
        }
        String summary = "Skipped " + skippedRows + " in " + file.getName() + ". ";
        return summary + "Line " + firstProblemLine + " — " + firstProblem + " ";
    }

    private void writeFile(File file, Iterable<Train> trains, String delimiter) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            for (Train train : trains) {
                writer.write(train.getId() + delimiter + train.getLength() + delimiter + train.getRemainingArrivalTime());
                writer.newLine();
            }
        }
    }
}
