package com.des.bottleneck.core.distribution;

import java.util.Objects;
import java.util.random.RandomGenerator;

public class ErlangDistribution implements Distribution {
    private final int shape;
    private final double mean;
    private final ExponentialDistribution phaseDistribution;

    public ErlangDistribution(int shape, double mean, RandomGenerator random) {
        if (shape < 1) {
            throw new IllegalArgumentException("Erlang shape k must be >= 1, got: " + shape);
        }
        if (Double.isNaN(mean) || Double.isInfinite(mean) || mean <= 0.0) {
            throw new IllegalArgumentException("Erlang mean must be positive, got: " + mean);
        }
        Objects.requireNonNull(random, "RandomGenerator must not be null");
        this.shape = shape;
        this.mean = mean;
        this.phaseDistribution = new ExponentialDistribution(mean / shape, random);
    }

    @Override
    public double sample() {
        double sum = 0.0;
        for (int i = 0; i < shape; i++) {
            sum += phaseDistribution.sample();
        }
        return sum;
    }

    @Override
    public DistributionType getType() {
        return DistributionType.ERLANG;
    }

    @Override
    public double getMean() {
        return mean;
    }

    public int getShape() {
        return shape;
    }

    public double getPhaseRate() {
        return shape / mean;
    }
}
