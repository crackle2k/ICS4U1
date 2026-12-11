/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 9th, 2026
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

    /** Creates an empty siding. */
    public SidingStack() {}

    /** Returns whether the train fits under the logical unit limit. */
    public boolean hasLogicalSpace(Train train) {
        return train.getLength() <= SimulationConfig.SIDING_CAPACITY - occupiedUnits;
    }

    /** Returns the usable track length left, in pixels. */
    public int getFreeTrackPixels() {
        return SimulationConfig.SIDING_LENGTH - occupiedUnits * SimulationConfig.PIXELS_PER_UNIT;
    }

    /** Returns whether the train fits within both siding limits. */
    public boolean canPush(Train train) {
        return hasLogicalSpace(train) && train.getLengthPixels() <= getFreeTrackPixels();
    }

    /** Places a train on top if it fits, leaving the stack unchanged otherwise. */
    public boolean push(Train train) {
        if (!canPush(train)) {
            return false;
        }
        trains.push(train);
        occupiedUnits += train.getLength();
        return true;
    }

    /** Removes and returns the most recently held train, or null if empty. */
    public Train pop() {
        if (isEmpty()) {
            return null;
        }
        Train train = trains.pop();
        occupiedUnits -= train.getLength();
        return train;
    }

    /** Returns the next train that can leave, or null if empty. */
    public Train peek() {
        return isEmpty() ? null : trains.peek();
    }

    /** Returns whether the siding is empty. */
    public boolean isEmpty() {
        return trains.isEmpty();
    }

    /** Returns the total length of the held trains in units. */
    public int getOccupiedUnits() {
        return occupiedUnits;
    }

    /** Iterates from the bottom of the stack to the top. */
    @Override
    public Iterator<Train> iterator() {
        return trains.iterator();
    }
}
