/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 11th, 2026
Description: Schedules trains and moves them through the junction.
*/

/** Schedules trains and advances one movement through the junction at a time. */
public final class DispatchEngine {
    public static final int IDLE = 0;
    public static final int APPROACHING_SWITCH = 1;
    public static final int ENTERING_SIDING = 2;
    public static final int LEAVING_SIDING = 3;
    public static final int OUTBOUND = 4;

    private static final int approachDistance = 130;
    private final TrainQueue express = new TrainQueue();
    private final TrainQueue freight = new TrainQueue();
    private final TrainQueue outbound = new TrainQueue();
    private final SidingStack siding = new SidingStack();

    private int state = IDLE;
    private Train movingTrain;
    private double headPosition;
    private double destination;
    private int expressTurn;
    private int freightTurn;
    private String warning = "";

    /** Creates an idle engine with empty queues and siding. */
    public DispatchEngine() {
    }

    /**
     * Validates and queues a train.
     * @param train Train to register.
     */
    public void register(Train train) {
        checkUniqueId(train);
        // Keep arrivals in order within each incoming queue.
        if (train.getRemainingArrivalTime() < getLastArrivalTime(train.getType())) {
            throw new IllegalArgumentException("Arrival is earlier than the last train in this queue.");
        }
        getIncomingQueue(train.getType()).add(train);
    }

    /**
     * Restores a train to the siding or its incoming queue.
     * @param train Train to restore.
     * @return True if the train was added to the siding.
     */
    public boolean loadHeldTrain(Train train) {
        checkUniqueId(train);
        // Park the train if it fits in the siding.
        if (siding.push(train)) {
            return true;
        }
        double arrival = Math.max(train.getRemainingArrivalTime(), getLastArrivalTime(train.getType()));
        register(new Train(train.getId(), train.getType(), train.getLength(), arrival));
        warning = "Stack Overflow. " + train.getId() + " queued.";
        return false;
    }

    /**
     * Rejects a train if its ID is already active.
     * @param train Train whose ID to check.
     */
    private void checkUniqueId(Train train) {
        // Reserve each ID for one active train at a time.
        if (hasActiveId(train.getId())) {
            throw new IllegalArgumentException(train.getId() + " is already in use.");
        }
    }

    /**
     * Checks the IDs of queued, held, and moving trains.
     * @param id Train ID to look up.
     * @return True if that ID is active.
     */
    public boolean hasActiveId(String id) {
        return (movingTrain != null && movingTrain.getId().equals(id))
                || containsId(express, id) || containsId(freight, id) || containsId(siding, id);
    }

