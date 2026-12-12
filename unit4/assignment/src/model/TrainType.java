/*
Authors: Dinesh Sinnathamby and Roy Lu
Last modified: December 11, 2026
Description: Defines the express and freight train types and supplies the ID prefix and speed for
each type.
*/

package model;

import simulation.SimulationConfig;

/** Defines the ID prefix and speed shared by trains of each type. */
public enum TrainType {
    EXPRESS('E', SimulationConfig.expressSpeed),
    FREIGHT('F', SimulationConfig.freightSpeed);

    private final char prefix;
    private final int speed;

    TrainType(char prefix, int speed) {
        /*
         * Sets the values shared by trains of this type.
         * @param prefix First character of a train ID.
         * @param speed Pixels traveled per timer interval.
         * No return value.
         */
        this.prefix = prefix;
        this.speed = speed;
    }

    public char getPrefix() {
        /*
         * Identifies the first character of a train ID for this type.
         * No parameters.
         * @return The ID prefix.
         */
        return prefix;
    }

    public int getSpeed() {
        /*
         * Reports the speed shared by all trains of this type.
         * No parameters.
         * @return The speed in pixels per timer interval.
         */
        return speed;
    }
}
