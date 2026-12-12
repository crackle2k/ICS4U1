/*
Authors: Dinesh Sinnathamby and Roy Lu
Last modified: December 11, 2026
Description: Manages train arrivals and dispatches one train through the junction at a time. Applies
express and freight priorities and routes trains to the outbound track or holding
siding.
*/

package simulation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import model.Train;
import model.TrainType;
import structures.SidingStack;
import structures.TrainQueue;

/** Schedules trains and advances one movement through the junction at a time. */
public final class DispatchEngine {
    private static final int approachDistance = 130;
    private final TrainQueue express = new TrainQueue();
    private final TrainQueue freight = new TrainQueue();
    private final TrainQueue outbound = new TrainQueue();
    private final SidingStack siding = new SidingStack();
    private final Set<String> activeIds = new HashSet<>();

    private State state = State.IDLE;
    private Train movingTrain;
    private double headPosition;
    private double destination;
    private int expressTurn;
    private int freightTurn;
    private String warning = "";

    public DispatchEngine() {
        /*
         * Creates an idle engine with empty queues and siding.
         * No parameters or return value.
         */
    }

    /** Identifies the current part of a train's movement. */
    public enum State {
        IDLE, APPROACHING_SWITCH, ENTERING_SIDING, LEAVING_SIDING, OUTBOUND
    }

    public void register(Train train) {
        /*
         * Checks the ID and arrival order before adding the train to its incoming queue.
         * @param train Train to register.
         * No return value.
         */
        checkUniqueId(train);
        if (train.getRemainingArrivalTime() < getLastArrivalTime(train.getType())) {
            throw new IllegalArgumentException("Arrival must be at or after the last train of this type.");
        }
        getIncomingQueue(train.getType()).add(train);
        activeIds.add(train.getId());
    }

    public boolean loadHeldTrain(Train train) {
        /*
         * Restores a held train. Sends it to the incoming queue if the siding is full.
         * @param train Train to restore.
         * @return True if the train was added to the siding.
         */
        checkUniqueId(train);
        if (siding.push(train)) {
            activeIds.add(train.getId());
            return true;
        }
        double arrival = Math.max(train.getRemainingArrivalTime(), getLastArrivalTime(train.getType()));
        register(new Train(train.getId(), train.getType(), train.getLength(), arrival));
        warning = "Stack Overflow: " + train.getId() + " was placed in its incoming queue.";
        return false;
    }

    private void checkUniqueId(Train train) {
        /*
         * Rejects a train if its ID is already active.
         * @param train Train whose ID to check.
         * No return value.
         */
        if (hasActiveId(train.getId())) {
            throw new IllegalArgumentException("Train ID " + train.getId() + " is already active.");
        }
    }

    public boolean hasActiveId(String id) {
        /*
         * Checks the IDs of queued, held, and moving trains.
         * @param id Train ID to look up.
         * @return True if that ID is active.
         */
        return activeIds.contains(id);
    }

    public double getLastArrivalTime(TrainType type) {
        /*
         * Finds the earliest safe arrival time for another train of this type.
         * @param type Type of incoming train.
         * @return The last queued countdown in seconds, or zero if the queue is empty.
         */
        Train lastTrain = getIncomingQueue(type).getLastTrain();
        return lastTrain == null ? 0 : lastTrain.getRemainingArrivalTime();
    }

    public Iterable<Train> getIncoming(TrainType type) {
        /*
         * Provides the incoming trains in queue order.
         * @param type The incoming track to read.
         * @return The trains on that track, front first.
         */
        return getIncomingQueue(type);
    }

    public Iterable<Train> getHeld() {
        /*
         * Provides the trains parked in the siding.
         * No parameters.
         * @return The held trains, bottom of the stack first.
         */
        return siding;
    }

    public int getSidingUnits() {
        /*
         * Reports how much siding space the parked trains use.
         * No parameters.
         * @return The occupied length in train units.
         */
        return siding.getOccupiedUnits();
    }

    public boolean hasTrains() {
        /*
         * Checks if there is any work left for the dispatcher.
         * No parameters.
         * @return True if a train is queued, held, or moving.
         */
        return movingTrain != null || !express.isEmpty() || !freight.isEmpty() || !siding.isEmpty();
    }

