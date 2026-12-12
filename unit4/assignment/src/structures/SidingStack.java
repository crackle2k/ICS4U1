/*
Authors: Dinesh Sinnathamby and Roy Lu
Last modified: December 11, 2026
Description: Stores held trains in last-in, first-out order and tracks their combined length. Checks
both the train-unit limit and the available track length before accepting another
train.
*/

package structures;

import java.util.Iterator;
import java.util.Stack;
import model.Train;
import simulation.SimulationConfig;

/** Stores held trains in last-in, first-out order and tracks their total length. */
public final class SidingStack implements Iterable<Train> {
    private final Stack<Train> trains = new Stack<>();
    private int occupiedUnits;

    public SidingStack() {
        /*
         * Creates an empty siding stack.
         * No parameters or return value.
         */
    }

    public boolean hasLogicalSpace(Train train) {
        /*
         * Checks whether the train fits within the siding limit in train units.
         * @param train Train to check.
         * @return True if enough units are available.
         */
        return train.getLength() <= SimulationConfig.sidingCapacity - occupiedUnits;
    }

    public int getFreeTrackPixels() {
        /*
         * Calculates how much physical track is available in the siding.
         * No parameters.
         * @return The unoccupied track length in pixels.
         */
        return SimulationConfig.sidingLength - occupiedUnits * SimulationConfig.pixelsPerUnit;
    }

    public boolean canPush(Train train) {
        /*
         * Checks both the unit capacity and the available track length.
         * @param train Train to check.
         * @return True if the siding can hold the train.
         */
        return hasLogicalSpace(train) && train.getLengthPixels() <= getFreeTrackPixels();
    }

    public boolean push(Train train) {
        /*
         * Places a train at the top of the siding stack if it fits.
         * @param train Train to hold.
         * @return True if the train was added.
         */
        if (!canPush(train)) {
            return false;
        }
        trains.push(train);
        occupiedUnits += train.getLength();
        return true;
    }

    public Train pop() {
        /*
         * Removes the most recently held train and frees its track space.
         * No parameters.
         * @return The removed train, or null if the siding is empty.
         */
        if (isEmpty()) {
            return null;
        }
        Train train = trains.pop();
        occupiedUnits -= train.getLength();
        return train;
    }

    public Train getTopTrain() {
        /*
         * Reads the next train to leave the siding without removing it.
         * No parameters.
         * @return The top train, or null if the siding is empty.
         */
        return isEmpty() ? null : trains.peek();
    }

    public boolean isEmpty() {
        /*
         * Checks whether the siding holds any trains.
         * No parameters.
         * @return True if the siding is empty.
         */
        return trains.isEmpty();
    }

    public int getOccupiedUnits() {
        /*
         * Reports how much of the siding the held trains occupy.
         * No parameters.
         * @return The total occupied length in train units.
         */
        return occupiedUnits;
    }

    @Override
    public Iterator<Train> iterator() {
        /*
         * Provides a way to read the siding in the order the trains were added.
         * No parameters.
         * @return An iterator that starts at the bottom of the stack.
         */
        return trains.iterator();
    }
}
