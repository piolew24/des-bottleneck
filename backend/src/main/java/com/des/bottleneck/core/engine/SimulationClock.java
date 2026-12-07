package com.des.bottleneck.core.engine;

public class SimulationClock {
    private double currentTime = 0.0;

    public double getTime() {
        return currentTime;
    }

    public void advanceTo(double targetTime) {
        if (targetTime < currentTime) {
            throw new IllegalArgumentException(
                    String.format("Simulation clock cannot move backwards! Current: %f, Target: %f", currentTime, targetTime));
        }
        this.currentTime = targetTime;
    }

    public void reset() {
        this.currentTime = 0.0;
    }
}
