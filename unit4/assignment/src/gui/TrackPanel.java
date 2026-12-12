/*
Authors: Dinesh Sinnathamby and Roy Lu
Date: December 11th, 2026
Description: Draws the tracks and train sprites.
*/

package gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Image;
import java.io.File;
import java.io.IOException;
import javax.swing.ImageIcon;
import javax.swing.JPanel;
import model.Train;
import simulation.DispatchEngine;
import simulation.SimulationConfig;

/** Draws the junction tracks, parked trains, and the current movement. */
public final class TrackPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int panelHeight = 268;
    private static final int switchX = 143;
    private static final int switchY = 125;
    private static final int sidingX = 247;
    private static final int sidingY = 220;
    private static final int incomingX = 86;
    private static final int trackStartX = 16;
    private static final int expressY = 78;
    private static final int freightY = 172;
    private static final double sidingBendLength = Math.hypot(sidingX - switchX, sidingY - switchY);
    private static final double incomingBendLength = Math.hypot(switchX - incomingX, switchY - expressY);
    private static final int outboundEndX = switchX + SimulationConfig.outboundLength;
    private static final Position sidingEnd = calculateSidingPosition(SimulationConfig.sidingLength);
    private static final int panelWidth = (int) Math.ceil(Math.max(outboundEndX, sidingEnd.x)) + trackStartX;
    private static final Color railColor = new Color(62, 74, 83);
    private static final Color tieColor = new Color(161, 174, 181);
    private static final Color expressColor = new Color(29, 100, 146);
    private static final Color freightColor = new Color(154, 73, 33);
    private static final int spriteTopPadding = 12;

    private final transient DispatchEngine engine;
    private final transient Image expressEngine;
    private final transient Image expressCarriage;
    private final transient Image freightEngine;
    private final transient Image freightCarriage;

    /**
     * Loads the train sprites and prepares the track display.
     * @param engine Dispatch engine that supplies the train positions.
     * @throws IOException if the sprites cannot be loaded
     */
    public TrackPanel(DispatchEngine engine) throws IOException {
        this.engine = engine;
        File directory = findSpriteDirectory();
        expressEngine = loadSprite(new File(directory, "express_engine.png"));
        expressCarriage = loadSprite(new File(directory, "express_carriage.png"));
        freightEngine = loadSprite(new File(directory, "freight_engine.png"));
        freightCarriage = loadSprite(new File(directory, "freight_carriage.png"));
        setBackground(new Color(232, 239, 242));
        setPreferredSize(new Dimension(panelWidth, panelHeight));
    }

    /**
     * Draws the tracks and trains.
     * @param graphics Swing graphics context for this repaint.
     */
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics canvas = graphics.create();
        canvas.translate(Math.max(0, (getWidth() - panelWidth) / 2), 0);

        drawTracks(canvas);

        double parkedHead = SimulationConfig.sidingLength;
        // Place parked trains from the siding stop back toward the switch.
        for (Train train : engine.getHeld()) {
            drawTrain(canvas, train, parkedHead, true);
            parkedHead -= train.getLengthPixels();
        }

        Train moving = engine.getMovingTrain();
        // Draw the active train along the route it is using.
        if (moving != null) {
            int state = engine.getState();
            boolean inSiding = state == DispatchEngine.ENTERING_SIDING
                    || state == DispatchEngine.LEAVING_SIDING;
            drawTrain(canvas, moving, engine.getHeadPosition(), inSiding);
        }

        canvas.dispose();
    }

    /**
     * Draws the rails, siding stop, Switch A, and track labels.
     * @param canvas Graphics context for the panel.
     */
    private void drawTracks(Graphics canvas) {
        drawRails(canvas, trackStartX, expressY, incomingX, expressY);
        drawRails(canvas, incomingX, expressY, switchX, switchY);
        drawRails(canvas, trackStartX, freightY, incomingX, freightY);
        drawRails(canvas, incomingX, freightY, switchX, switchY);
        drawRails(canvas, switchX, switchY, outboundEndX, switchY);
        // Draw the straight part of the siding if it extends past the bend.
        if (SimulationConfig.sidingLength >= sidingBendLength) {
            drawRails(canvas, switchX, switchY, sidingX, sidingY);
            drawRails(canvas, sidingX, sidingY, sidingEnd.x, sidingEnd.y);
        } else {
            // The entire siding fits on the angled section.
            drawRails(canvas, switchX, switchY, sidingEnd.x, sidingEnd.y);
        }
        canvas.setColor(railColor);
        int stopX = (int) Math.round(sidingEnd.x);
        int stopY = (int) Math.round(sidingEnd.y);
        canvas.fillRect(stopX - 1, stopY - 8, 3, 16);
        canvas.fillOval(switchX - 5, switchY - 5, 10, 10);

        canvas.setFont(canvas.getFont().deriveFont(Font.BOLD, 12f));
        canvas.setColor(expressColor);
        canvas.drawString("Express track", trackStartX, 51);
        canvas.setColor(freightColor);
        canvas.drawString("Freight track", trackStartX, 205);
        canvas.setColor(railColor);
        canvas.drawString("Switch A", switchX + 8, 104);
        drawLabelAtEnd(canvas, "Outbound mainline", outboundEndX - 16, 104);
        drawLabelAtEnd(canvas, "Holding siding", sidingEnd.x - 16, 248);
    }

    /**
     * Aligns a track label near the end of its track.
     * @param canvas Graphics context for the panel.
     * @param text Track label to draw.
     * @param rightEdge Preferred right edge in pixels.
     * @param baseline Vertical position of the text baseline in pixels.
     */
    private void drawLabelAtEnd(Graphics canvas, String text, double rightEdge, int baseline) {
        int leftEdge = (int) Math.max(switchX + 78, rightEdge - canvas.getFontMetrics().stringWidth(text));
        canvas.drawString(text, leftEdge, baseline);
    }

    /**
     * Draws two rails and their ties between two points.
     * @param canvas Graphics context for the panel.
     * @param startX Horizontal coordinate of the segment start.
     * @param startY Vertical coordinate of the segment start.
     * @param endX Horizontal coordinate of the segment end.
     * @param endY Vertical coordinate of the segment end.
     */
    private void drawRails(Graphics canvas, double startX, double startY, double endX, double endY) {
        double length = Math.hypot(endX - startX, endY - startY);
        double stepX = (endX - startX) / length;
        double stepY = (endY - startY) / length;

        canvas.setColor(tieColor);
        // Space the ties 10 pixels apart along the rails.
        for (int offset = 3; offset < length; offset += 10) {
            double x = startX + offset * stepX;
            double y = startY + offset * stepY;
            drawLine(canvas, x - 9 * stepY, y + 9 * stepX, x + 9 * stepY, y - 9 * stepX);
        }
        canvas.setColor(railColor);
        drawLine(canvas, startX - 5 * stepY, startY + 5 * stepX, endX - 5 * stepY, endY + 5 * stepX);
        drawLine(canvas, startX + 5 * stepY, startY - 5 * stepX, endX + 5 * stepY, endY - 5 * stepX);
    }

    private void drawLine(Graphics canvas, double startX, double startY, double endX, double endY) {
        canvas.drawLine((int) Math.round(startX), (int) Math.round(startY),
                (int) Math.round(endX), (int) Math.round(endY));
    }

    /**
     * Draws visible train units and the engine label.
     * @param canvas Graphics context for the panel.
     * @param train Train to draw.
     * @param headPosition Position of the train head relative to Switch A, in pixels.
     * @param useSiding Whether the train follows the siding beyond Switch A.
     */
    private void drawTrain(Graphics canvas, Train train, double headPosition, boolean useSiding) {
        Graphics trainCanvas = canvas.create();
        // Clip sprites at the end of the track they are using.
        int rightEdge = useSiding
                ? (int) Math.ceil(sidingEnd.x) + SimulationConfig.trainWidth
                : outboundEndX;
        trainCanvas.clipRect(trackStartX, 0, rightEdge - trackStartX + 1, panelHeight);
        int unitWidth = SimulationConfig.pixelsPerUnit;
        double halfUnitWidth = unitWidth / 2.0;
        double minimumDistance = trackStartX - incomingX - incomingBendLength - unitWidth;
        // Use the route length to skip units outside the panel.
        int maximumDistance = useSiding ? SimulationConfig.sidingLength : SimulationConfig.outboundLength;
        int firstVisibleUnit = (int) Math.max(0,
                Math.ceil((headPosition - maximumDistance - halfUnitWidth - unitWidth) / unitWidth));
        int pastLastVisibleUnit = (int) Math.min(train.getLength(),
                Math.floor((headPosition - halfUnitWidth - minimumDistance) / unitWidth) + 1);
        boolean express = train.getType() == Train.EXPRESS;
        // Choose the colors and sprites for this train type.
        Color color = express ? expressColor : freightColor;
        Image engineSprite = express ? expressEngine : freightEngine;
        Image carriageSprite = express ? expressCarriage : freightCarriage;
        int height = SimulationConfig.trainWidth;
        // Draw only the units that can appear on the panel.
        for (int index = firstVisibleUnit; index < pastLastVisibleUnit; index++) {
            double unitPosition = headPosition - halfUnitWidth - (double) index * unitWidth;
            Position position = calculateTrainPosition(train.getType(), unitPosition, useSiding);
            // Use the engine sprite for the first unit.
            Image sprite = index == 0 ? engineSprite : carriageSprite;
            int x = (int) Math.round(position.x) - unitWidth / 2;
            int y = (int) Math.round(position.y) - height / 2;
            trainCanvas.drawImage(sprite, x, y, x + unitWidth, y + height,
                    0, spriteTopPadding, sprite.getWidth(null), sprite.getHeight(null), null);
        }

        // Label the train while its engine is on screen.
        if (firstVisibleUnit == 0 && pastLastVisibleUnit > 0 && headPosition - halfUnitWidth <= maximumDistance) {
            Position front = calculateTrainPosition(train.getType(), headPosition - halfUnitWidth, useSiding);
            trainCanvas.setColor(color.darker());
            trainCanvas.setFont(trainCanvas.getFont().deriveFont(Font.BOLD, 11f));
            trainCanvas.drawString(train.getId(), (int) Math.round(front.x) - 14, (int) Math.round(front.y) - 12);
        }

        trainCanvas.dispose();
    }

    private static File findSpriteDirectory() throws IOException {
        File folder = new File(".").getCanonicalFile();
        // Check parent folders so the app can also start from src.
        while (folder != null) {
            File directory = new File(folder, "media/train");
            // Stop at the first folder containing the sprites.
            if (directory.isDirectory()) {
                return directory;
            }
            folder = folder.getParentFile();
        }
        throw new IOException("Missing media/train folder.");
    }

    private static Image loadSprite(File file) throws IOException {
        ImageIcon icon = new ImageIcon(file.getPath());
        // Reject unreadable images and images too short to crop.
        if (icon.getIconHeight() <= spriteTopPadding) {
            throw new IOException("Could not load " + file.getName() + ".");
        }
        return icon.getImage();
    }

    /**
     * Maps route distance to screen coordinates.
     * @param type Type of train, which determines the incoming track.
     * @param distance Distance along the route relative to Switch A, in pixels.
     * @param useSiding Whether the route follows the siding beyond Switch A.
     * @return The screen coordinates at that distance.
     */
    private Position calculateTrainPosition(char type, double distance, boolean useSiding) {
        // Choose the incoming track height by train type.
        int incomingY = type == Train.EXPRESS ? expressY : freightY;
        // Use the straight approach before the bend.
        if (distance < -incomingBendLength) {
            return new Position(incomingX + distance + incomingBendLength, incomingY);
        }
        // Move along the bend on the way to the switch.
        if (distance < 0) {
            double fraction = -distance / incomingBendLength;
            return new Position(switchX + fraction * (incomingX - switchX),
                    switchY + fraction * (incomingY - switchY));
        }
        // After the switch, use the siding or outbound track.
        return useSiding ? calculateSidingPosition(distance) : new Position(switchX + distance, switchY);
    }

    /**
     * Finds the drawing position on the angled or straight part of the siding.
     * @param distance Distance along the siding from Switch A, in pixels.
     * @return The screen coordinates at that distance.
     */
    private static Position calculateSidingPosition(double distance) {
        // Follow the angled section until the siding straightens.
        if (distance < sidingBendLength) {
            double fraction = distance / sidingBendLength;
            return new Position(switchX + fraction * (sidingX - switchX),
                    switchY + fraction * (sidingY - switchY));
        }
        return new Position(sidingX + distance - sidingBendLength, sidingY);
    }

    /** Holds a point on the track. */
    private static final class Position {
        private final double x;
        private final double y;

        private Position(double x, double y) {
            this.x = x;
            this.y = y;
        }
    }
}
