/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 11th, 2026
Description: Checks train details entered by users or read from files.
*/

package util;

import model.Train;
import model.TrainType;

/** Converts text fields or file values into a validated train. */
public final class InputValidator {
    private InputValidator() {
        /*
         * Prevents creation of an input validator object. Both parse methods are static.
         * No parameters or return value.
         */
    }

    public static Train parseTrain(String trainId, TrainType type, String lengthText, String arrivalText) {
        /*
         * Converts form text to a train of the selected type.
         * @param trainId ID entered on the form.
         * @param type Selected train type.
         * @param lengthText Length in train units as text.
         * @param arrivalText Arrival time in seconds as text.
         * @return A validated train.
         */
        int units;
        double seconds;
        try {
            units = Integer.parseInt(lengthText.strip());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Length must be a whole number.");
        }

        try {
            seconds = Double.parseDouble(arrivalText.strip());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Enter an arrival time of 0 or more.");
        }

        return new Train(trainId.strip(), type, units, seconds);
    }

    public static Train parseTrain(String trainId, String lengthText, String arrivalText) {
        /*
         * Converts saved text to a train using the ID prefix to choose the type.
         * @param trainId ID from the saved record.
         * @param lengthText Length in train units as text.
         * @param arrivalText Arrival time in seconds as text.
         * @return A validated train.
         */
        TrainType type = trainId.strip().startsWith("E") ? TrainType.EXPRESS : TrainType.FREIGHT;
        return parseTrain(trainId, type, lengthText, arrivalText);
    }
}