    public State getState() {
        /*
         * Identifies the current stage of dispatch.
         * No parameters.
         * @return The current movement state, or IDLE if no train is moving.
         */
        return state;
    }

    public Train getMovingTrain() {
        /*
         * Identifies the train currently in motion.
         * No parameters.
         * @return The moving train, or null when idle.
         */
        return movingTrain;
    }

    public double getHeadPosition() {
        /*
         * Reports the position used to draw the front of the moving train.
         * No parameters.
         * @return The distance in pixels relative to Switch A.
         */
        return headPosition;
    }

    public double getEtaSeconds() {
        /*
         * Estimates how soon the current movement will reach its destination.
         * No parameters.
         * @return The seconds remaining, or zero when idle.
         */
        return movingTrain == null ? 0 : Math.abs(destination - headPosition) / calculatePixelsPerSecond();
    }

    public String getWarning() {
        /*
         * Reports the latest siding warning for the status panel.
         * No parameters.
         * @return The warning text, or an empty string if there is no warning.
         */
        return warning;
    }

    public void advance(double elapsedSeconds) {
        /*
         * Updates arrival countdowns and train movement, then picks a train if the junction is clear.
         * @param elapsedSeconds Seconds since the previous simulation update.
         * No return value.
         */
        for (Train train : express) {
            train.advanceArrivalCountdown(elapsedSeconds);
        }
        for (Train train : freight) {
            train.advanceArrivalCountdown(elapsedSeconds);
        }
        for (Train train : siding) {
            train.advanceArrivalCountdown(elapsedSeconds);
        }

        if (movingTrain != null) {
            double remaining = Math.abs(destination - headPosition);
            double distance = elapsedSeconds * calculatePixelsPerSecond();
            if (distance >= remaining) {
                headPosition = destination;
                finishMovement();
            } else {
                headPosition += Math.copySign(distance, destination - headPosition);
            }
        }

        if (state == State.IDLE) {
            chooseTrain();
        }
    }

    public List<Train> getIncomingForSave() {
        /*
         * Collects the incoming trains and puts an interrupted approach or outbound movement first.
         * No parameters.
         * @return The trains to save in the incoming file.
         */
        List<Train> remaining = new ArrayList<>();
        if (state == State.APPROACHING_SWITCH || state == State.OUTBOUND) {
            remaining.add(movingTrain);
        }
        for (Train train : express) {
            remaining.add(train);
        }
        for (Train train : freight) {
            remaining.add(train);
        }
        return remaining;
    }

    public List<Train> getSidingForSave() {
        /*
         * Collects the held trains bottom first and puts any interrupted siding movement on top.
         * No parameters.
         * @return The trains to save in the siding file.
         */
        List<Train> remaining = new ArrayList<>();
        for (Train train : siding) {
            remaining.add(train);
        }
        if (state == State.ENTERING_SIDING || state == State.LEAVING_SIDING) {
            remaining.add(movingTrain);
        }
        return remaining;
    }

    private TrainQueue getIncomingQueue(TrainType type) {
        /*
         * Selects the queue for the requested incoming track.
         * @param type Express or freight.
         * @return The matching incoming queue.
         */
        return type == TrainType.EXPRESS ? express : freight;
    }

    private boolean isReady(Train train) {
        /*
         * Checks whether a train exists and its arrival countdown has reached zero.
         * @param train Candidate train, which can be null.
         * @return True if the candidate can move now.
         */
        return train != null && train.getRemainingArrivalTime() == 0;
    }

    private Train findReadyTrain(TrainType type) {
        /*
         * Looks at the top of the siding first, then at the front of the incoming queue.
         * @param type Type of train to find.
         * @return A ready train of the requested type, or null if none is ready.
         */
        Train held = siding.getTopTrain();
        if (isReady(held) && held.getType() == type) {
            return held;
        }
        Train queued = getIncomingQueue(type).getFirstTrain();
        return isReady(queued) ? queued : null;
    }

    private boolean hasExpressPriority() {
        /*
         * Checks whether express trains have turns left in the current dispatch round.
         * No parameters.
         * @return True if the express turn count is below the express quota.
         */
        return expressTurn < SimulationConfig.expressPriority;
    }

