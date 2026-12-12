/*
Authors: Dinesh Sinnathamby and Roy Lu
Last modified: December 11, 2026
Description: Stores the simulator's shared settings, including track dimensions, siding capacity,
train speeds, dispatch priorities, and the timer interval.
*/

package simulation;

/** Holds the dimensions, speeds, and dispatch settings for the simulator. */
public final class SimulationConfig {
    public static final int windowWidth = 1000;
    public static final int windowHeight = 750;
    public static final int outboundLength = 800;
    public static final int sidingLength = 700;
    public static final int sidingCapacity = 60;
    public static final int trainWidth = 15;
    public static final int pixelsPerUnit = 20;
    public static final int expressPriority = 2;
    public static final int freightPriority = 1;
    public static final int timerDelay = 20;
    public static final int expressSpeed = 3;
    public static final int freightSpeed = 2;

    private SimulationConfig() {
        /*
         * Prevents callers from creating a configuration object. The settings are shared.
         * No parameters or return value.
         */
    }
}
