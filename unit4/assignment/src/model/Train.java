/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 11th, 2026
Description: Stores and validates train details and tracks arrival time.
*/

package model;

import simulation.SimulationConfig;

/** Stores a train's identity, dimensions, speed, and arrival countdown. */
public final class Train {
    public static final char EXPRESS = 'E';
    public static final char FREIGHT = 'F';

    private final String id;
    private final char type;
    private final int length;
    private final int speed;
    private double remainingArrivalTime;

    /**
     * Checks the train details and sets its starting countdown.
     * @param id Train ID with the prefix for its type and four digits.
     * @param type Express or freight.
     * @param length Train length in units.
     * @param arrivalSeconds Seconds before the train is ready to move.
     */
    public Train(String id, char type, int length, double arrivalSeconds) {
        // Check the ID range and make sure its prefix matches the train type.
        if (id == null || !id.matches("[EF][1-9][0-9]{3}") || id.charAt(0) != type) {
            throw new IllegalArgumentException("Use E1000–E9999 for express or F1000–F9999 for freight.");
        }
        // Express trains always have two units.
        if (type == EXPRESS && length != 2) {
            throw new IllegalArgumentException("Express trains must be 2 units.");
        }
        // Freight trains must have at least two units.
        if (length < 2) {
            throw new IllegalArgumentException("Freight trains need at least 2 units.");
        }
        // Reject negative or invalid countdowns.
        if (!Double.isFinite(arrivalSeconds) || arrivalSeconds < 0) {
            throw new IllegalArgumentException("Arrival time must be 0 or more.");
        }

        this.id = id;
        this.type = type;
        this.length = length;
        // Use the same speed for all trains of this type.
        speed = type == EXPRESS ? SimulationConfig.expressSpeed : SimulationConfig.freightSpeed;
        remainingArrivalTime = arrivalSeconds;
    }

    /**
     * Converts form text to a train of the selected type.
     * @param trainId ID entered on the form.
     * @param type Selected train type.
     * @param lengthText Length in train units as text.
     * @param arrivalText Arrival time in seconds as text.
     * @return A validated train.
     */
    public static Train parseTrain(String trainId, char type, String lengthText, String arrivalText) {
        int units;
        double seconds;
        // Read the length as a whole number.
        try {
            units = Integer.parseInt(lengthText.strip());
        } catch (NumberFormatException exception) {
            // Explain what format the length field needs.
            throw new IllegalArgumentException("Length must be a whole number.");
        }

        // Read the arrival time, including fractional seconds.
        try {
            seconds = Double.parseDouble(arrivalText.strip());
        } catch (NumberFormatException exception) {
            // Show which arrival field needs correcting.
            throw new IllegalArgumentException("Enter an arrival time of 0 or more.");
        }

        return new Train(trainId.strip(), type, units, seconds);
    }

    /**
     * Converts saved text to a train using the ID prefix to choose the type.
     * @param trainId ID from the saved record.
     * @param lengthText Length in train units as text.
     * @param arrivalText Arrival time in seconds as text.
     * @return A validated train.
     */
    public static Train parseTrain(String trainId, String lengthText, String arrivalText) {
        // Use the ID prefix to select the train type from a file.
        char type = trainId.strip().startsWith("E") ? EXPRESS : FREIGHT;
        return parseTrain(trainId, type, lengthText, arrivalText);
    }

    /** {@return the train ID} */
    public String getId() {
        return id;
    }

    /** {@return the train type} */
    public char getType() {
        return type;
    }

    /** {@return the length in train units} */
    public int getLength() {
        return length;
    }

    /** {@return the length in track pixels} */
    public double getLengthPixels() {
        return length * (double) SimulationConfig.pixelsPerUnit;
    }

    /** {@return the speed in pixels per timer tick} */
    public int getSpeed() {
        return speed;
    }

    /** {@return the seconds until the train is ready} */
    public double getRemainingArrivalTime() {
        return remainingArrivalTime;
    }

    /**
     * Reduces the countdown to a minimum of zero.
     * @param elapsedSeconds Seconds since the previous simulation update.
     */
    public void advanceArrivalCountdown(double elapsedSeconds) {
        remainingArrivalTime = Math.max(0, remainingArrivalTime - elapsedSeconds);
    }

    /** {@return the train ID and length in units} */
    @Override
    public String toString() {
        return id + "   " + length + " units";
    }
}
