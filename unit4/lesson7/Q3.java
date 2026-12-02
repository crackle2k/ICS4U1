/*
Author: Dinesh Sinnathamby
Date: December 1st, 2026
Description: Plays a different sound at each edge of the scrolling marquee.
*/

import javax.swing.*;
import javax.sound.sampled.*;

public class Q3 extends Q2 {

    private Clip leftSound;
    private Clip rightSound;

    public Q3() {
        leftSound = createSound(440);
        rightSound = createSound(880);
    }

    private Clip createSound(int frequency) {
        int sampleRate = 44100;
        byte[] samples = new byte[sampleRate / 8];

        for (int i = 0; i < samples.length; i++) {
            double angle = 2 * Math.PI * frequency * i / sampleRate;
            double volume = 1.0 - (double) i / samples.length;
            samples[i] = (byte) (80 * volume * Math.sin(angle));
        }

        AudioFormat format = new AudioFormat(sampleRate, 8, 1, true, false);
        try {
            Clip sound = AudioSystem.getClip();
            sound.open(format, samples, 0, samples.length);
            return sound;
        } catch (LineUnavailableException | IllegalArgumentException exception) {
            System.err.println(exception.getMessage());
            return null;
        }
    }

    private void playSound(Clip sound) {
        if (sound != null) {
            sound.stop();
            sound.setFramePosition(0);
            sound.start();
        }
    }

    @Override
    protected void hitLeftBoundary() {
        playSound(leftSound);
    }

    @Override
    protected void hitRightBoundary() {
        playSound(rightSound);
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("Scrolling Marquee with Sound");

            Q3 panel = new Q3();
            window.add(panel);

            window.setSize(520, 180);
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setVisible(true);
        });
    }
}
