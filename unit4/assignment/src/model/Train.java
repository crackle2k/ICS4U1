/*
Authors: Dinesh Sinnathamby and Roy Lu
Last modified: December 11, 2026
Description: Represents a train with an ID, type, length, speed, and arrival countdown. Validates
the train's details and converts its length from units to track pixels.
*/

package model;

import simulation.SimulationConfig;

/** Stores a train's identity, dimensions, speed, and arrival countdown. */
public final class Train {
    private final String id;
    private final TrainType type;
    private final int length;
    private final int speed;
    private double remainingArrivalTime;

    public Train(String id, TrainType type, int length, double arrivalSeconds) {
        /*
         * Checks the train details and sets its starting countdown.
         * @param id Train ID with the prefix for its type and four digits.
         * @param type Express or freight.
         * @param length Train length in units.
         * @param arrivalSeconds Seconds before the train is ready to move.
         * No return value.
         */
        if (id == null || type == null || !id.matches("[EF][1-9][0-9]{3}") || id.charAt(0) != type.getPrefix()) {
            throw new IllegalArgumentException("Use the selected type's prefix followed by a number from 1000 to 9999.");
        }
        if (type == TrainType.EXPRESS && length != 2) {
            throw new IllegalArgumentException("Express trains must be exactly 2 units long.");
        }
        if (length < 2) {
            throw new IllegalArgumentException("Freight trains must be at least 2 units long.");
        }
        if (!Double.isFinite(arrivalSeconds) || arrivalSeconds < 0) {
            throw new IllegalArgumentException("Arrival duration must be a nonnegative number of seconds.");
        }

        this.id = id;
        this.type = type;
        this.length = length;
        speed = type.getSpeed();
        remainingArrivalTime = arrivalSeconds;
    }

    public String getId() {
        /*
         * Identifies this train in the queues and status display.
         * No parameters.
         * @return The train ID.
         */
        return id;
    }

    public TrainType getType() {
        /*
         * Identifies the track and dispatch rules for this train.
         * No parameters.
         * @return The train type.
         */
        return type;
    }

    public int getLength() {
        /*
         * Reports the train length for the siding capacity check and saved records.
         * No parameters.
         * @return The length in train units.
         */
        return length;
    }

    public double getLengthPixels() {
        /*
         * Converts the train length to the scale used on the tracks.
         * No parameters.
         * @return The length in pixels.
         */
        return length * (double) SimulationConfig.pixelsPerUnit;
    }

    public int getSpeed() {
        /*
         * Reports how far the train travels each timer interval.
         * No parameters.
         * @return The speed in pixels per timer interval.
         */
        return speed;
    }

    public double getRemainingArrivalTime() {
        /*
         * Reports when this train will be ready to move.
         * No parameters.
         * @return The seconds left on the arrival countdown.
         */
        return remainingArrivalTime;
    }

    public void advanceArrivalCountdown(double elapsedSeconds) {
        /*
         * Reduces the countdown to a minimum of zero.
         * @param elapsedSeconds Seconds since the previous simulation update.
         * No return value.
         */
        remainingArrivalTime = Math.max(0, remainingArrivalTime - elapsedSeconds);
    }

    @Override
    public String toString() {
        /*
         * Formats the train for the queue and siding displays.
         * No parameters.
         * @return The train ID and length in units.
         */
        return id + "   " + length + " units";
    }
}
