/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 11th, 2026
Description: Shows train queues, siding capacity, and dispatch status.
*/

package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import model.Train;
import simulation.DispatchEngine;
import simulation.SimulationConfig;

/** Displays the incoming queues, siding, active movement, and warnings. */
public final class StatusPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Color warningColor = new Color(155, 40, 26);

    private final JTextArea express = createTrainArea();
    private final JTextArea freight = createTrainArea();
    private final JTextArea siding = createTrainArea();
    private final JLabel status = new JLabel("Ready to start");
    private final JLabel junctionWarning = new JLabel(" ");
    private final JLabel fileWarning = new JLabel(" ");

    /** Builds the read-only queue, siding, and dispatch displays. */
    public StatusPanel() {
        super(new BorderLayout(0, 10));
        JPanel lists = new JPanel(new GridLayout(1, 3, 10, 0));
        lists.add(createTrainList("Express queue · front first", express));
        lists.add(createTrainList("Freight queue · front first", freight));
        lists.add(createTrainList("Holding siding · top first", siding));
        add(lists, BorderLayout.CENTER);

        JPanel details = new JPanel(new GridLayout(3, 1, 0, 3));
        details.setBorder(BorderFactory.createTitledBorder("Dispatch status"));
        status.setFont(status.getFont().deriveFont(Font.BOLD));
        junctionWarning.setForeground(warningColor);
        fileWarning.setForeground(warningColor);
        details.add(status);
        details.add(junctionWarning);
        details.add(fileWarning);
        add(details, BorderLayout.SOUTH);
    }

    /**
     * Updates the warning label and tooltip for file errors.
     * @param message Load or save warning. An empty message clears the warning.
     */
    public void setFileWarning(String message) {
        // Clear the label and tooltip when there is no file warning.
        fileWarning.setText(message.isBlank() ? " " : message);
        fileWarning.setToolTipText(message.isBlank() ? null : message);
    }

    /**
     * Updates the simulator display.
     * @param engine Dispatch engine to read.
     * @param started Whether the user has started the simulation.
     */
    public void refresh(DispatchEngine engine, boolean started) {
        updateArea(express, formatQueue(engine.getIncoming(Train.EXPRESS)));
        updateArea(freight, formatQueue(engine.getIncoming(Train.FREIGHT)));

        StringBuilder held = new StringBuilder();

        // List the top of the siding stack first.
        for (Train train : engine.getHeld()) {
            held.insert(0, formatTrain(train) + "\n");
        }
        // Label the siding when no trains are parked.
        if (held.length() == 0) {
            held.append("Empty\n");
        }
        int occupied = engine.getSidingUnits();
        held.append("\nStack: ").append(occupied).append(" / ").append(SimulationConfig.sidingCapacity).append(" units");
        updateArea(siding, held.toString());

        String warning = engine.getWarning();
        // Clear the old warning once the engine clears it.
        junctionWarning.setText(warning.isEmpty() ? " " : warning);
        status.setText(formatStatus(engine, started));
    }

    /**
     * Formats the dispatch status and ETA.
     * @param engine Dispatch engine to read.
     * @param started Whether the user has started the simulation.
     * @return The status text, including the estimated time if a train is moving.
     */
    private String formatStatus(DispatchEngine engine, boolean started) {
        // Show the Start prompt before the timer runs.
        if (!started) {
            return "Ready to start";
        }
        Train train = engine.getMovingTrain();
        // Show the idle status when no train is moving.
        if (train == null) {
            // Distinguish an empty yard from trains on a countdown.
            return engine.hasTrains() ? "Waiting for arrival" : "No trains";
        }
        String destination;
        // Describe the moving train's current route.
        switch (engine.getState()) {
            case DispatchEngine.APPROACHING_SWITCH:
                // The train has not reached Switch A yet.
                destination = "approaching Switch A";
                break;
            case DispatchEngine.ENTERING_SIDING:
                // The train is moving into the siding.
                destination = "entering siding";
                break;
            case DispatchEngine.LEAVING_SIDING:
                // The train is reversing back toward the switch.
                destination = "backing out of siding";
                break;
            case DispatchEngine.OUTBOUND:
                // The train is clearing the mainline.
                destination = "heading outbound";
                break;
            default:
                // Use a short fallback for any other state.
                destination = "waiting";
                break;
        }
        return String.format(Locale.ROOT, "%s %s    ·    ETA %.1f s", train.getId(), destination, engine.getEtaSeconds());
    }

    /**
     * Lists trains in queue order, one per line.
     * @param trains Trains to display, front first.
     * @return The queue text, or "Empty" if there are no trains.
     */
    private String formatQueue(Iterable<Train> trains) {
        StringBuilder text = new StringBuilder();
        // Keep the next train at the top of the list.
        for (Train train : trains) {
            text.append(formatTrain(train)).append('\n');
        }
        // Show a placeholder when the queue is empty.
        return text.length() == 0 ? "Empty" : text.toString();
    }

    /**
     * Combines the train details with its arrival countdown.
     * @param train Train to display.
     * @return The ID, length, and arrival status of the train.
     */
    private String formatTrain(Train train) {
        double seconds = train.getRemainingArrivalTime();
        // Round up the countdown and show Ready at zero.
        String arrival = seconds == 0 ? "Ready" : String.format(Locale.ROOT, "%.0f s", Math.ceil(seconds));
        return train + "   " + arrival;
    }

    /** {@return the formatted text area} */
    private static JTextArea createTrainArea() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setMargin(new Insets(5, 7, 5, 7));
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        return area;
    }

    /**
     * Wraps a train text area in a titled, scrollable panel.
     * @param title Border text and accessible name.
     * @param area Text area listing the trains.
     * @return The scroll pane containing the text area.
     */
    private JScrollPane createTrainList(String title, JTextArea area) {
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createTitledBorder(title));
        area.getAccessibleContext().setAccessibleName(title);
        return scroll;
    }

    /**
     * Changes the text if needed and keeps the previous caret position when possible.
     * @param area Text area to update.
     * @param text New contents for the text area.
     */
    private void updateArea(JTextArea area, String text) {
        // Replace the text only when the display changes.
        if (!area.getText().equals(text)) {
            int caret = area.getCaretPosition();
            area.setText(text);
            area.setCaretPosition(Math.min(caret, text.length()));
        }
    }
}
