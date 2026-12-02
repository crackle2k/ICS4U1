/*
Author: Dinesh Sinnathamby
Date: December 1st, 2026
Description: Scrolls a line of text from left to right and starts it again at the left edge.
*/

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class Q2 extends JPanel implements ActionListener {

    private final String message = "Welcome to Java Multimedia!";
    private int x;

    public Q2() {
        setFont(new Font("SansSerif", Font.BOLD, 24));
        x = -getFontMetrics(getFont()).stringWidth(message);

        Timer timer = new Timer(20, this);
        timer.start();
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        int panelWidth = getWidth();
        if (panelWidth == 0) {
            return;
        }

        int textWidth = getFontMetrics(getFont()).stringWidth(message);
        int previousRightEdge = x + textWidth;
        x += 2;
        int rightEdge = x + textWidth;

        if (previousRightEdge <= 0 && rightEdge > 0) {
            hitLeftBoundary();
        }
        if (previousRightEdge < panelWidth && rightEdge >= panelWidth) {
            hitRightBoundary();
        }
        if (x >= panelWidth) {
            x = -textWidth;
        }

        repaint();
    }

    protected void hitLeftBoundary() {
    }

    protected void hitRightBoundary() {
    }

    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);

        FontMetrics metrics = g.getFontMetrics();
        int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
        g.drawString(message, x, y);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("Scrolling Marquee");

            Q2 panel = new Q2();
            window.add(panel);

            window.setSize(520, 180);
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setVisible(true);
        });
    }
}
