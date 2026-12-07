package com.des.bottleneck.core.statistics;

public class TimeWeightedAccumulator {
    private double lastUpdateTime = 0.0;
    private double currentValue = 0.0;
    private double integratedArea = 0.0;
    private double minValue = 0.0;
    private double maxValue = 0.0;
    private boolean initialized = false;

    public synchronized void update(double newValue, double currentTime) {
        if (!initialized) {
            currentValue = newValue;
            minValue = newValue;
            maxValue = newValue;
            lastUpdateTime = currentTime;
            initialized = true;
            return;
        }

        if (currentTime > lastUpdateTime) {
            double duration = currentTime - lastUpdateTime;
            integratedArea += currentValue * duration;
            lastUpdateTime = currentTime;
        }

        currentValue = newValue;
        if (newValue < minValue) minValue = newValue;
        if (newValue > maxValue) maxValue = newValue;
    }

    public synchronized double getAverage(double currentTime) {
        if (!initialized || currentTime <= 0.0) {
            return currentValue;
        }
        double totalArea = integratedArea;
        if (currentTime > lastUpdateTime) {
            totalArea += currentValue * (currentTime - lastUpdateTime);
        }
        return totalArea / currentTime;
    }

    public synchronized double getCurrentValue() {
        return currentValue;
    }

    public synchronized double getMinValue() {
        return minValue;
    }

    public synchronized double getMaxValue() {
        return maxValue;
    }

    public synchronized void reset() {
        lastUpdateTime = 0.0;
        currentValue = 0.0;
        integratedArea = 0.0;
        minValue = 0.0;
        maxValue = 0.0;
        initialized = false;
    }
}