    /**
     * Searches a queue or stack for a train ID.
     * @param trains Trains to check.
     * @param id Train ID to look up.
     * @return True if a matching train is found.
     */
    private boolean containsId(Iterable<Train> trains, String id) {
        for (Train train : trains) {
            if (train.getId().equals(id)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Finds the earliest safe arrival time for another train of this type.
     * @param type Type of incoming train.
     * @return The last queued countdown in seconds, or zero if the queue is empty.
     */
    public double getLastArrivalTime(char type) {
        Train lastTrain = getIncomingQueue(type).getLastTrain();
        // An empty queue has no minimum arrival time.
        return lastTrain == null ? 0 : lastTrain.getRemainingArrivalTime();
    }

    /**
     * Provides the incoming trains in queue order.
     * @param type The incoming track to read.
     * @return The trains on that track, front first.
     */
    public Iterable<Train> getIncoming(char type) {
        return getIncomingQueue(type);
    }

    /** {@return the held trains, bottom of the stack first} */
    public Iterable<Train> getHeld() {
        return siding;
    }

    /** {@return the occupied length in train units} */
    public int getSidingUnits() {
        return siding.getOccupiedUnits();
    }

    /** {@return true if a train is queued, held, or moving} */
    public boolean hasTrains() {
        return movingTrain != null || !express.isEmpty() || !freight.isEmpty() || !siding.isEmpty();
    }

    /** {@return the current movement state, or IDLE if no train is moving} */
    public int getState() {
        return state;
    }

    /** {@return the moving train, or null when idle} */
    public Train getMovingTrain() {
        return movingTrain;
    }

    /** {@return the distance in pixels relative to Switch A} */
    public double getHeadPosition() {
        return headPosition;
    }

    /** {@return the seconds remaining, or zero when idle} */
    public double getEtaSeconds() {
        // There is no ETA when the junction is idle.
        return movingTrain == null ? 0 : Math.abs(destination - headPosition) / calculatePixelsPerSecond();
    }

    /** {@return the warning text, or an empty string if there is no warning} */
    public String getWarning() {
        return warning;
    }

    /**
     * Updates countdowns and advances dispatch.
     * @param elapsedSeconds Seconds since the previous simulation update.
     */
    public void advance(double elapsedSeconds) {
        // Count down the express arrivals.
        for (Train train : express) {
            train.advanceArrivalCountdown(elapsedSeconds);
        }
        // Count down the freight arrivals.
        for (Train train : freight) {
            train.advanceArrivalCountdown(elapsedSeconds);
        }
        // Keep arrival timers running for parked trains too.
        for (Train train : siding) {
            train.advanceArrivalCountdown(elapsedSeconds);
        }

        // Advance the train using the elapsed time.
        if (movingTrain != null) {
            double remaining = Math.abs(destination - headPosition);
            double distance = elapsedSeconds * calculatePixelsPerSecond();
            // Stop at the destination before changing movement states.
            if (distance >= remaining) {
                headPosition = destination;
                finishMovement();
            } else {
                // Move toward the destination, including when reversing.
                headPosition += Math.copySign(distance, destination - headPosition);
            }
        }

        // Choose the next train once the junction is free.
        if (state == IDLE) {
            chooseTrain();
        }
    }

    /** {@return the waiting trains, with any interrupted dispatch first} */
    public TrainQueue getIncomingForSave() {
        TrainQueue remaining = new TrainQueue();
        // Put an interrupted dispatch ahead of the waiting trains.
        if (state == APPROACHING_SWITCH || state == OUTBOUND) {
            remaining.add(movingTrain);
        }
        // Save express trains in queue order.
        for (Train train : express) {
            remaining.add(train);
        }
        // Save freight trains in queue order.
        for (Train train : freight) {
            remaining.add(train);
        }
        return remaining;
    }

    /** {@return held trains in stack order, including any interrupted siding movement} */
    public TrainQueue getSidingForSave() {
        TrainQueue remaining = new TrainQueue();
        // Save the siding from bottom to top so it reloads in order.
        for (Train train : siding) {
            remaining.add(train);
        }
        // Restore a train interrupted on the siding at the top of the stack.
        if (state == ENTERING_SIDING || state == LEAVING_SIDING) {
            remaining.add(movingTrain);
        }
        return remaining;
    }

    /**
     * Selects the queue for the requested incoming track.
     * @param type Express or freight.
     * @return The matching incoming queue.
     */
    private TrainQueue getIncomingQueue(char type) {
        // Select the incoming line for this train type.
        return type == Train.EXPRESS ? express : freight;
    }

    /**
     * Checks whether a train exists and its arrival countdown has reached zero.
     * @param train Candidate train, which can be null.
     * @return True if the candidate can move now.
     */
    private boolean isReady(Train train) {
        return train != null && train.getRemainingArrivalTime() == 0;
    }

    /**
     * Looks at the top of the siding first, then at the front of the incoming queue.
     * @param type Type of train to find.
     * @return A ready train of the requested type, or null if none is ready.
     */
    private Train findReadyTrain(char type) {
        Train held = siding.getTopTrain();
        // A ready train at the top of the siding can leave first.
        if (isReady(held) && held.getType() == type) {
            return held;
        }
        Train queued = getIncomingQueue(type).getFirstTrain();
        // Only the front train can move out of the incoming queue.
        return isReady(queued) ? queued : null;
    }

    /** {@return true if express has turns left this round} */
    private boolean hasExpressPriority() {
        return expressTurn < SimulationConfig.expressPriority;
    }

    /** Starts the next ready train. */
    private void chooseTrain() {
        Train nextExpress = findReadyTrain(Train.EXPRESS);
        Train nextFreight = findReadyTrain(Train.FREIGHT);
        // Give express priority when it has turns left or no freight is ready.
        Train next = nextExpress != null && (nextFreight == null || hasExpressPriority()) ? nextExpress : nextFreight;
        // Leave the junction idle until a train is ready.
        if (next == null) {
            return;
        }
        // Reverse the top train out of the siding.
        if (next == siding.getTopTrain()) {
            // Popping the train makes the free track length its current head position.
            siding.pop();
            beginMovement(next, LEAVING_SIDING, siding.getFreeTrackPixels(), -next.getLengthPixels());
        } else {
            // Take the front train from its incoming queue.
            getIncomingQueue(next.getType()).poll();
            beginMovement(next, APPROACHING_SWITCH, -approachDistance, 0);
        }
    }

    /** Handles the end of a train movement. */
    private void finishMovement() {
        // Continue dispatch based on the movement that just ended.
        switch (state) {
            case APPROACHING_SWITCH:
                // Choose the route once the train reaches the switch.
                routeAtSwitch();
                break;
            case ENTERING_SIDING:
                // Add the arriving train to the siding stack.
                // Free the junction once the train is parked.
                if (siding.push(movingTrain)) {
                    clearMovement();
                } else {
                    // Send the train outbound if it cannot park.
                    warnAndDispatch();
                }
                break;
            case LEAVING_SIDING:
                // Send the train outbound once it has reversed past the switch.
                dispatch();
                break;
            case OUTBOUND:
                // Remove the train after it clears the mainline.
                outbound.poll();
                clearMovement();
                break;
            default:
                // There is no movement to finish when idle.
                break;
        }
    }

    /** Chooses between the siding and mainline. */
    private void routeAtSwitch() {
        boolean divert = movingTrain.getType() == Train.FREIGHT
                && hasExpressPriority() && findReadyTrain(Train.EXPRESS) != null;
        // Use the mainline when freight does not need to yield.
        if (!divert) {
            dispatch();
        } else if (siding.canPush(movingTrain)) {
            // Park the freight train when the siding has room.
            warning = "";
            beginMovement(movingTrain, ENTERING_SIDING, 0, siding.getFreeTrackPixels());
        } else {
            // Warn and send the freight outbound if it cannot fit.
            warnAndDispatch();
        }
    }

    /** Reports siding overflow and sends the train outbound. */
    private void warnAndDispatch() {
        warning = "Stack Overflow. " + movingTrain.getId() + " sent outbound.";
        headPosition = 0;
        dispatch();
    }

    /** Updates priority and sends the train outbound. */
    private void dispatch() {
        // Count the express turn without exceeding its quota.
        if (movingTrain.getType() == Train.EXPRESS) {
            expressTurn = Math.min(expressTurn + 1, SimulationConfig.expressPriority);
        } else if (hasExpressPriority() || ++freightTurn == SimulationConfig.freightPriority) {
            // Start a new dispatch round when freight takes its turn.
            expressTurn = 0;
            freightTurn = 0;
        }
        outbound.add(movingTrain);
        double tailClearPosition = SimulationConfig.outboundLength + movingTrain.getLengthPixels();
        beginMovement(outbound.getFirstTrain(), OUTBOUND, headPosition, tailClearPosition);
    }

    /**
     * Records a new movement and its endpoints.
     * @param train Train to move.
     * @param nextState Stage of movement to start.
     * @param startingPosition Starting head position relative to Switch A, in pixels.
     * @param destinationPosition Target head position relative to Switch A, in pixels.
     */
    private void beginMovement(Train train, int nextState, double startingPosition, double destinationPosition) {
        movingTrain = train;
        state = nextState;
        headPosition = startingPosition;
        destination = destinationPosition;
    }

    /** Marks the junction idle. */
    private void clearMovement() {
        movingTrain = null;
        state = IDLE;
    }

    /** {@return the moving train's speed in pixels per second} */
    private double calculatePixelsPerSecond() {
        return movingTrain.getSpeed() * 1000.0 / SimulationConfig.timerDelay;
    }
}
