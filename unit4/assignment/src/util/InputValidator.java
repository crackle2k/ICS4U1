package util;

import model.Train;
import model.TrainType;

/** Converts text fields or file values into a validated train. */
public final class InputValidator {
    private InputValidator() {}

    /** Parses a train using its selected type. */
    public static Train parse(String id, TrainType type, String length, String arrival) {
        int units;
        double seconds;
        try {
            units = Integer.parseInt(length.strip());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Enter a whole number for the train length.");
        }
        try {
            seconds = Double.parseDouble(arrival.strip());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Enter a nonnegative number for the arrival duration.");
        }
        return new Train(id.strip(), type, units, seconds);
    }

    /** Parses a train using the type indicated by its ID prefix. */
    public static Train parse(String id, String length, String arrival) {
        TrainType type = id.strip().startsWith("E") ? TrainType.EXPRESS : TrainType.FREIGHT;
        return parse(id, type, length, arrival);
    }
}
