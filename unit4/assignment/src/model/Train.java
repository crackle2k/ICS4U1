/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 9th, 2026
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

    /** Creates a train after checking its ID, length, and arrival time. */
    public Train(String id, TrainType type, int length, double arrivalTime) {
        if (id == null || type == null || !id.matches("[EF][1-9][0-9]{3}") || id.charAt(0) != type.getPrefix()) {
            throw new IllegalArgumentException("Use the selected type's prefix followed by a number from 1000 to 9999.");
        }
        if (type == TrainType.EXPRESS && length != 2) {
            throw new IllegalArgumentException("Express trains must be exactly 2 units long.");
        }
        if (length < 2) {
            throw new IllegalArgumentException("Freight trains must be at least 2 units long.");
        }
        if (!Double.isFinite(arrivalTime) || arrivalTime < 0) {
            throw new IllegalArgumentException("Arrival duration must be a nonnegative number of seconds.");
        }
        this.id = id;
        this.type = type;
        this.length = length;
        speed = type.getSpeed();
        remainingArrivalTime = arrivalTime;
    }

    /** Returns this train's ID. */
    public String getId() {
        return id;
    }

    /** Returns this train's type. */
    public TrainType getType() {
        return type;
    }

    /** Returns the length in units. */
    public int getLength() {
        return length;
    }

    /** Returns the length in track pixels. */
    public double getLengthPixels() {
        return length * (double) SimulationConfig.PIXELS_PER_UNIT;
    }

    /** Returns the speed in pixels per timer interval. */
    public int getSpeed() {
        return speed;
    }

    /** Returns the seconds until this train arrives. */
    public double getRemainingArrivalTime() {
        return remainingArrivalTime;
    }

    /** Reduces the arrival countdown by the elapsed simulation time. */
    public void updateArrival(double elapsedSeconds) {
        remainingArrivalTime = Math.max(0, remainingArrivalTime - elapsedSeconds);
    }

    /** Returns the ID and length for the live displays. */
    @Override
    public String toString() {
        return id + "   " + length + " units";
    }
}
