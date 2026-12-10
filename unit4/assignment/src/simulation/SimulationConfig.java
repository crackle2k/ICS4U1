package simulation;

/** Holds the dimensions, speeds, and dispatch settings for the simulator. */
public final class SimulationConfig {
    public static final int WINDOW_WIDTH = 1000;
    public static final int WINDOW_HEIGHT = 750;
    public static final int OUTBOUND_LENGTH = 800;
    public static final int SIDING_LENGTH = 700;
    public static final int SIDING_CAPACITY = 60;
    public static final int TRAIN_WIDTH = 15;
    public static final int PIXELS_PER_UNIT = 20;
    public static final int EXPRESS_PRIORITY = 2;
    public static final int FREIGHT_PRIORITY = 1;
    public static final int TIMER_DELAY = 20;
    public static final int EXPRESS_SPEED = 3;
    public static final int FREIGHT_SPEED = 2;

    private SimulationConfig() {}
}
