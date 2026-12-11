/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 9th, 2026
Description: Defines the express and freight train types and supplies the ID prefix and speed for
             each type.
*/

package model;

import simulation.SimulationConfig;

/** Defines the ID prefix and speed shared by trains of each type. */
public enum TrainType {
    EXPRESS('E', SimulationConfig.EXPRESS_SPEED),
    FREIGHT('F', SimulationConfig.FREIGHT_SPEED);

    private final char prefix;
    private final int speed;

    TrainType(char prefix, int speed) {
        this.prefix = prefix;
        this.speed = speed;
    }

    /** Returns the prefix used in this type's train IDs. */
    public char getPrefix() {
        return prefix;
    }

    /** Returns the speed in pixels per timer interval. */
    public int getSpeed() {
        return speed;
    }
}
