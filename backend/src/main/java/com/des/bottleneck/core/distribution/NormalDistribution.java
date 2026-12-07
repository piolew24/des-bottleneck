package com.des.bottleneck.core.distribution;

import java.util.random.RandomGenerator;

public class NormalDistribution implements Distribution {
    private final double mean;
    private final double stdDev;
    private final double minBound;
    private final RandomGenerator random;

    public NormalDistribution(double mean, double stdDev, RandomGenerator random) {
        this(mean, stdDev, 0.0001, random);
    }

    public NormalDistribution(double mean, double stdDev, double minBound, RandomGenerator random) {
        if (mean <= 0) {
            throw new IllegalArgumentException("Mean must be positive: " + mean);
        }
        if (stdDev < 0) {
            throw new IllegalArgumentException("Standard deviation cannot be negative: " + stdDev);
        }
        this.mean = mean;
        this.stdDev = stdDev;
        this.minBound = minBound;
        this.random = random;
    }

    @Override
    public double sample() {
        // Truncated normal distribution (values must be >= minBound)
        int attempts = 0;
        while (attempts++ < 100) {
            double sample = mean + stdDev * random.nextGaussian();
            if (sample >= minBound) {
                return sample;
            }
        }
        return Math.max(minBound, mean);
    }

    @Override
    public DistributionType getType() {
        return DistributionType.NORMAL;
    }

    @Override
    public double getMean() {
        return mean;
    }

    public double getStdDev() {
        return stdDev;
    }
}
