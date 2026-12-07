package com.des.bottleneck.core;

import com.des.bottleneck.dto.*;
import com.des.bottleneck.service.ProcessModelCompiler;
import com.des.bottleneck.service.SimulationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class BranchingTopologyTest {

    private final ProcessModelCompiler compiler = new ProcessModelCompiler();
    private final SimulationService simulationService = new SimulationService(compiler);

    @Test
    @DisplayName("Router prowadzący bezpośrednio do Sink oraz Stanowiska bez kolejki działa bez wyjątku")
    void testRouterToSinkAndDirectServer() {
        for (String policy : List.of("PROBABILISTIC", "ROUND_ROBIN", "SHORTEST_QUEUE")) {
            List<NodeDto> nodes = List.of(
                    new NodeDto("src-1", "SOURCE", "Źródło", Map.of(),
                            Map.of("distribution", Map.of("type", "CONSTANT", "value", 1.0))),
                    new NodeDto("r-1", "ROUTER", "router.A", Map.of(),
                            Map.of("policy", policy)),
                    new NodeDto("srv-1", "SERVER", "stanowiskoA", Map.of(),
                            Map.of("channelCount", 1, "distribution", Map.of("type", "CONSTANT", "value", 3.0))),
                    new NodeDto("snk-1", "SINK", "sinkA", Map.of(), Map.of())
            );

            List<EdgeDto> edges = List.of(
                    new EdgeDto("e1", "src-1", "r-1", 1.0),
                    new EdgeDto("e2", "r-1", "snk-1", 1.0),
                    new EdgeDto("e3", "r-1", "srv-1", 1.0),
                    new EdgeDto("e4", "srv-1", "snk-1", 1.0)
            );

            ProcessModelDto model = new ProcessModelDto("branch-test", "Branch Test", nodes, edges);

            SimulationResultDto batchRes = simulationService.runBatch(
                    new SimulationRequestDto(model, 500.0, null, 42L));
            assertThat(batchRes.success()).isTrue();
            assertThat(batchRes.totalCompletedEntities()).isGreaterThan(0);

            SimulationTraceResultDto traceRes = simulationService.runInteractiveTrace(
                    new SimulationRequestDto(model, 100.0, null, 42L));
            assertThat(traceRes.success()).isTrue();
            assertThat(traceRes.frames()).isNotEmpty();
        }
    }

    @Test
    @DisplayName("Router między dwoma zajętymi stanowiskami bez kolejek nie rzuca IllegalStateException")
    void testRouterToTwoBusyServersWithoutQueues() {
        List<NodeDto> nodes = List.of(
                new NodeDto("src-1", "SOURCE", "Źródło", Map.of(),
                        Map.of("distribution", Map.of("type", "CONSTANT", "value", 0.5))),
                new NodeDto("r-1", "ROUTER", "Router", Map.of(),
                        Map.of("policy", "PROBABILISTIC")),
                new NodeDto("srv-1", "SERVER", "S1", Map.of(),
                        Map.of("channelCount", 1, "distribution", Map.of("type", "CONSTANT", "value", 5.0))),
                new NodeDto("srv-2", "SERVER", "S2", Map.of(),
                        Map.of("channelCount", 1, "distribution", Map.of("type", "CONSTANT", "value", 5.0))),
                new NodeDto("snk-1", "SINK", "Sink", Map.of(), Map.of())
        );

        List<EdgeDto> edges = List.of(
                new EdgeDto("e1", "src-1", "r-1", 1.0),
                new EdgeDto("e2", "r-1", "srv-1", 1.0),
                new EdgeDto("e3", "r-1", "srv-2", 1.0),
                new EdgeDto("e4", "srv-1", "snk-1", 1.0),
                new EdgeDto("e5", "srv-2", "snk-1", 1.0)
        );

        ProcessModelDto model = new ProcessModelDto("busy-servers", "Busy Servers", nodes, edges);
        SimulationResultDto result = simulationService.runBatch(
                new SimulationRequestDto(model, 100.0, null, 42L));

        assertThat(result.success()).isTrue();
        assertThat(result.totalCompletedEntities()).isGreaterThan(0);
    }

    @Test
    @DisplayName("Kolejka przed routerem opróżnia się poprawnie po zakończeniu obsługi na stanowiskach")
    void testQueueBeforeRouterToServers() {
        List<NodeDto> nodes = List.of(
                new NodeDto("src-1", "SOURCE", "Źródło", Map.of(),
                        Map.of("distribution", Map.of("type", "CONSTANT", "value", 1.0))),
                new NodeDto("q-1", "QUEUE", "Bufor", Map.of(),
                        Map.of("capacity", 50, "discipline", "FIFO")),
                new NodeDto("r-1", "ROUTER", "Router", Map.of(),
                        Map.of("policy", "ROUND_ROBIN")),
                new NodeDto("srv-1", "SERVER", "S1", Map.of(),
                        Map.of("channelCount", 1, "distribution", Map.of("type", "CONSTANT", "value", 2.0))),
                new NodeDto("srv-2", "SERVER", "S2", Map.of(),
                        Map.of("channelCount", 1, "distribution", Map.of("type", "CONSTANT", "value", 2.0))),
                new NodeDto("snk-1", "SINK", "Sink", Map.of(), Map.of())
        );

        List<EdgeDto> edges = List.of(
                new EdgeDto("e1", "src-1", "q-1", 1.0),
                new EdgeDto("e2", "q-1", "r-1", 1.0),
                new EdgeDto("e3", "r-1", "srv-1", 1.0),
                new EdgeDto("e4", "r-1", "srv-2", 1.0),
                new EdgeDto("e5", "srv-1", "snk-1", 1.0),
                new EdgeDto("e6", "srv-2", "snk-1", 1.0)
        );

        ProcessModelDto model = new ProcessModelDto("q-router-servers", "Queue Router Servers", nodes, edges);
        SimulationResultDto result = simulationService.runBatch(
                new SimulationRequestDto(model, 200.0, null, 42L));

        assertThat(result.success()).isTrue();
        assertThat(result.totalCompletedEntities()).isGreaterThan(180);
    }

    @Test
    @DisplayName("Dokładny payload z UI (EXPONENTIAL 2.0, brak kolejki) działa w trybie batch i trace")
    void testExactFrontendPayloadRouterToSinkAndServer() {
        List<NodeDto> nodes = List.of(
                new NodeDto("source-11", "SOURCE", "Nowe Źródło", Map.of("x", 100.0, "y", 150.0),
                        Map.of("distribution", Map.of("type", "EXPONENTIAL", "mean", 2.0))),
                new NodeDto("router-12", "ROUTER", "Nowy Router", Map.of("x", 350.0, "y", 150.0),
                        Map.of("distribution", Map.of("type", "EXPONENTIAL", "mean", 2.0))),
                new NodeDto("server-13", "SERVER", "Nowe Stanowisko", Map.of("x", 600.0, "y", 250.0),
                        Map.of("distribution", Map.of("type", "EXPONENTIAL", "mean", 2.0), "channelCount", 1)),
                new NodeDto("sink-14", "SINK", "Nowe Ujście", Map.of("x", 850.0, "y", 150.0),
                        Map.of("distribution", Map.of("type", "EXPONENTIAL", "mean", 2.0)))
        );

        List<EdgeDto> edges = List.of(
                new EdgeDto("e1", "source-11", "router-12", 1.0),
                new EdgeDto("e2", "router-12", "sink-14", 1.0),
                new EdgeDto("e3", "router-12", "server-13", 1.0),
                new EdgeDto("e4", "server-13", "sink-14", 1.0)
        );

        ProcessModelDto model = new ProcessModelDto("process-model-ui", "Symulowany Proces", nodes, edges);

        SimulationResultDto batchRes = simulationService.runBatch(
                new SimulationRequestDto(model, 2000.0, null, 42L));
        assertThat(batchRes.success()).isTrue();
        assertThat(batchRes.totalCompletedEntities()).isGreaterThan(0);

        SimulationTraceResultDto traceRes = simulationService.runInteractiveTrace(
                new SimulationRequestDto(model, 2000.0, null, 42L));
        assertThat(traceRes.success()).isTrue();
        assertThat(traceRes.frames()).isNotEmpty();
        assertThat(traceRes.finalResult()).isNotNull();
    }
}
