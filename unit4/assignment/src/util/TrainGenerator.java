/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 9th, 2026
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
    private static final int FIRST_ID = 1000;
    private static final int ID_COUNT = 9000;
    private final Random random = new Random();

    /** Creates a random train generator. */
    public TrainGenerator() {}

    /** Generates and registers a train with a unique active ID. */
    public Train registerRandomTrain(DispatchEngine engine) {
        TrainType type = random.nextInt(10) < 3 ? TrainType.EXPRESS : TrainType.FREIGHT;
        String id = findId(engine, type);
        if (id == null) {
            type = type == TrainType.EXPRESS ? TrainType.FREIGHT : TrainType.EXPRESS;
            id = findId(engine, type);
        }
        if (id == null) {
            throw new IllegalArgumentException("All train IDs are currently in use.");
        }
        int maxLength = Math.min(10, Math.min(SimulationConfig.SIDING_LENGTH, SimulationConfig.OUTBOUND_LENGTH)
                / SimulationConfig.PIXELS_PER_UNIT);
        int length = type == TrainType.EXPRESS ? 2 : 2 + random.nextInt(Math.max(1, maxLength - 1));
        double arrival = Math.max(engine.getLastArrivalTime(type), random.nextInt(6));
        Train train = InputValidator.parse(id, type, Integer.toString(length), Double.toString(arrival));
        engine.register(train);
        return train;
    }

    private String findId(DispatchEngine engine, TrainType type) {
        int start = random.nextInt(ID_COUNT);
        for (int offset = 0; offset < ID_COUNT; offset++) {
            int number = FIRST_ID + (start + offset) % ID_COUNT;
            String id = Character.toString(type.getPrefix()) + number;
            if (!engine.hasActiveId(id)) {
                return id;
            }
        }
        return null;
    }
}
