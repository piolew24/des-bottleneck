package com.des.bottleneck.core.distribution;

import java.util.random.RandomGenerator;

public class UniformDistribution implements Distribution {
    private final double min;
    private final double max;
    private final RandomGenerator random;

    public UniformDistribution(double min, double max, RandomGenerator random) {
        if (min < 0) {
            throw new IllegalArgumentException("Minimum cannot be negative: " + min);
        }
        if (max <= min) {
            throw new IllegalArgumentException("Maximum must be greater than minimum: " + max + " > " + min);
        }
        this.min = min;
        this.max = max;
        this.random = random;
    }

    @Override
    public double sample() {
        return min + (max - min) * random.nextDouble();
    }

    @Override
    public DistributionType getType() {
        return DistributionType.UNIFORM;
    }

    @Override
    public double getMean() {
        return (min + max) / 2.0;
    }

    public double getMin() {
        return min;
    }

    public double getMax() {
        return max;
    }
}
