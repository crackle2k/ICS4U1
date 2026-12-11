/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 9th, 2026
Description: Stores trains in first-in, first-out order for the incoming tracks and outbound
             mainline.
*/

package structures;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import model.Train;

/** Stores trains in first-in, first-out order. */
public final class TrainQueue implements Iterable<Train> {
    private final Deque<Train> trains = new ArrayDeque<>();

    /** Creates an empty queue. */
    public TrainQueue() {}

    /** Adds a train to the back. */
    public void add(Train train) {
        trains.addLast(train);
    }

    /** Removes and returns the front train, or null if empty. */
    public Train poll() {
        return trains.pollFirst();
    }

    /** Returns the front train without removing it. */
    public Train peek() {
        return trains.peekFirst();
    }

    /** Returns the last train without removing it. */
    public Train peekLast() {
        return trains.peekLast();
    }

    /** Returns whether the queue is empty. */
    public boolean isEmpty() {
        return trains.isEmpty();
    }

    /** Iterates from the front of the queue to the back. */
    @Override
    public Iterator<Train> iterator() {
        return trains.iterator();
    }
}
