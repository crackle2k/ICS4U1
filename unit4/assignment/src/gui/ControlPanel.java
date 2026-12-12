/*
Authors: Dinesh Sinnathamby and Roy Lu
Last modified: December 11, 2026
Description: Lets users register trains, start the simulation, and exit. Shows registration errors.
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
import model.Train;
import model.TrainType;
import simulation.DispatchEngine;
import util.InputValidator;
import util.TrainGenerator;

/** Provides train registration and simulation controls. */
public final class ControlPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final JTextField idField = new JTextField(6);
    private final JTextField lengthField = new JTextField("2", 3);
    private final JTextField arrivalField = new JTextField("0", 5);
    private final JRadioButton expressOption = new JRadioButton("Express", true);
    private final JButton startButton = new JButton("Start");
    private final JLabel warningLabel = new JLabel(" ");

    public ControlPanel(DispatchEngine engine, Runnable refreshDisplay, Runnable startSimulation,
            Runnable exitSimulation) {
        /*
         * Builds the train registration and simulation controls.
         * @param engine Dispatch engine that receives registrations.
         * @param refreshDisplay Action that updates the display after registration.
         * @param startSimulation Action that starts the simulator.
         * @param exitSimulation Action that saves and closes the window.
         * No return value.
         */
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createTitledBorder("Train registration and controls"));

        ButtonGroup trainTypes = new ButtonGroup();
        JRadioButton freightOption = new JRadioButton("Freight");
        trainTypes.add(expressOption);
        trainTypes.add(freightOption);

        TrainGenerator generator = new TrainGenerator();
        JButton registerButton = new JButton("Register");
        registerButton.addActionListener(event -> submit(() -> registerManualTrain(engine), refreshDisplay));
        idField.addActionListener(event -> registerButton.doClick());
        lengthField.addActionListener(event -> registerButton.doClick());
        arrivalField.addActionListener(event -> registerButton.doClick());

        JButton randomButton = new JButton("Random Train");
        randomButton.addActionListener(event -> submit(() -> generator.registerRandomTrain(engine), refreshDisplay));
        startButton.setFocusable(false);
        startButton.addActionListener(event -> startSimulation.run());
        JButton exitButton = new JButton("Exit");
        exitButton.addActionListener(event -> exitSimulation.run());

        JPanel fields = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 5));
        fields.add(expressOption);
        fields.add(freightOption);
        fields.add(createLabel("Train ID", idField));
        fields.add(idField);
        fields.add(createLabel("Length (units)", lengthField));
        fields.add(lengthField);
        fields.add(createLabel("Arrival (s)", arrivalField));
        fields.add(arrivalField);
        fields.add(registerButton);
        fields.add(randomButton);
        add(fields);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 4));
        actions.add(startButton);
        actions.add(exitButton);
        warningLabel.setForeground(new Color(155, 40, 26));
        actions.add(warningLabel);
        add(actions);
    }

    public void disableStartButton() {
        /*
         * Disables Start once the simulation has started.
         * No parameters or return value.
         */
        startButton.setEnabled(false);
    }

    private void registerManualTrain(DispatchEngine engine) {
        /*
         * Registers the values from the form and clears the ID field after success.
         * @param engine Dispatch engine that receives the new train.
         * No return value.
         */
        TrainType type = expressOption.isSelected() ? TrainType.EXPRESS : TrainType.FREIGHT;
        Train train = InputValidator.parseTrain(idField.getText(), type, lengthField.getText(), arrivalField.getText());
        engine.register(train);

        idField.setText("");
        idField.requestFocusInWindow();
    }

    private JLabel createLabel(String text, JTextField field) {
        /*
         * Associates a label with its text field for accessibility.
         * @param text Label text.
         * @param field Text field the label describes.
         * @return The label for the field.
         */
        JLabel label = new JLabel(text);
        label.setLabelFor(field);
        field.getAccessibleContext().setAccessibleName(text);
        return label;
    }

    private void submit(Runnable registration, Runnable refreshDisplay) {
        /*
         * Runs a registration and shows validation errors on the form.
         * @param registration Action that registers the train.
         * @param refreshDisplay Action that updates the display after registration.
         * No return value.
         */
        try {
            registration.run();
        } catch (IllegalArgumentException exception) {
            warningLabel.setText(exception.getMessage());
            return;
        }

        warningLabel.setText(" ");
        refreshDisplay.run();
    }
}
