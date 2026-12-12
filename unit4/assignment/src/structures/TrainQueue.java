/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 11th, 2026
Description: Stores trains in first-in, first-out order.
*/

package structures;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import model.Train;

/** Stores trains in first-in, first-out order. */
public final class TrainQueue implements Iterable<Train> {
    private final Deque<Train> trains = new ArrayDeque<>();

    /** Creates an empty first-in, first-out train queue. */
    public TrainQueue() {
    }

    /**
     * Adds a train to the back of the queue.
     * @param train Train to add.
     */
    public void add(Train train) {
        trains.addLast(train);
    }

    /** {@return the removed train, or null if the queue is empty} */
    public Train poll() {
        return trains.pollFirst();
    }

    /** {@return the first train, or null if the queue is empty} */
    public Train getFirstTrain() {
        return trains.peekFirst();
    }

    /** {@return the last train, or null if the queue is empty} */
    public Train getLastTrain() {
        return trains.peekLast();
    }

    /** {@return true if the queue is empty} */
    public boolean isEmpty() {
        return trains.isEmpty();
    }

    /** {@return an iterator that starts at the front} */
    @Override
    public Iterator<Train> iterator() {
        return trains.iterator();
    }
}
