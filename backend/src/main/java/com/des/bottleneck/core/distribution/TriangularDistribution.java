package com.des.bottleneck.core.distribution;

import java.util.random.RandomGenerator;

public class TriangularDistribution implements Distribution {
    private final double min;
    private final double mode;
    private final double max;
    private final RandomGenerator random;

    public TriangularDistribution(double min, double mode, double max, RandomGenerator random) {
        if (min < 0) {
            throw new IllegalArgumentException("Minimum cannot be negative: " + min);
        }
        if (mode < min || max < mode || min == max) {
            throw new IllegalArgumentException(
                    String.format("Invalid parameters: min (%f) <= mode (%f) <= max (%f)", min, mode, max));
        }
        this.min = min;
        this.mode = mode;
        this.max = max;
        this.random = random;
    }

    @Override
    public double sample() {
        double u = random.nextDouble();
        double fc = (mode - min) / (max - min);

        if (u < fc) {
            return min + Math.sqrt(u * (max - min) * (mode - min));
        } else {
            return max - Math.sqrt((1.0 - u) * (max - min) * (max - mode));
        }
    }

    @Override
    public DistributionType getType() {
        return DistributionType.TRIANGULAR;
    }

    @Override
    public double getMean() {
        return (min + mode + max) / 3.0;
    }

    public double getMin() {
        return min;
    }

    public double getMode() {
        return mode;
    }

    public double getMax() {
        return max;
    }
}
