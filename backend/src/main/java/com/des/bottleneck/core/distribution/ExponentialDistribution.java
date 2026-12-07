package com.des.bottleneck.core.distribution;

import java.util.random.RandomGenerator;

public class ExponentialDistribution implements Distribution {
    private final double mean;
    private final RandomGenerator random;

    public ExponentialDistribution(double mean, RandomGenerator random) {
        if (mean <= 0) {
            throw new IllegalArgumentException("Exponential mean must be positive, got: " + mean);
        }
        this.mean = mean;
        this.random = random;
    }

    public static ExponentialDistribution ofRate(double lambda, RandomGenerator random) {
        if (lambda <= 0) {
            throw new IllegalArgumentException("Exponential rate lambda must be positive, got: " + lambda);
        }
        return new ExponentialDistribution(1.0 / lambda, random);
    }

    @Override
    public double sample() {
        // Inverse transform sampling: X = -mean * ln(U), where U in (0, 1]
        double u = random.nextDouble();
        while (u <= 0.0) {
            u = random.nextDouble();
        }
        return -mean * Math.log(u);
    }

    @Override
    public DistributionType getType() {
        return DistributionType.EXPONENTIAL;
    }

    @Override
    public double getMean() {
        return mean;
    }

    public double getRate() {
        return 1.0 / mean;
    }
}
