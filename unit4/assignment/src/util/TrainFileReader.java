/*
Authors: Dinesh Sinnathamby and Roy Lu
Last modified: December 11, 2026
Description: Loads and saves trains in the incoming queues and holding siding. Reports invalid
records and recovers pending saves if a previous write was interrupted.
*/

package util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import model.Train;
import simulation.DispatchEngine;

/** Loads and saves the incoming queues and siding in the project's data directory. */
public final class TrainFileReader {
    private static final String saveSeparator = "\n--siding--\n";
    private final Path directory;
    private final Path incoming;
    private final Path siding;
    private final Path pending;
    private String incomingDelimiter = ",";
    private String sidingDelimiter = ",";

    public TrainFileReader(Path directory) {
        /*
         * Sets the paths used for train data and pending saves.
         * @param directory Directory containing the simulator data files.
         * No return value.
         */
        this.directory = directory;
        incoming = directory.resolve("incoming.txt");
        siding = directory.resolve("siding.txt");
        pending = directory.resolve(".dispatch-save");
    }

    public String load(DispatchEngine engine) throws IOException {
        /*
         * Loads the saved trains and recovers any pending save.
         * @param engine Dispatch engine that receives the loaded trains.
         * @return Warning text for skipped records or file problems, or an empty string.
         */
        if (Files.exists(pending)) {
            String saved = Files.readString(pending);
            int divider = saved.indexOf(saveSeparator);
            if (divider < 0) {
                throw new IOException("The pending train save is incomplete.");
            }
            String incomingText = saved.substring(0, divider);
            String sidingText = saved.substring(divider + saveSeparator.length());
            String warning = readText(incomingText, incoming, false, engine) + readText(sidingText, siding, true, engine);
            try {
                finishSave(incomingText, sidingText);
            } catch (IOException exception) {
                warning += "Recovered the previous save. The data files could not yet be updated.";
            }
            return warning.strip();
        }
        return (readFile(incoming, false, engine) + readFile(siding, true, engine)).strip();
    }

    public void save(DispatchEngine engine) throws IOException {
        /*
         * Saves the remaining trains and any movement interrupted by exit.
         * @param engine Dispatch engine that supplies the trains to save.
         * No return value.
         */
        Files.createDirectories(directory);
        String incomingText = formatTrains(engine.getIncomingForSave(), incomingDelimiter);
        String sidingText = formatTrains(engine.getSidingForSave(), sidingDelimiter);

        // Write both lists to the pending save so load can recover an interrupted update.
        replaceFile(pending, incomingText + saveSeparator + sidingText);
        finishSave(incomingText, sidingText);
    }

    private String readFile(Path file, boolean held, DispatchEngine engine) {
        /*
         * Reads one train file and reports an error if it cannot be read.
         * @param file Path of the data file to open.
         * @param held Whether the file contains held trains.
         * @param engine Dispatch engine that receives the loaded trains.
         * @return Warning text, or an empty string when there are no warnings.
         */
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            return readTrains(reader, file, held, engine);
        } catch (IOException exception) {
            return "Could not read " + file.getFileName() + ". ";
        }
    }

    private String readText(String text, Path file, boolean held, DispatchEngine engine) throws IOException {
        /*
         * Reads one train list from the contents of a pending save.
         * @param text Saved records for one list.
         * @param file Path used to identify the list in warnings.
         * @param held Whether the list contains held trains.
         * @param engine Dispatch engine that receives the loaded trains.
         * @return Warning text, or an empty string when there are no warnings.
         */
        try (BufferedReader reader = new BufferedReader(new StringReader(text))) {
            return readTrains(reader, file, held, engine);
        }
    }

    private String readTrains(BufferedReader reader, Path file, boolean held, DispatchEngine engine) throws IOException {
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
            if (line.isBlank()) {
                continue;
            }
            boolean usesCommas = line.contains(",");
            try {
                String[] fields = usesCommas ? line.split(",", -1) : line.strip().split("\\s+");
                if (fields.length != 3 && (usesCommas || fields.length != 2)) {
                    throw new IllegalArgumentException("Expected a train ID, length, and arrival duration.");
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
        return file.getFileName() + " skipped " + skippedRows + " invalid row(s). Line " + firstProblemLine
                + " — " + firstProblem + " ";
    }

    private String formatTrains(List<Train> trains, String delimiter) {
        /*
         * Serializes the ID, length, and countdown of each train.
         * @param trains Trains to save in file order.
         * @param delimiter Separator used between values in a record.
         * @return File contents with one record per line.
         */
        StringBuilder text = new StringBuilder();
        for (Train train : trains) {
            text.append(train.getId()).append(delimiter).append(train.getLength()).append(delimiter)
                    .append(train.getRemainingArrivalTime()).append('\n');
        }
        return text.toString();
    }

    private void finishSave(String incomingText, String sidingText) throws IOException {
        /*
         * Updates both data files and removes the pending save after both writes succeed.
         * @param incomingText Contents for the incoming file.
         * @param sidingText Contents for the siding file.
         * No return value.
         */
        replaceFile(incoming, incomingText);
        replaceFile(siding, sidingText);
        Files.delete(pending);
    }

    private void replaceFile(Path file, String text) throws IOException {
        /*
         * Writes through a temporary file and replaces the destination if its contents changed.
         * @param file Path to replace.
         * @param text New contents for the file.
         * No return value.
         */
        Path temporary = Files.createTempFile(directory, ".trains-", ".tmp");
        try {
            Files.writeString(temporary, text);
            if (Files.isRegularFile(file) && Files.mismatch(temporary, file) == -1) {
                return;
            }
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
