/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 9th, 2026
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
    private static final String SEPARATOR = "\n--siding--\n";
    private final Path directory;
    private final Path incoming;
    private final Path siding;
    private final Path pending;
    private String incomingDelimiter = ",";
    private String sidingDelimiter = ",";

    /** Creates a reader for the given data directory. */
    public TrainFileReader(Path directory) {
        this.directory = directory;
        incoming = directory.resolve("incoming.txt");
        siding = directory.resolve("siding.txt");
        pending = directory.resolve(".dispatch-save");
    }

    /** Loads the queues and siding and returns a warning about input problems, if any. */
    public String load(DispatchEngine engine) throws IOException {
        if (Files.exists(pending)) {
            String saved = Files.readString(pending);
            int divider = saved.indexOf(SEPARATOR);
            if (divider < 0) {
                throw new IOException("The pending train save is incomplete.");
            }
            String incomingText = saved.substring(0, divider);
            String sidingText = saved.substring(divider + SEPARATOR.length());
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

    /** Saves the remaining trains and the interrupted movement, if any. */
    public void save(DispatchEngine engine) throws IOException {
        Files.createDirectories(directory);
        String incomingText = format(engine.getIncomingForSave(), incomingDelimiter);
        String sidingText = format(engine.getSidingForSave(), sidingDelimiter);
        replaceFile(pending, incomingText + SEPARATOR + sidingText);
        finishSave(incomingText, sidingText);
    }

    private String readFile(Path file, boolean held, DispatchEngine engine) {
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            return readTrains(reader, file, held, engine);
        } catch (IOException exception) {
            return "Could not read " + file.getFileName() + ". ";
        }
    }

    private String readText(String text, Path file, boolean held, DispatchEngine engine) throws IOException {
        try (BufferedReader reader = new BufferedReader(new StringReader(text))) {
            return readTrains(reader, file, held, engine);
        }
    }

    private String readTrains(BufferedReader reader, Path file, boolean held, DispatchEngine engine) throws IOException {
        int lineNumber = 0;
        int skipped = 0;
        int firstProblemLine = 0;
        String firstProblem = "";
        boolean foundFormat = false;
        String line;
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            if (line.isBlank()) {
                continue;
            }
            boolean csv = line.contains(",");
            try {
                String[] fields = csv ? line.split(",", -1) : line.strip().split("\\s+");
                if (fields.length != 3 && (csv || fields.length != 2)) {
                    throw new IllegalArgumentException("Expected a train ID, length, and arrival duration.");
                }
                Train train = InputValidator.parse(fields[0], fields[1], fields.length == 3 ? fields[2] : "0");
                if (held) {
                    engine.loadHeldTrain(train);
                } else {
                    engine.register(train);
                }
                if (!foundFormat) {
                    if (held) {
                        sidingDelimiter = csv ? "," : " ";
                    } else {
                        incomingDelimiter = csv ? "," : " ";
                    }
                    foundFormat = true;
                }
            } catch (IllegalArgumentException exception) {
                if (skipped == 0) {
                    firstProblem = exception.getMessage();
                    firstProblemLine = lineNumber;
                }
                skipped++;
            }
        }
        if (skipped == 0) {
            return "";
        }
        return file.getFileName() + " skipped " + skipped + " invalid row(s). Line " + firstProblemLine
                + " — " + firstProblem + " ";
    }

    private String format(List<Train> trains, String delimiter) {
        StringBuilder text = new StringBuilder();
        for (Train train : trains) {
            text.append(train.getId()).append(delimiter).append(train.getLength()).append(delimiter)
                    .append(train.getRemainingArrivalTime()).append('\n');
        }
        return text.toString();
    }

    private void finishSave(String incomingText, String sidingText) throws IOException {
        replaceFile(incoming, incomingText);
        replaceFile(siding, sidingText);
        Files.delete(pending);
    }

    private void replaceFile(Path file, String text) throws IOException {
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
