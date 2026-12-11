/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 9th, 2026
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
    private static final int APPROACH_DISTANCE = 130;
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

    /** Identifies the current part of a train's movement. */
    public enum State {
        IDLE, APPROACHING_SWITCH, ENTERING_SIDING, LEAVING_SIDING, OUTBOUND
    }

    /** Creates an idle engine with empty queues and siding. */
    public DispatchEngine() {}

    /** Adds a train after checking its active ID and its queue's arrival order. */
    public void register(Train train) {
        checkUnique(train);
        if (train.getRemainingArrivalTime() < getLastArrivalTime(train.getType())) {
            throw new IllegalArgumentException("Arrival must be at or after the last train of this type.");
        }
        queue(train.getType()).add(train);
        activeIds.add(train.getId());
    }

    /**
     * Loads a train as held. If it cannot fit, queues it for safe dispatch and
     * returns false.
     */
    public boolean loadHeldTrain(Train train) {
        checkUnique(train);
        if (siding.push(train)) {
            activeIds.add(train.getId());
            return true;
        }
        double arrival = Math.max(train.getRemainingArrivalTime(), getLastArrivalTime(train.getType()));
        register(new Train(train.getId(), train.getType(), train.getLength(), arrival));
        warning = "Stack Overflow: " + train.getId() + " was placed in its incoming queue.";
        return false;
    }

    private void checkUnique(Train train) {
        if (hasActiveId(train.getId())) {
            throw new IllegalArgumentException("Train ID " + train.getId() + " is already active.");
        }
    }

    /** Returns whether this ID is in a queue, in the siding, or moving. */
    public boolean hasActiveId(String id) {
        return activeIds.contains(id);
    }

    /** Returns the countdown of the last train of this type, or zero for an empty queue. */
    public double getLastArrivalTime(TrainType type) {
        Train last = queue(type).peekLast();
        return last == null ? 0 : last.getRemainingArrivalTime();
    }

    /** Returns the incoming trains from front to back. */
    public Iterable<Train> getIncoming(TrainType type) {
        return queue(type);
    }

    /** Returns the held trains from bottom to top. */
    public Iterable<Train> getHeld() {
        return siding;
    }

    /** Returns the total length of the parked trains. */
    public int getSidingUnits() {
        return siding.getOccupiedUnits();
    }

    /** Returns whether there is a queued, held, or moving train. */
    public boolean hasTrains() {
        return movingTrain != null || !express.isEmpty() || !freight.isEmpty() || !siding.isEmpty();
    }

    /** Returns the current movement state. */
    public State getState() {
        return state;
    }

    /** Returns the train currently moving, or null when idle. */
    public Train getMovingTrain() {
        return movingTrain;
    }

    /** Returns the position of the moving train's head relative to Switch A. */
    public double getHeadPosition() {
        return headPosition;
    }

    /** Returns the estimated seconds until the current movement finishes. */
    public double getEtaSeconds() {
        return movingTrain == null ? 0 : Math.abs(destination - headPosition) / pixelsPerSecond();
    }

    /** Returns the latest siding warning, if any. */
    public String getWarning() {
        return warning;
    }

    /** Advances arrival countdowns and moves the active train by the elapsed time. */
    public void advance(double elapsedSeconds) {
        for (Train train : express) {
            train.updateArrival(elapsedSeconds);
        }
        for (Train train : freight) {
            train.updateArrival(elapsedSeconds);
        }
        for (Train train : siding) {
            train.updateArrival(elapsedSeconds);
        }

        if (movingTrain != null) {
            double remaining = Math.abs(destination - headPosition);
            double distance = elapsedSeconds * pixelsPerSecond();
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

    /** Returns the incoming trains to save, with an interrupted dispatch at its queue's front. */
    public List<Train> getIncomingForSave() {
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

    /** Returns the siding to save bottom-first, including an interrupted siding movement. */
    public List<Train> getSidingForSave() {
        List<Train> remaining = new ArrayList<>();
        for (Train train : siding) {
            remaining.add(train);
        }
        if (state == State.ENTERING_SIDING || state == State.LEAVING_SIDING) {
            remaining.add(movingTrain);
        }
        return remaining;
    }

    private TrainQueue queue(TrainType type) {
        return type == TrainType.EXPRESS ? express : freight;
    }

    private boolean isReady(Train train) {
        return train != null && train.getRemainingArrivalTime() == 0;
    }

    private Train available(TrainType type) {
        Train held = siding.peek();
        if (isReady(held) && held.getType() == type) {
            return held;
        }
        Train queued = queue(type).peek();
        return isReady(queued) ? queued : null;
    }

    private boolean expressHasPriority() {
        return expressTurn < SimulationConfig.EXPRESS_PRIORITY;
    }

    private void chooseTrain() {
        Train nextExpress = available(TrainType.EXPRESS);
        Train nextFreight = available(TrainType.FREIGHT);
        Train next = nextExpress != null && (nextFreight == null || expressHasPriority()) ? nextExpress : nextFreight;
        if (next == null) {
            return;
        }
        if (next == siding.peek()) {
            siding.pop();
            beginMovement(next, State.LEAVING_SIDING, siding.getFreeTrackPixels(), -next.getLengthPixels());
        } else {
            queue(next.getType()).poll();
            beginMovement(next, State.APPROACHING_SWITCH, -APPROACH_DISTANCE, 0);
        }
    }

    private void finishMovement() {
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
        boolean divert = movingTrain.getType() == TrainType.FREIGHT
                && expressHasPriority() && available(TrainType.EXPRESS) != null;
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
        warning = "Stack Overflow: " + movingTrain.getId() + " continued onto the outbound track.";
        headPosition = 0;
        dispatch();
    }

    private void dispatch() {
        if (movingTrain.getType() == TrainType.EXPRESS) {
            expressTurn = Math.min(expressTurn + 1, SimulationConfig.EXPRESS_PRIORITY);
        } else if (expressHasPriority() || ++freightTurn == SimulationConfig.FREIGHT_PRIORITY) {
            expressTurn = 0;
            freightTurn = 0;
        }
        outbound.add(movingTrain);
        beginMovement(outbound.peek(), State.OUTBOUND, headPosition, SimulationConfig.OUTBOUND_LENGTH + movingTrain.getLengthPixels());
    }

    private void beginMovement(Train train, State nextState, double from, double to) {
        movingTrain = train;
        state = nextState;
        headPosition = from;
        destination = to;
    }

    private void clearMovement() {
        movingTrain = null;
        state = State.IDLE;
    }

    private double pixelsPerSecond() {
        return movingTrain.getSpeed() * 1000.0 / SimulationConfig.TIMER_DELAY;
    }
}
