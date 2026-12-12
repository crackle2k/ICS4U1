/*
Authors: Dinesh Sinnathamby and Roy Lu
Last modified: December 11, 2026
Description: Generates and registers random trains with unused IDs, valid lengths, and arrival times
that preserve the order of each incoming queue.
*/

package util;

import java.util.Random;
import model.Train;
import model.TrainType;
import simulation.DispatchEngine;
import simulation.SimulationConfig;

/** Generates random registrations using the same validation as the control panel. */
public final class TrainGenerator {
    private static final int firstIdNumber = 1000;
    private static final int idCount = 9000;
    private final Random random = new Random();

    public TrainGenerator() {
        /*
         * Creates a generator for random train registrations.
         * No parameters or return value.
         */
    }

    public Train registerRandomTrain(DispatchEngine engine) {
        /*
         * Chooses an unused ID, valid length, and arrival time that preserves queue order.
         * @param engine Dispatch engine that receives the new train.
         * @return The registered train.
         */
        TrainType type = random.nextInt(10) < 3 ? TrainType.EXPRESS : TrainType.FREIGHT;
        String id = findId(engine, type);

        // Try the other train type if every ID for this type is in use.
        if (id == null) {
            type = type == TrainType.EXPRESS ? TrainType.FREIGHT : TrainType.EXPRESS;
            id = findId(engine, type);
        }
        if (id == null) {
            throw new IllegalArgumentException("All train IDs are currently in use.");
        }

        int maxLength = Math.min(10, Math.min(SimulationConfig.sidingLength, SimulationConfig.outboundLength)
                / SimulationConfig.pixelsPerUnit);
        int length = type == TrainType.EXPRESS ? 2 : 2 + random.nextInt(Math.max(1, maxLength - 1));
        double arrival = Math.max(engine.getLastArrivalTime(type), random.nextInt(6));
        Train train = InputValidator.parseTrain(id, type, Integer.toString(length), Double.toString(arrival));
        engine.register(train);
        return train;
    }

    private String findId(DispatchEngine engine, TrainType type) {
        /*
         * Searches the ID range for one train type, beginning at a random offset.
         * @param engine Dispatch engine that tracks active IDs.
         * @param type Train type that determines the ID prefix.
         * @return An unused train ID, or null if every ID for the type is active.
         */
        int startIndex = random.nextInt(idCount);
        for (int offset = 0; offset < idCount; offset++) {
            int number = firstIdNumber + (startIndex + offset) % idCount;
            String id = Character.toString(type.getPrefix()) + number;
            if (!engine.hasActiveId(id)) {
                return id;
            }
        }
        return null;
    }
}
