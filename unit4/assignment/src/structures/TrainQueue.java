/*
Authors: Dinesh Sinnathamby and Roy Lu
Last modified: December 11, 2026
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

    public TrainQueue() {
        /*
         * Creates an empty first-in, first-out train queue.
         * No parameters or return value.
         */
    }

    public void add(Train train) {
        /*
         * Adds a train to the back of the queue.
         * @param train Train to add.
         * No return value.
         */
        trains.addLast(train);
    }

    public Train poll() {
        /*
         * Removes the train at the front of the queue.
         * No parameters.
         * @return The removed train, or null if the queue is empty.
         */
        return trains.pollFirst();
    }

    public Train getFirstTrain() {
        /*
         * Reads the next train without removing it.
         * No parameters.
         * @return The first train, or null if the queue is empty.
         */
        return trains.peekFirst();
    }

    public Train getLastTrain() {
        /*
         * Reads the most recently added train without removing it.
         * No parameters.
         * @return The last train, or null if the queue is empty.
         */
        return trains.peekLast();
    }

    public boolean isEmpty() {
        /*
         * Checks whether any trains are queued.
         * No parameters.
         * @return True if the queue is empty.
         */
        return trains.isEmpty();
    }

    @Override
    public Iterator<Train> iterator() {
        /*
         * Provides a way to read the queue in dispatch order.
         * No parameters.
         * @return An iterator that starts at the front.
         */
        return trains.iterator();
    }
}
