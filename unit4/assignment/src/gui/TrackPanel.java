package gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import javax.swing.JPanel;
import model.Train;
import model.TrainType;
import simulation.DispatchEngine;
import simulation.SimulationConfig;

/** Draws the junction tracks, parked trains, and the current movement. */
public final class TrackPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int HEIGHT = 268;
    private static final int SWITCH_X = 143;
    private static final int SWITCH_Y = 125;
    private static final int SIDING_X = 247;
    private static final int SIDING_Y = 220;
    private static final int INCOMING_X = 86;
    private static final int TRACK_START = 16;
    private static final int EXPRESS_Y = 78;
    private static final int FREIGHT_Y = 172;
    private static final double SIDING_ANGLE = Math.atan2(SIDING_Y - SWITCH_Y, SIDING_X - SWITCH_X);
    private static final double SIDING_BEND = Math.hypot(SIDING_X - SWITCH_X, SIDING_Y - SWITCH_Y);
    private static final double INCOMING_BEND = Math.hypot(SWITCH_X - INCOMING_X, SWITCH_Y - EXPRESS_Y);
    private static final int OUTBOUND_END = SWITCH_X + SimulationConfig.OUTBOUND_LENGTH;
    private static final Position SIDING_END = sidingPosition(SimulationConfig.SIDING_LENGTH);
    private static final int WIDTH = (int) Math.ceil(Math.max(OUTBOUND_END, SIDING_END.x())) + TRACK_START;
    private static final Color RAIL = new Color(62, 74, 83);
    private static final Color TIES = new Color(161, 174, 181);
    private static final Color EXPRESS_COLOR = new Color(29, 100, 146);
    private static final Color FREIGHT_COLOR = new Color(154, 73, 33);
    private static final Color DETAIL = new Color(240, 246, 249);

    private final transient DispatchEngine engine;

    /** Creates a drawing panel backed by the current engine state. */
    public TrackPanel(DispatchEngine engine) {
        this.engine = engine;
        setBackground(new Color(232, 239, 242));
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
    }

    /** Paints the track layout and the visible units of each train. */
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D canvas = (Graphics2D) graphics.create();
        canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double scale = Math.min(1, getWidth() / (double) WIDTH);
        canvas.translate((getWidth() - WIDTH * scale) / 2, 0);
        canvas.scale(scale, scale);

        drawTracks(canvas);
        double parkedHead = SimulationConfig.SIDING_LENGTH;
        for (Train train : engine.getHeld()) {
            drawTrain(canvas, train, parkedHead, true);
            parkedHead -= train.getLengthPixels();
        }
        Train moving = engine.getMovingTrain();
        if (moving != null) {
            DispatchEngine.State state = engine.getState();
            boolean inSiding = state == DispatchEngine.State.ENTERING_SIDING || state == DispatchEngine.State.LEAVING_SIDING;
            drawTrain(canvas, moving, engine.getHeadPosition(), inSiding);
        }
        canvas.dispose();
    }

    private void drawTracks(Graphics2D canvas) {
        drawRails(canvas, TRACK_START, EXPRESS_Y, INCOMING_X, EXPRESS_Y);
        drawRails(canvas, INCOMING_X, EXPRESS_Y, SWITCH_X, SWITCH_Y);
        drawRails(canvas, TRACK_START, FREIGHT_Y, INCOMING_X, FREIGHT_Y);
        drawRails(canvas, INCOMING_X, FREIGHT_Y, SWITCH_X, SWITCH_Y);
        drawRails(canvas, SWITCH_X, SWITCH_Y, OUTBOUND_END, SWITCH_Y);
        if (SimulationConfig.SIDING_LENGTH >= SIDING_BEND) {
            drawRails(canvas, SWITCH_X, SWITCH_Y, SIDING_X, SIDING_Y);
            drawRails(canvas, SIDING_X, SIDING_Y, SIDING_END.x(), SIDING_END.y());
        } else {
            drawRails(canvas, SWITCH_X, SWITCH_Y, SIDING_END.x(), SIDING_END.y());
        }
        canvas.setStroke(new BasicStroke(3));
        canvas.setColor(RAIL);
        double stopX = 8 * Math.sin(SIDING_END.angle());
        double stopY = 8 * Math.cos(SIDING_END.angle());
        canvas.draw(new Line2D.Double(SIDING_END.x() + stopX, SIDING_END.y() - stopY,
                SIDING_END.x() - stopX, SIDING_END.y() + stopY));
        canvas.fillOval(SWITCH_X - 5, SWITCH_Y - 5, 10, 10);

        canvas.setFont(canvas.getFont().deriveFont(Font.BOLD, 12f));
        canvas.setColor(EXPRESS_COLOR);
        canvas.drawString("Express track", TRACK_START, 51);
        canvas.setColor(FREIGHT_COLOR);
        canvas.drawString("Freight track", TRACK_START, 205);
        canvas.setColor(RAIL);
        canvas.drawString("Switch A", SWITCH_X + 8, 104);
        drawLabelAtEnd(canvas, "Outbound mainline · " + SimulationConfig.OUTBOUND_LENGTH + " px", OUTBOUND_END - 16, 104);
        drawLabelAtEnd(canvas, "Holding siding · " + SimulationConfig.SIDING_LENGTH + " px", SIDING_END.x() - 16, 248);
    }

    private void drawLabelAtEnd(Graphics2D canvas, String text, double right, int y) {
        float left = (float) Math.max(SWITCH_X + 78, right - canvas.getFontMetrics().stringWidth(text));
        canvas.drawString(text, left, y);
    }

    private void drawRails(Graphics2D canvas, double x1, double y1, double x2, double y2) {
        AffineTransform original = canvas.getTransform();
        canvas.translate(x1, y1);
        canvas.rotate(Math.atan2(y2 - y1, x2 - x1));
        double length = Math.hypot(x2 - x1, y2 - y1);
        canvas.setStroke(new BasicStroke(2));
        canvas.setColor(TIES);
        for (int x = 3; x < length; x += 10) {
            canvas.drawLine(x, -9, x, 9);
        }
        canvas.setColor(RAIL);
        canvas.draw(new Line2D.Double(0, -5, length, -5));
        canvas.draw(new Line2D.Double(0, 5, length, 5));
        canvas.setTransform(original);
    }

    private void drawTrain(Graphics2D canvas, Train train, double head, boolean siding) {
        Graphics2D trainCanvas = (Graphics2D) canvas.create();
        int right = siding ? (int) Math.ceil(SIDING_END.x()) + SimulationConfig.TRAIN_WIDTH : OUTBOUND_END;
        trainCanvas.clipRect(TRACK_START, 0, right - TRACK_START + 1, HEIGHT);
        int unit = SimulationConfig.PIXELS_PER_UNIT;
        double midpoint = unit / 2.0;
        double minimum = TRACK_START - INCOMING_X - INCOMING_BEND - unit;
        int maximum = siding ? SimulationConfig.SIDING_LENGTH : SimulationConfig.OUTBOUND_LENGTH;
        int first = (int) Math.max(0, Math.ceil((head - maximum - midpoint - unit) / unit));
        int end = (int) Math.min(train.getLength(), Math.floor((head - midpoint - minimum) / unit) + 1);
        boolean express = train.getType() == TrainType.EXPRESS;
        Color color = express ? EXPRESS_COLOR : FREIGHT_COLOR;
        AffineTransform original = trainCanvas.getTransform();
        for (int index = first; index < end; index++) {
            Position position = trainPosition(train.getType(), head - midpoint - (double) index * unit, siding);
            trainCanvas.translate(position.x(), position.y());
            trainCanvas.rotate(position.angle());
            drawCar(trainCanvas, unit, express, color);
            trainCanvas.setTransform(original);
        }
        if (first == 0 && end > 0 && head - midpoint <= maximum) {
            Position front = trainPosition(train.getType(), head - midpoint, siding);
            trainCanvas.setColor(color.darker());
            trainCanvas.setFont(trainCanvas.getFont().deriveFont(Font.BOLD, 11f));
            trainCanvas.drawString(train.getId(), (float) front.x() - 14, (float) front.y() - 12);
        }
        trainCanvas.dispose();
    }

    private void drawCar(Graphics2D canvas, int unit, boolean express, Color color) {
        canvas.setColor(color);
        int bodyLength = unit - Math.max(1, unit / 3);
        canvas.fillRoundRect(-bodyLength / 2, -SimulationConfig.TRAIN_WIDTH / 2,
                bodyLength, SimulationConfig.TRAIN_WIDTH, 5, 5);
        canvas.setColor(DETAIL);
        int window = Math.max(1, unit / 5);
        if (express) {
            canvas.fillRoundRect(-window - 1, -3, window, 6, 2, 2);
            canvas.fillRoundRect(1, -3, window, 6, 2, 2);
        } else {
            canvas.drawLine(-window, -3, window, -3);
            canvas.drawLine(-window, 2, window, 2);
        }
    }

    private Position trainPosition(TrainType type, double distance, boolean siding) {
        int incomingY = type == TrainType.EXPRESS ? EXPRESS_Y : FREIGHT_Y;
        if (distance < -INCOMING_BEND) {
            return new Position(INCOMING_X + distance + INCOMING_BEND, incomingY, 0);
        }
        if (distance < 0) {
            double angle = Math.atan2(SWITCH_Y - incomingY, SWITCH_X - INCOMING_X);
            return positionFromSwitch(distance, angle);
        }
        return siding ? sidingPosition(distance) : new Position(SWITCH_X + distance, SWITCH_Y, 0);
    }

    private static Position sidingPosition(double distance) {
        if (distance < SIDING_BEND) {
            return positionFromSwitch(distance, SIDING_ANGLE);
        }
        return new Position(SIDING_X + distance - SIDING_BEND, SIDING_Y, 0);
    }

    private static Position positionFromSwitch(double distance, double angle) {
        return new Position(SWITCH_X + distance * Math.cos(angle), SWITCH_Y + distance * Math.sin(angle), angle);
    }

    private record Position(double x, double y, double angle) {}
}
