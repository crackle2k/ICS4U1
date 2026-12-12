/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 11th, 2026
Description: Stores held trains in last-in, first-out order.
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

    /** Creates an empty siding stack. */
    public SidingStack() {
    }

    /**
     * Checks whether the train fits within the siding limit in train units.
     * @param train Train to check.
     * @return True if enough units are available.
     */
    public boolean hasLogicalSpace(Train train) {
        return train.getLength() <= SimulationConfig.sidingCapacity - occupiedUnits;
    }

    /** {@return the unoccupied track length in pixels} */
    public int getFreeTrackPixels() {
        return SimulationConfig.sidingLength - occupiedUnits * SimulationConfig.pixelsPerUnit;
    }

    /**
     * Checks both the unit capacity and the available track length.
     * @param train Train to check.
     * @return True if the siding can hold the train.
     */
    public boolean canPush(Train train) {
        return hasLogicalSpace(train) && train.getLengthPixels() <= getFreeTrackPixels();
    }

    /**
     * Places a train at the top of the siding stack if it fits.
     * @param train Train to hold.
     * @return True if the train was added.
     */
    public boolean push(Train train) {
        // Check both limits before taking up track space.
        if (!canPush(train)) {
            return false;
        }
        trains.push(train);
        occupiedUnits += train.getLength();
        return true;
    }

    /** {@return the removed train, or null if the siding is empty} */
    public Train pop() {
        // Avoid popping from an empty stack.
        if (isEmpty()) {
            return null;
        }
        Train train = trains.pop();
        occupiedUnits -= train.getLength();
        return train;
    }

    /** {@return the top train, or null if the siding is empty} */
    public Train getTopTrain() {
        // Peek safely without removing a train.
        return isEmpty() ? null : trains.peek();
    }

    /** {@return true if the siding is empty} */
    public boolean isEmpty() {
        return trains.isEmpty();
    }

    /** {@return the total occupied length in train units} */
    public int getOccupiedUnits() {
        return occupiedUnits;
    }

    /** {@return an iterator that starts at the bottom of the stack} */
    @Override
    public Iterator<Train> iterator() {
        return trains.iterator();
    }
}
