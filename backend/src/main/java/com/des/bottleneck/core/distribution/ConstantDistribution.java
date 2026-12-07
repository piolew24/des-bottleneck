package com.des.bottleneck.core.distribution;

public class ConstantDistribution implements Distribution {
    private final double value;

    public ConstantDistribution(double value) {
        if (value < 0) {
            throw new IllegalArgumentException("Constant value cannot be negative: " + value);
        }
        this.value = value;
    }

    @Override
    public double sample() {
        return value;
    }

    @Override
    public DistributionType getType() {
        return DistributionType.CONSTANT;
    }

    @Override
    public double getMean() {
        return value;
    }

    public double getValue() {
        return value;
    }
}
