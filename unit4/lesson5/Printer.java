/*
Author: Dinesh Sinnathamby
Date: November 28th, 2026
Description: Creates a printer dialog with print options and buttons.
*/

import javax.swing.*;
import java.awt.*;

public class Printer extends JPanel {

    public Printer() {
        setLayout(new BorderLayout(10, 0));
        setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        JPanel settingsPanel = new JPanel(new BorderLayout());
        settingsPanel.add(new JLabel("Printer : MyPrinter"), BorderLayout.NORTH);

        JPanel optionsPanel = new JPanel(new GridLayout(1, 2));
        optionsPanel.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 0));

        JPanel checkBoxPanel = new JPanel(new GridLayout(3, 1));
        checkBoxPanel.add(new JCheckBox("Images", true));
        checkBoxPanel.add(new JCheckBox("Text", true));
        checkBoxPanel.add(new JCheckBox("Code", true));
        optionsPanel.add(checkBoxPanel);

        JRadioButton selectionButton = new JRadioButton("Selection");
        JRadioButton allButton = new JRadioButton("All");
        JRadioButton appletButton = new JRadioButton("Applet", true);

        ButtonGroup printRange = new ButtonGroup();
        printRange.add(selectionButton);
        printRange.add(allButton);
        printRange.add(appletButton);

        JPanel radioButtonPanel = new JPanel(new GridLayout(3, 1));
        radioButtonPanel.add(selectionButton);
        radioButtonPanel.add(allButton);
        radioButtonPanel.add(appletButton);
        optionsPanel.add(radioButtonPanel);
        settingsPanel.add(optionsPanel, BorderLayout.CENTER);

        JPanel qualityPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        qualityPanel.add(new JLabel("Printer Quality"));
        qualityPanel.add(new JComboBox<String>(new String[] {"High"}));
        qualityPanel.add(new JCheckBox("Print to File", true));
        settingsPanel.add(qualityPanel, BorderLayout.SOUTH);
        add(settingsPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new GridLayout(4, 1, 0, 3));
        buttonPanel.add(new JButton("OK"));
        buttonPanel.add(new JButton("Cancel"));
        buttonPanel.add(new JButton("Setup"));
        buttonPanel.add(new JButton("Help"));
        add(buttonPanel, BorderLayout.EAST);
    }

    public static void main(String[] args) {

        JFrame window = new JFrame("Printer");

        Printer panel = new Printer();
        window.add(panel);

        window.pack();
        window.setResizable(false);
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setVisible(true);
    }
}
