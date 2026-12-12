/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 11th, 2026
Description: Displays the express and freight queues, the holding siding and its capacity, and the
active train's movement and estimated time to completion. Shows dispatch and file
warnings.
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
import model.TrainType;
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

    public StatusPanel() {
        /*
         * Builds the read-only queue, siding, and dispatch displays.
         * No parameters or return value.
         */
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

    public void setFileWarning(String message) {
        /*
         * Updates the warning label and tooltip for file errors.
         * @param message Load or save warning. An empty message clears the warning.
         * No return value.
         */
        fileWarning.setText(message.isBlank() ? " " : message);
        fileWarning.setToolTipText(message.isBlank() ? null : message);
    }

    public void refresh(DispatchEngine engine, boolean started) {
        /*
         * Updates the lists, siding capacity, and movement status.
         * @param engine Dispatch engine to read.
         * @param started Whether the user has started the simulation.
         * No return value.
         */
        updateArea(express, formatQueue(engine.getIncoming(TrainType.EXPRESS)));
        updateArea(freight, formatQueue(engine.getIncoming(TrainType.FREIGHT)));

        StringBuilder held = new StringBuilder();
        // The siding stores trains bottom first. Show the next train to leave at the top.
        for (Train train : engine.getHeld()) {
            held.insert(0, formatTrain(train) + "\n");
        }
        if (held.length() == 0) {
            held.append("Empty\n");
        }
        int occupied = engine.getSidingUnits();
        held.append("\nStack: ").append(occupied).append(" / ").append(SimulationConfig.sidingCapacity).append(" units");
        updateArea(siding, held.toString());

        String warning = engine.getWarning();
        junctionWarning.setText(warning.isEmpty() ? " " : warning);
        status.setText(formatStatus(engine, started));
    }

    private String formatStatus(DispatchEngine engine, boolean started) {
        /*
         * Formats the ready, idle, or moving state for the status label.
         * @param engine Dispatch engine to read.
         * @param started Whether the user has started the simulation.
         * @return The status text, including the estimated time if a train is moving.
         */
        if (!started) {
            return "Ready to start";
        }
        Train train = engine.getMovingTrain();
        if (train == null) {
            return engine.hasTrains() ? "Waiting for arrival" : "No trains";
        }
        String destination;
        switch (engine.getState()) {
            case APPROACHING_SWITCH:
                destination = "approaching Switch A";
                break;
            case ENTERING_SIDING:
                destination = "entering siding";
                break;
            case LEAVING_SIDING:
                destination = "backing out of siding";
                break;
            case OUTBOUND:
                destination = "heading outbound";
                break;
            default:
                destination = "waiting";
                break;
        }
        return String.format(Locale.ROOT, "%s %s    ·    ETA %.1f s", train.getId(), destination, engine.getEtaSeconds());
    }

    private String formatQueue(Iterable<Train> trains) {
        /*
         * Lists trains in queue order, one per line.
         * @param trains Trains to display, front first.
         * @return The queue text, or "Empty" if there are no trains.
         */
        StringBuilder text = new StringBuilder();
        for (Train train : trains) {
            text.append(formatTrain(train)).append('\n');
        }
        return text.length() == 0 ? "Empty" : text.toString();
    }

    private String formatTrain(Train train) {
        /*
         * Combines the train details with its arrival countdown.
         * @param train Train to display.
         * @return The ID, length, and arrival status of the train.
         */
        double seconds = train.getRemainingArrivalTime();
        String arrival = seconds == 0 ? "Ready" : String.format(Locale.ROOT, "%.0f s", Math.ceil(seconds));
        return train + "   " + arrival;
    }

    private static JTextArea createTrainArea() {
        /*
         * Builds a read-only text area for a queue or the siding.
         * No parameters.
         * @return The formatted text area.
         */
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setMargin(new Insets(5, 7, 5, 7));
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        return area;
    }

    private JScrollPane createTrainList(String title, JTextArea area) {
        /*
         * Wraps a train text area in a titled, scrollable panel.
         * @param title Border text and accessible name.
         * @param area Text area listing the trains.
         * @return The scroll pane containing the text area.
         */
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createTitledBorder(title));
        area.getAccessibleContext().setAccessibleName(title);
        return scroll;
    }

    private void updateArea(JTextArea area, String text) {
        /*
         * Changes the text if needed and keeps the previous caret position when possible.
         * @param area Text area to update.
         * @param text New contents for the text area.
         * No return value.
         */
        if (!area.getText().equals(text)) {
            int caret = area.getCaretPosition();
            area.setText(text);
            area.setCaretPosition(Math.min(caret, text.length()));
        }
    }
}
