package com.des.bottleneck.service;

import com.des.bottleneck.core.engine.SimulationEngine;
import com.des.bottleneck.core.node.SourceNode;
import com.des.bottleneck.dto.EdgeDto;
import com.des.bottleneck.dto.NodeDto;
import com.des.bottleneck.dto.ProcessModelDto;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class ProcessModelCompilerTest {

    @Test
    void compileSupportsLambdaRateAndMeanForExponentialDistribution() {
        ProcessModelCompiler compiler = new ProcessModelCompiler();

        ProcessModelDto dto = new ProcessModelDto(
                "exp-variants",
                "Exponential parameter key variants",
                List.of(
                        new NodeDto("src-lambda", "SOURCE", "Source Lambda", Map.of("x", 0.0, "y", 0.0),
                                Map.of("distribution", Map.of("type", "EXPONENTIAL", "lambda", 0.8))),
                        new NodeDto("src-rate", "SOURCE", "Source Rate", Map.of("x", 100.0, "y", 0.0),
                                Map.of("distribution", Map.of("type", "EXPONENTIAL", "rate", 0.5))),
                        new NodeDto("src-mean", "SOURCE", "Source Mean", Map.of("x", 200.0, "y", 0.0),
                                Map.of("distribution", Map.of("type", "EXPONENTIAL", "mean", 4.0))),
                        new NodeDto("snk", "SINK", "Sink", Map.of("x", 300.0, "y", 0.0), Map.of())
                ),
                List.of(
                        new EdgeDto("e1", "src-lambda", "snk", 1.0),
                        new EdgeDto("e2", "src-rate", "snk", 1.0),
                        new EdgeDto("e3", "src-mean", "snk", 1.0)
                )
        );

        SimulationEngine engine = compiler.compile(dto, 42L);

        SourceNode lambdaNode = assertInstanceOf(SourceNode.class, engine.getNode("src-lambda"));
        SourceNode rateNode = assertInstanceOf(SourceNode.class, engine.getNode("src-rate"));
        SourceNode meanNode = assertInstanceOf(SourceNode.class, engine.getNode("src-mean"));

        assertEquals(1.25, lambdaNode.getInterArrivalDistribution().getMean(), 1e-9);
        assertEquals(2.0, rateNode.getInterArrivalDistribution().getMean(), 1e-9);
        assertEquals(4.0, meanNode.getInterArrivalDistribution().getMean(), 1e-9);
    }
}
