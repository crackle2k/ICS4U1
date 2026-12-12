/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 11th, 2026
Description: Provides controls to register trains, start, and exit.
*/

package gui;

import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import model.Train;
import simulation.DispatchEngine;
import simulation.SimulationConfig;

/** Provides train registration and simulation controls. */
public final class ControlPanel extends JPanel implements ActionListener {
    private static final long serialVersionUID = 1L;
    private static final int firstIdNumber = 1000;
    private static final int idCount = 9000;

    private final transient DispatchEngine engine;
    private final transient MainFrame window;
    private final Random random = new Random();
    private final JTextField idField = new JTextField(6);
    private final JTextField lengthField = new JTextField("2", 3);
    private final JTextField arrivalField = new JTextField("0", 5);
    private final JRadioButton expressOption = new JRadioButton("Express", true);
    private final JButton registerButton = new JButton("Register");
    private final JButton randomButton = new JButton("Random Train");
    private final JButton startButton = new JButton("Start");
    private final JButton exitButton = new JButton("Exit");
    private final JLabel warningLabel = new JLabel(" ");

    /**
     * Builds the registration form and simulator controls.
     * @param engine Dispatch engine that receives registrations.
     * @param window Simulator window that handles Start, Exit, and display updates.
     */
    public ControlPanel(DispatchEngine engine, MainFrame window) {
        this.engine = engine;
        this.window = window;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createTitledBorder("Train controls"));

        ButtonGroup trainTypes = new ButtonGroup();
        JRadioButton freightOption = new JRadioButton("Freight");
        trainTypes.add(expressOption);
        trainTypes.add(freightOption);

        registerButton.addActionListener(this);
        idField.addActionListener(this);
        lengthField.addActionListener(this);
        arrivalField.addActionListener(this);
        randomButton.addActionListener(this);
        startButton.setFocusable(false);
        startButton.addActionListener(this);
        exitButton.addActionListener(this);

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

    /** Disables Start once the simulation has started. */
    public void disableStartButton() {
        startButton.setEnabled(false);
    }

    /** Handles button clicks and Enter presses on the form. */
    @Override
    public void actionPerformed(ActionEvent event) {
        Object source = event.getSource();
        // Start the timer when the dispatcher presses Start.
        if (source == startButton) {
            window.startSimulation();
        } else if (source == exitButton) {
            // Save before closing when Exit is pressed.
            window.shutdown();
        } else {
            // Submit a random train or use the values entered on the form.
            submit(source == randomButton);
        }
    }

    /** Registers the form values and clears the train ID. */
    private void registerManualTrain() {
        // Use the train type selected on the form.
        char type = expressOption.isSelected() ? Train.EXPRESS : Train.FREIGHT;
        Train train = Train.parseTrain(idField.getText(), type, lengthField.getText(), arrivalField.getText());
        engine.register(train);

        idField.setText("");
        idField.requestFocusInWindow();
    }

    /** Registers a random train with a free ID. */
    private void registerRandomTrain() {
        // Choose express 30 percent of the time.
        char type = random.nextInt(10) < 3 ? Train.EXPRESS : Train.FREIGHT;
        String id = findId(type);

        // Try the other train type if every ID for this type is in use.
        if (id == null) {
            // Switch to the other train type.
            type = type == Train.EXPRESS ? Train.FREIGHT : Train.EXPRESS;
            id = findId(type);
        }
        // Report when neither train type has an unused ID.
        if (id == null) {
            throw new IllegalArgumentException("All train IDs are in use.");
        }

        int maxLength = Math.min(10, Math.min(SimulationConfig.sidingLength, SimulationConfig.outboundLength)
                / SimulationConfig.pixelsPerUnit);
        // Keep express at two units and vary freight length.
        int length = type == Train.EXPRESS ? 2 : 2 + random.nextInt(Math.max(1, maxLength - 1));
        double arrival = Math.max(engine.getLastArrivalTime(type), random.nextInt(6));
        engine.register(new Train(id, type, length, arrival));
    }

    /**
     * Searches for a free ID from a random starting point.
     * @param type Train type that determines the ID prefix.
     * @return An unused train ID, or null if every ID for the type is active.
     */
    private String findId(char type) {
        int startIndex = random.nextInt(idCount);
        // Check each possible number once, wrapping at the end.
        for (int offset = 0; offset < idCount; offset++) {
            int number = firstIdNumber + (startIndex + offset) % idCount;
            String id = Character.toString(type) + number;
            // Use the first available ID.
            if (!engine.hasActiveId(id)) {
                return id;
            }
        }
        return null;
    }

    /**
     * Associates a label with its text field for accessibility.
     * @param text Label text.
     * @param field Text field the label describes.
     * @return The label for the field.
     */
    private JLabel createLabel(String text, JTextField field) {
        JLabel label = new JLabel(text);
        label.setLabelFor(field);
        field.getAccessibleContext().setAccessibleName(text);
        return label;
    }

    /**
     * Registers a train or displays the validation error.
     * @param randomTrain Whether the Random Train button was pressed.
     */
    private void submit(boolean randomTrain) {
        // Register the train before updating the display.
        try {
            // Generate a train on request. Otherwise read the form.
            if (randomTrain) {
                registerRandomTrain();
            } else {
                // Register the dispatcher’s own values.
                registerManualTrain();
            }
        } catch (IllegalArgumentException exception) {
            // Show the input error so the user can fix it.
            warningLabel.setText(exception.getMessage());
            return;
        }

        warningLabel.setText(" ");
        window.refresh();
    }
}
