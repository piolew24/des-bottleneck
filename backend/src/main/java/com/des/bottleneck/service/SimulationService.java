package com.des.bottleneck.service;

import com.des.bottleneck.core.bottleneck.BottleneckAnalysisResult;
import com.des.bottleneck.core.engine.SimulationEngine;
import com.des.bottleneck.core.node.*;
import com.des.bottleneck.dto.*;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SimulationService {

    private final ProcessModelCompiler compiler;

    public SimulationService(ProcessModelCompiler compiler) {
        this.compiler = compiler;
    }

    public List<String> validateModel(ProcessModelDto model) {
        return compiler.validate(model);
    }

    public SimulationResultDto runBatch(SimulationRequestDto request) {
        List<String> errors = compiler.validate(request.model());
        if (!errors.isEmpty()) {
            return new SimulationResultDto(
                    0.0, 0, 0.0, 0.0, 0.0, 0,
                    Map.of(), Map.of(), null, false,
                    "Błędy walidacji modelu: " + String.join("; ", errors)
            );
        }

        SimulationEngine engine = compiler.compile(request.model(), request.seed());

        double maxTime = (request.maxTime() != null && request.maxTime() > 0.0) ? request.maxTime() : 1000.0;
        Integer maxEntities = request.maxEntities();

        if (maxEntities != null && maxEntities > 0) {
            engine.runUntilEntities(maxEntities);
        } else {
            engine.runUntil(maxTime);
        }

        return computeFinalResult(engine);
    }

    public SimulationTraceResultDto runInteractiveTrace(SimulationRequestDto request) {
        List<String> errors = compiler.validate(request.model());
        if (!errors.isEmpty()) {
            return new SimulationTraceResultDto(List.of(), null, false,
                    "Błędy walidacji modelu: " + String.join("; ", errors));
        }

        SimulationEngine engine = compiler.compile(request.model(), request.seed());
        engine.initialize();

        List<SimulationStepFrameDto> frames = new ArrayList<>();
        double maxTime = (request.maxTime() != null && request.maxTime() > 0.0) ? request.maxTime() : 300.0;
        int maxFrames = 750;

        // Initial frame (t = 0.0)
        frames.add(captureFrame(engine, 0, "Inicjalizacja modelu"));

        int stepIdx = 1;
        while (stepIdx <= maxFrames && engine.step()) {
            frames.add(captureFrame(engine, stepIdx, engine.getLastEventDescription()));
            if (engine.getCurrentTime() >= maxTime) {
                break;
            }
            stepIdx++;
        }

        SimulationResultDto finalResult = computeFinalResult(engine);
        return new SimulationTraceResultDto(frames, finalResult, true, "Pomyślnie wygenerowano trasę symulacji.");
    }

    private SimulationStepFrameDto captureFrame(SimulationEngine engine, int stepIndex, String description) {
        Map<String, String> serverStates = new LinkedHashMap<>();
        Map<String, Integer> queueLengths = new LinkedHashMap<>();
        Map<String, Integer> queueCapacities = new LinkedHashMap<>();

        for (Node node : engine.getNodes().values()) {
            if (node instanceof ServerNode server) {
                serverStates.put(server.getId(), server.getAggregateState().name());
            } else if (node instanceof QueueNode queue) {
                queueLengths.put(queue.getId(), queue.getQueueLength());
                queueCapacities.put(queue.getId(), queue.getCapacity());
            }
        }

        return new SimulationStepFrameDto(
                stepIndex,
                Math.round(engine.getCurrentTime() * 100.0) / 100.0,
                engine.getTotalCompletedEntities(),
                engine.getEventsProcessed(),
                serverStates,
                queueLengths,
                queueCapacities,
                description,
                engine.getLastActiveEdgeId(),
                engine.getLastActiveNodeId()
        );
    }

    private SimulationResultDto computeFinalResult(SimulationEngine engine) {
        double simTime = engine.getCurrentTime();
        int completed = engine.getTotalCompletedEntities();
        double throughput = simTime > 0.0 ? (double) completed / simTime : 0.0;

        // Statistics across sinks
        double totalLeadTime = 0.0;
        double totalWaitTime = 0.0;
        int sinkEntityCount = 0;

        for (Node node : engine.getNodes().values()) {
            if (node instanceof SinkNode sink) {
                sinkEntityCount += sink.getProcessedCount();
                totalLeadTime += sink.getLeadTimeTracker().getMean() * sink.getProcessedCount();
                totalWaitTime += sink.getWaitTimeTracker().getMean() * sink.getProcessedCount();
            }
        }

        double avgLeadTime = sinkEntityCount > 0 ? totalLeadTime / sinkEntityCount : 0.0;
        double avgWaitTime = sinkEntityCount > 0 ? totalWaitTime / sinkEntityCount : 0.0;

        // Queue Statistics
        Map<String, Double> avgQueueLengths = new LinkedHashMap<>();
        Map<String, Double> avgWaitTimesByQueue = new LinkedHashMap<>();

        for (Node node : engine.getNodes().values()) {
            if (node instanceof QueueNode queue) {
                avgQueueLengths.put(queue.getId(), queue.getQueueLengthTracker().getAverage(simTime));
                avgWaitTimesByQueue.put(queue.getId(), queue.getWaitTimeTracker().getMean());
            }
        }

        // Roser Bottleneck Analysis
        BottleneckAnalysisResult bottleneckReport = engine.analyzeBottlenecks();

        return new SimulationResultDto(
                simTime,
                completed,
                throughput,
                avgLeadTime,
                avgWaitTime,
                engine.getEventsProcessed(),
                avgQueueLengths,
                avgWaitTimesByQueue,
                bottleneckReport,
                true,
                "Symulacja zakończona pomyślnie."
        );
    }
}
