/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 9th, 2026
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
    private static final Color WARNING_COLOR = new Color(155, 40, 26);

    private final JTextArea express = trainArea();
    private final JTextArea freight = trainArea();
    private final JTextArea siding = trainArea();
    private final JLabel status = new JLabel("Ready to start");
    private final JLabel junctionWarning = new JLabel(" ");
    private final JLabel fileWarning = new JLabel(" ");

    /** Creates the read-only train listings and status display. */
    public StatusPanel() {
        super(new BorderLayout(0, 10));
        JPanel lists = new JPanel(new GridLayout(1, 3, 10, 0));
        lists.add(list("Express queue · front first", express));
        lists.add(list("Freight queue · front first", freight));
        lists.add(list("Holding siding · top first", siding));
        add(lists, BorderLayout.CENTER);

        JPanel details = new JPanel(new GridLayout(3, 1, 0, 3));
        details.setBorder(BorderFactory.createTitledBorder("Dispatch status"));
        status.setFont(status.getFont().deriveFont(Font.BOLD));
        junctionWarning.setForeground(WARNING_COLOR);
        fileWarning.setForeground(WARNING_COLOR);
        details.add(status);
        details.add(junctionWarning);
        details.add(fileWarning);
        add(details, BorderLayout.SOUTH);
    }

    /** Shows a load or save problem. */
    public void setFileWarning(String message) {
        fileWarning.setText(message.isBlank() ? " " : message);
        fileWarning.setToolTipText(message.isBlank() ? null : message);
    }

    /** Updates the lists, capacity, and active movement from the current engine state. */
    public void refresh(DispatchEngine engine, boolean started) {
        updateArea(express, queueText(engine.getIncoming(TrainType.EXPRESS)));
        updateArea(freight, queueText(engine.getIncoming(TrainType.FREIGHT)));

        StringBuilder held = new StringBuilder();
        for (Train train : engine.getHeld()) {
            held.insert(0, trainText(train) + "\n");
        }
        if (held.length() == 0) {
            held.append("Empty\n");
        }
        int occupied = engine.getSidingUnits();
        held.append("\nStack: ").append(occupied).append(" / ").append(SimulationConfig.SIDING_CAPACITY).append(" units\n")
                .append("Track: ").append(occupied * SimulationConfig.PIXELS_PER_UNIT).append(" / ")
                .append(SimulationConfig.SIDING_LENGTH).append(" px");
        updateArea(siding, held.toString());

        String warning = engine.getWarning();
        junctionWarning.setText(warning.isEmpty() ? " " : warning);
        status.setText(statusText(engine, started));
    }

    private String statusText(DispatchEngine engine, boolean started) {
        if (!started) {
            return "Ready to start";
        }
        Train train = engine.getMovingTrain();
        if (train == null) {
            return engine.hasTrains() ? "Idle · waiting for the next arrival" : "Idle · waiting for a train";
        }
        String destination = switch (engine.getState()) {
            case APPROACHING_SWITCH -> "approaching Switch A";
            case ENTERING_SIDING -> "entering the holding siding";
            case LEAVING_SIDING -> "reversing out of the holding siding";
            case OUTBOUND -> "clearing the outbound mainline";
            case IDLE -> "waiting";
        };
        return String.format(Locale.ROOT, "%s %s    ·    ETA %.1f s", train.getId(), destination, engine.getEtaSeconds());
    }

    private String queueText(Iterable<Train> trains) {
        StringBuilder text = new StringBuilder();
        for (Train train : trains) {
            text.append(trainText(train)).append('\n');
        }
        return text.length() == 0 ? "Empty" : text.toString();
    }

    private String trainText(Train train) {
        double seconds = train.getRemainingArrivalTime();
        String arrival = seconds == 0 ? "Ready" : String.format(Locale.ROOT, "%.0f s", Math.ceil(seconds));
        return train + "   " + arrival;
    }

    private static JTextArea trainArea() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setMargin(new Insets(5, 7, 5, 7));
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        return area;
    }

    private JScrollPane list(String title, JTextArea area) {
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createTitledBorder(title));
        area.getAccessibleContext().setAccessibleName(title);
        return scroll;
    }

    private void updateArea(JTextArea area, String text) {
        if (!area.getText().equals(text)) {
            int caret = area.getCaretPosition();
            area.setText(text);
            area.setCaretPosition(Math.min(caret, text.length()));
        }
    }
}
