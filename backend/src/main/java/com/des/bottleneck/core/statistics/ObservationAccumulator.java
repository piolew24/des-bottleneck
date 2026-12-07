package com.des.bottleneck.core.statistics;

public class ObservationAccumulator {
    private long count = 0;
    private double sum = 0.0;
    private double sumOfSquares = 0.0;
    private double min = Double.POSITIVE_INFINITY;
    private double max = Double.NEGATIVE_INFINITY;

    public synchronized void record(double value) {
        count++;
        sum += value;
        sumOfSquares += value * value;
        if (value < min) min = value;
        if (value > max) max = value;
    }

    public synchronized long getCount() {
        return count;
    }

    public synchronized double getMean() {
        return count == 0 ? 0.0 : sum / count;
    }

    public synchronized double getVariance() {
        if (count <= 1) return 0.0;
        double mean = getMean();
        return (sumOfSquares - count * mean * mean) / (count - 1);
    }

    public synchronized double getStandardDeviation() {
        return Math.sqrt(getVariance());
    }

    public synchronized double getMin() {
        return count == 0 ? 0.0 : min;
    }

    public synchronized double getMax() {
        return count == 0 ? 0.0 : max;
    }

    public synchronized void reset() {
        count = 0;
        sum = 0.0;
        sumOfSquares = 0.0;
        min = Double.POSITIVE_INFINITY;
        max = Double.NEGATIVE_INFINITY;
    }
}