    private void chooseTrain() {
        /*
         * Picks the next ready train by priority and starts it from the siding or the incoming track.
         * No parameters or return value.
         */
        Train nextExpress = findReadyTrain(TrainType.EXPRESS);
        Train nextFreight = findReadyTrain(TrainType.FREIGHT);
        Train next = nextExpress != null && (nextFreight == null || hasExpressPriority()) ? nextExpress : nextFreight;
        if (next == null) {
            return;
        }
        if (next == siding.getTopTrain()) {
            // Popping the train makes the free track length its current head position.
            siding.pop();
            beginMovement(next, State.LEAVING_SIDING, siding.getFreeTrackPixels(), -next.getLengthPixels());
        } else {
            getIncomingQueue(next.getType()).poll();
            beginMovement(next, State.APPROACHING_SWITCH, -approachDistance, 0);
        }
    }

    private void finishMovement() {
        /*
         * Routes, parks, or removes the train when it reaches the end of its current movement.
         * No parameters or return value.
         */
        switch (state) {
            case APPROACHING_SWITCH -> routeAtSwitch();
            case ENTERING_SIDING -> {
                if (siding.push(movingTrain)) {
                    clearMovement();
                } else {
                    warnAndDispatch();
                }
            }
            case LEAVING_SIDING -> dispatch();
            case OUTBOUND -> {
                activeIds.remove(outbound.poll().getId());
                clearMovement();
            }
            case IDLE -> { }
        }
    }

    private void routeAtSwitch() {
        /*
         * Sends freight to the siding when a ready express train has priority. Otherwise dispatches the train.
         * No parameters or return value.
         */
        boolean divert = movingTrain.getType() == TrainType.FREIGHT
                && hasExpressPriority() && findReadyTrain(TrainType.EXPRESS) != null;
        if (!divert) {
            dispatch();
        } else if (siding.canPush(movingTrain)) {
            warning = "";
            beginMovement(movingTrain, State.ENTERING_SIDING, 0, siding.getFreeTrackPixels());
        } else {
            warnAndDispatch();
        }
    }

    private void warnAndDispatch() {
        /*
         * Reports that the siding is full and routes the train onto the outbound track.
         * No parameters or return value.
         */
        warning = "Stack Overflow: " + movingTrain.getId() + " continued onto the outbound track.";
        headPosition = 0;
        dispatch();
    }

    private void dispatch() {
        /*
         * Updates the priority counts and sends the moving train onto the outbound track.
         * No parameters or return value.
         */
        // If no express train is ready, a freight dispatch can reset the counts before the express quota.
        if (movingTrain.getType() == TrainType.EXPRESS) {
            expressTurn = Math.min(expressTurn + 1, SimulationConfig.expressPriority);
        } else if (hasExpressPriority() || ++freightTurn == SimulationConfig.freightPriority) {
            expressTurn = 0;
            freightTurn = 0;
        }
        outbound.add(movingTrain);
        double tailClearPosition = SimulationConfig.outboundLength + movingTrain.getLengthPixels();
        beginMovement(outbound.getFirstTrain(), State.OUTBOUND, headPosition, tailClearPosition);
    }

    private void beginMovement(Train train, State nextState, double startingPosition, double destinationPosition) {
        /*
         * Records a new movement and its endpoints.
         * @param train Train to move.
         * @param nextState Stage of movement to start.
         * @param startingPosition Starting head position relative to Switch A, in pixels.
         * @param destinationPosition Target head position relative to Switch A, in pixels.
         * No return value.
         */
        movingTrain = train;
        state = nextState;
        headPosition = startingPosition;
        destination = destinationPosition;
    }

    private void clearMovement() {
        /*
         * Clears the moving train and marks the engine idle.
         * No parameters or return value.
         */
        movingTrain = null;
        state = State.IDLE;
    }

    private double calculatePixelsPerSecond() {
        /*
         * Converts the moving train speed to match the elapsed time used by the engine.
         * No parameters.
         * @return The speed in pixels per second.
         */
        return movingTrain.getSpeed() * 1000.0 / SimulationConfig.timerDelay;
    }
}
