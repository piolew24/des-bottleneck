package com.des.bottleneck.core.distribution;

public interface Distribution {
    double sample();
    DistributionType getType();
    double getMean();
}
