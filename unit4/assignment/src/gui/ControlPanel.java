/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 9th, 2026
Description: Provides controls to register express and freight trains manually or at random, start
             the simulation, and exit. Displays any errors from train registration.
*/

package gui;

import java.awt.Color;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import model.TrainType;
import simulation.DispatchEngine;
import util.InputValidator;
import util.TrainGenerator;

/** Provides train registration and simulation controls. */
public final class ControlPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final JTextField id = new JTextField(6);
    private final JTextField length = new JTextField("2", 3);
    private final JTextField arrival = new JTextField("0", 5);
    private final JRadioButton express = new JRadioButton("Express", true);
    private final JButton start = new JButton("Start");
    private final JLabel warning = new JLabel(" ");

    /** Creates controls that register trains with the engine and call the frame's lifecycle actions. */
    public ControlPanel(DispatchEngine engine, Runnable refresh, Runnable startSimulation, Runnable exitSimulation) {
        super();
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createTitledBorder("Train registration and controls"));

        ButtonGroup types = new ButtonGroup();
        JRadioButton freight = new JRadioButton("Freight");
        types.add(express);
        types.add(freight);

        TrainGenerator generator = new TrainGenerator();
        JButton register = new JButton("Register");
        Runnable manualEntry = () -> {
            TrainType type = express.isSelected() ? TrainType.EXPRESS : TrainType.FREIGHT;
            engine.register(InputValidator.parse(id.getText(), type, length.getText(), arrival.getText()));
            id.setText("");
            id.requestFocusInWindow();
        };
        register.addActionListener(event -> submit(manualEntry, refresh));
        id.addActionListener(event -> register.doClick());
        length.addActionListener(event -> register.doClick());
        arrival.addActionListener(event -> register.doClick());

        JButton random = new JButton("Random Train");
        random.addActionListener(event -> submit(() -> generator.registerRandomTrain(engine), refresh));
        start.setFocusable(false);
        start.addActionListener(event -> startSimulation.run());
        JButton exit = new JButton("Exit");
        exit.addActionListener(event -> exitSimulation.run());

        JPanel fields = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 5));
        fields.add(express);
        fields.add(freight);
        fields.add(label("Train ID", id));
        fields.add(id);
        fields.add(label("Length (units)", length));
        fields.add(length);
        fields.add(label("Arrival (s)", arrival));
        fields.add(arrival);
        fields.add(register);
        fields.add(random);
        add(fields);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 4));
        actions.add(start);
        actions.add(exit);
        warning.setForeground(new Color(155, 40, 26));
        actions.add(warning);
        add(actions);
    }

    /** Disables Start after the timer begins. */
    public void markStarted() {
        start.setEnabled(false);
    }

    private JLabel label(String text, JTextField field) {
        JLabel label = new JLabel(text);
        label.setLabelFor(field);
        field.getAccessibleContext().setAccessibleName(text);
        return label;
    }

    private void submit(Runnable registration, Runnable refresh) {
        try {
            registration.run();
            warning.setText(" ");
            refresh.run();
        } catch (IllegalArgumentException exception) {
            warning.setText(exception.getMessage());
        }
    }
}
