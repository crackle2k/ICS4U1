/*
Authors: Dinesh Sinnathamby and Roy Lu
Last modified: December 11, 2026
Description: Draws the incoming tracks, Switch A, the outbound mainline, and the holding siding.
Uses engine and carriage sprites to show moving and parked trains.
*/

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
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.JPanel;
import model.Train;
import model.TrainType;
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
    private static final double sidingAngle = Math.atan2(sidingY - switchY, sidingX - switchX);
    private static final double sidingBendLength = Math.hypot(sidingX - switchX, sidingY - switchY);
    private static final double incomingBendLength = Math.hypot(switchX - incomingX, switchY - expressY);
    private static final int outboundEndX = switchX + SimulationConfig.outboundLength;
    private static final Position sidingEnd = calculateSidingPosition(SimulationConfig.sidingLength);
    private static final int panelWidth = (int) Math.ceil(Math.max(outboundEndX, sidingEnd.getScreenX())) + trackStartX;
    private static final Color railColor = new Color(62, 74, 83);
    private static final Color tieColor = new Color(161, 174, 181);
    private static final Color expressColor = new Color(29, 100, 146);
    private static final Color freightColor = new Color(154, 73, 33);
    private static final int spriteTopPadding = 12;

    private final transient DispatchEngine engine;
    private final transient TrainSprites expressSprites;
    private final transient TrainSprites freightSprites;

    public TrackPanel(DispatchEngine engine) throws IOException {
        /*
         * Loads the train sprites and sets up the track display.
         * @param engine Dispatch engine that supplies the train positions.
         * No return value.
         */
        this.engine = engine;
        Path directory = findSpriteDirectory();
        expressSprites = new TrainSprites(loadSprite(directory.resolve("express_engine.png")),
                loadSprite(directory.resolve("express_carriage.png")));
        freightSprites = new TrainSprites(loadSprite(directory.resolve("freight_engine.png")),
                loadSprite(directory.resolve("freight_carriage.png")));
        setBackground(new Color(232, 239, 242));
        setPreferredSize(new Dimension(panelWidth, panelHeight));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        /*
         * Draws the tracks and trains at a scale that fits the panel.
         * @param graphics Swing graphics context for this repaint.
         * No return value.
         */
        super.paintComponent(graphics);
        Graphics2D canvas = (Graphics2D) graphics.create();
        canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double scale = Math.min(1, getWidth() / (double) panelWidth);
        canvas.translate((getWidth() - panelWidth * scale) / 2, 0);
        canvas.scale(scale, scale);

        drawTracks(canvas);

        double parkedHead = SimulationConfig.sidingLength;
        for (Train train : engine.getHeld()) {
            drawTrain(canvas, train, parkedHead, true);
            parkedHead -= train.getLengthPixels();
        }

        Train moving = engine.getMovingTrain();
        if (moving != null) {
            DispatchEngine.State state = engine.getState();
            boolean inSiding = state == DispatchEngine.State.ENTERING_SIDING
                    || state == DispatchEngine.State.LEAVING_SIDING;
            drawTrain(canvas, moving, engine.getHeadPosition(), inSiding);
        }

        canvas.dispose();
    }

    private void drawTracks(Graphics2D canvas) {
        /*
         * Draws the rails, siding stop, Switch A, and track labels.
         * @param canvas Graphics context for the panel.
         * No return value.
         */
        drawRails(canvas, trackStartX, expressY, incomingX, expressY);
        drawRails(canvas, incomingX, expressY, switchX, switchY);
        drawRails(canvas, trackStartX, freightY, incomingX, freightY);
        drawRails(canvas, incomingX, freightY, switchX, switchY);
        drawRails(canvas, switchX, switchY, outboundEndX, switchY);
        if (SimulationConfig.sidingLength >= sidingBendLength) {
            drawRails(canvas, switchX, switchY, sidingX, sidingY);
            drawRails(canvas, sidingX, sidingY, sidingEnd.getScreenX(), sidingEnd.getScreenY());
        } else {
            drawRails(canvas, switchX, switchY, sidingEnd.getScreenX(), sidingEnd.getScreenY());
        }
        canvas.setStroke(new BasicStroke(3));
        canvas.setColor(railColor);
        double stopX = 8 * Math.sin(sidingEnd.getAngle());
        double stopY = 8 * Math.cos(sidingEnd.getAngle());
        canvas.draw(new Line2D.Double(sidingEnd.getScreenX() + stopX, sidingEnd.getScreenY() - stopY,
                sidingEnd.getScreenX() - stopX, sidingEnd.getScreenY() + stopY));
        canvas.fillOval(switchX - 5, switchY - 5, 10, 10);

        canvas.setFont(canvas.getFont().deriveFont(Font.BOLD, 12f));
        canvas.setColor(expressColor);
        canvas.drawString("Express track", trackStartX, 51);
        canvas.setColor(freightColor);
        canvas.drawString("Freight track", trackStartX, 205);
        canvas.setColor(railColor);
        canvas.drawString("Switch A", switchX + 8, 104);
        drawLabelAtEnd(canvas, "Outbound mainline · " + SimulationConfig.outboundLength + " px", outboundEndX - 16, 104);
        drawLabelAtEnd(canvas, "Holding siding · " + SimulationConfig.sidingLength + " px", sidingEnd.getScreenX() - 16, 248);
    }

    private void drawLabelAtEnd(Graphics2D canvas, String text, double rightEdge, int baseline) {
        /*
         * Aligns a track label near the end of its track.
         * @param canvas Graphics context for the panel.
         * @param text Track label to draw.
         * @param rightEdge Preferred right edge in pixels.
         * @param baseline Vertical position of the text baseline in pixels.
         * No return value.
         */
        float leftEdge = (float) Math.max(switchX + 78, rightEdge - canvas.getFontMetrics().stringWidth(text));
        canvas.drawString(text, leftEdge, baseline);
    }

    private void drawRails(Graphics2D canvas, double startX, double startY, double endX, double endY) {
        /*
         * Draws two rails and their ties between two points.
         * @param canvas Graphics context for the panel.
         * @param startX Horizontal coordinate of the segment start.
         * @param startY Vertical coordinate of the segment start.
         * @param endX Horizontal coordinate of the segment end.
         * @param endY Vertical coordinate of the segment end.
         * No return value.
         */
        AffineTransform original = canvas.getTransform();
        // Rotate the canvas so the two rails can be drawn as horizontal lines.
        canvas.translate(startX, startY);
        canvas.rotate(Math.atan2(endY - startY, endX - startX));
        double length = Math.hypot(endX - startX, endY - startY);
        canvas.setStroke(new BasicStroke(2));
        canvas.setColor(tieColor);
        for (int tieOffset = 3; tieOffset < length; tieOffset += 10) {
            canvas.drawLine(tieOffset, -9, tieOffset, 9);
        }
        canvas.setColor(railColor);
        canvas.draw(new Line2D.Double(0, -5, length, -5));
        canvas.draw(new Line2D.Double(0, 5, length, 5));
        canvas.setTransform(original);
    }

    private void drawTrain(Graphics2D canvas, Train train, double headPosition, boolean useSiding) {
        /*
         * Draws the visible units of a train and the ID by its engine.
         * @param canvas Graphics context for the panel.
         * @param train Train to draw.
         * @param headPosition Position of the train head relative to Switch A, in pixels.
         * @param useSiding Whether the train follows the siding beyond Switch A.
         * No return value.
         */
        Graphics2D trainCanvas = (Graphics2D) canvas.create();
        trainCanvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int rightEdge = useSiding
                ? (int) Math.ceil(sidingEnd.getScreenX()) + SimulationConfig.trainWidth
                : outboundEndX;
        trainCanvas.clipRect(trackStartX, 0, rightEdge - trackStartX + 1, panelHeight);
        int unitWidth = SimulationConfig.pixelsPerUnit;
        double halfUnitWidth = unitWidth / 2.0;
        double minimumDistance = trackStartX - incomingX - incomingBendLength - unitWidth;
        int maximumDistance = useSiding ? SimulationConfig.sidingLength : SimulationConfig.outboundLength;
        // Skip units outside the visible part of the track.
        int firstVisibleUnit = (int) Math.max(0,
                Math.ceil((headPosition - maximumDistance - halfUnitWidth - unitWidth) / unitWidth));
        int pastLastVisibleUnit = (int) Math.min(train.getLength(),
                Math.floor((headPosition - halfUnitWidth - minimumDistance) / unitWidth) + 1);
        boolean express = train.getType() == TrainType.EXPRESS;
        Color color = express ? expressColor : freightColor;
        TrainSprites sprites = express ? expressSprites : freightSprites;
        AffineTransform originalTransform = trainCanvas.getTransform();
        for (int index = firstVisibleUnit; index < pastLastVisibleUnit; index++) {
            double unitPosition = headPosition - halfUnitWidth - (double) index * unitWidth;
            Position position = calculateTrainPosition(train.getType(), unitPosition, useSiding);
            trainCanvas.translate(position.getScreenX(), position.getScreenY());
            trainCanvas.rotate(position.getAngle());
            BufferedImage sprite = index == 0 ? sprites.getEngine() : sprites.getCarriage();
            int height = Math.round(unitWidth * (float) sprite.getHeight() / sprite.getWidth());
            trainCanvas.drawImage(sprite, -unitWidth / 2, -height / 2, unitWidth, height, null);
            trainCanvas.setTransform(originalTransform);
        }

        if (firstVisibleUnit == 0 && pastLastVisibleUnit > 0 && headPosition - halfUnitWidth <= maximumDistance) {
            Position front = calculateTrainPosition(train.getType(), headPosition - halfUnitWidth, useSiding);
            trainCanvas.setColor(color.darker());
            trainCanvas.setFont(trainCanvas.getFont().deriveFont(Font.BOLD, 11f));
            trainCanvas.drawString(train.getId(), (float) front.getScreenX() - 14, (float) front.getScreenY() - 12);
        }

        trainCanvas.dispose();
    }

    private static Path findSpriteDirectory() throws IOException {
        /*
         * Looks for the train images in the working directory and its parents.
         * No parameters.
         * @return The path to the sprite directory.
         */
        Path workingDirectory = Path.of("").toAbsolutePath();
        for (Path folder = workingDirectory; folder != null; folder = folder.getParent()) {
            Path directory = folder.resolve("media").resolve("train");
            if (Files.isDirectory(directory)) {
                return directory;
            }
        }
        throw new IOException("Could not find media/train from " + workingDirectory + ".");
    }

    private static BufferedImage loadSprite(Path file) throws IOException {
        /*
         * Reads a sprite and crops its top padding.
         * @param file Path to the sprite image.
         * @return The cropped sprite image.
         */
        BufferedImage image;
        try {
            image = ImageIO.read(file.toFile());
        } catch (IOException exception) {
            throw new IOException("Could not read train sprite " + file + ".", exception);
        }
        if (image == null || image.getHeight() <= spriteTopPadding) {
            throw new IOException("Invalid train sprite " + file + ".");
        }
        return image.getSubimage(0, spriteTopPadding, image.getWidth(), image.getHeight() - spriteTopPadding);
    }

    private Position calculateTrainPosition(TrainType type, double distance, boolean useSiding) {
        /*
         * Converts a distance along a train route to a drawing position.
         * @param type Type of train, which determines the incoming track.
         * @param distance Distance along the route relative to Switch A, in pixels.
         * @param useSiding Whether the route follows the siding beyond Switch A.
         * @return The screen coordinates and track angle at that distance.
         */
        int incomingY = type == TrainType.EXPRESS ? expressY : freightY;
        if (distance < -incomingBendLength) {
            return new Position(incomingX + distance + incomingBendLength, incomingY, 0);
        }
        if (distance < 0) {
            double angle = Math.atan2(switchY - incomingY, switchX - incomingX);
            return calculatePositionFromSwitch(distance, angle);
        }
        return useSiding ? calculateSidingPosition(distance) : new Position(switchX + distance, switchY, 0);
    }

    private static Position calculateSidingPosition(double distance) {
        /*
         * Finds the drawing position on the angled or straight part of the siding.
         * @param distance Distance along the siding from Switch A, in pixels.
         * @return The screen coordinates and track angle at that distance.
         */
        if (distance < sidingBendLength) {
            return calculatePositionFromSwitch(distance, sidingAngle);
        }
        return new Position(sidingX + distance - sidingBendLength, sidingY, 0);
    }

    private static Position calculatePositionFromSwitch(double distance, double angle) {
        /*
         * Uses the track angle to project a distance onto the panel.
         * @param distance Signed distance from Switch A, in pixels.
         * @param angle Angle of the track segment, in radians.
         * @return The screen coordinates at that distance and the track angle.
         */
        return new Position(switchX + distance * Math.cos(angle), switchY + distance * Math.sin(angle), angle);
    }

    /** Holds the screen coordinates and track angle for a point on the track. */
    private static final class Position {
        private final double screenX;
        private final double screenY;
        private final double angle;

        private Position(double screenX, double screenY, double angle) {
            /*
             * Stores the values needed to place and rotate a train sprite.
             * @param screenX Horizontal coordinate in pixels.
             * @param screenY Vertical coordinate in pixels.
             * @param angle Track angle in radians.
             * No return value.
             */
            this.screenX = screenX;
            this.screenY = screenY;
            this.angle = angle;
        }

        private double getScreenX() {
            /*
             * Reports the horizontal drawing position.
             * No parameters.
             * @return The horizontal coordinate in pixels.
             */
            return screenX;
        }

        private double getScreenY() {
            /*
             * Reports the vertical drawing position.
             * No parameters.
             * @return The vertical coordinate in pixels.
             */
            return screenY;
        }

        private double getAngle() {
            /*
             * Reports how much to rotate a sprite at this position.
             * No parameters.
             * @return The track angle in radians.
             */
            return angle;
        }
    }

    /** Holds the engine and carriage images for one train type. */
    private static final class TrainSprites {
        private final BufferedImage engine;
        private final BufferedImage carriage;

        private TrainSprites(BufferedImage engine, BufferedImage carriage) {
            /*
             * Stores the two images for a train type.
             * @param engine Cropped image for the first unit.
             * @param carriage Cropped image for the remaining units.
             * No return value.
             */
            this.engine = engine;
            this.carriage = carriage;
        }

        private BufferedImage getEngine() {
            /*
             * Selects the image for the first unit.
             * No parameters.
             * @return The engine sprite.
             */
            return engine;
        }

        private BufferedImage getCarriage() {
            /*
             * Selects the image for the units behind the engine.
             * No parameters.
             * @return The carriage sprite.
             */
            return carriage;
        }
    }
}
