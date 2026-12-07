package com.des.bottleneck.core;

import com.des.bottleneck.core.distribution.ConstantDistribution;
import com.des.bottleneck.core.distribution.ExponentialDistribution;
import com.des.bottleneck.core.distribution.NormalDistribution;
import com.des.bottleneck.core.engine.SimulationEngine;
import com.des.bottleneck.core.model.RoutingPolicy;
import com.des.bottleneck.core.node.*;
import com.des.bottleneck.dto.*;
import com.des.bottleneck.service.ProcessModelCompiler;
import com.des.bottleneck.service.SimulationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

public class RouterAndTraceExperimentTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ProcessModelCompiler compiler = new ProcessModelCompiler();
    private final SimulationService simulationService = new SimulationService(compiler);

    @Test
    @DisplayName("Eksperyment A: Porownanie polityk routingu RouterNode")
    void testRouterPolicies() {
        double horizon = 50000.0;
        long seed = 42L;

        System.out.println("=== EKSPERYMENT A: POROWNANIE POLITYK ROUTINGU ROUTERNODE (T=50 000s) ===");
        System.out.println("Polityka | rho_A [%] | rho_B [%] | beta_A [%] | beta_B [%] | lambda_out | LeadTime W [s] | eps_Little [%]");
        System.out.println("----------------------------------------------------------------------------------------------------------");

        for (RoutingPolicy policy : List.of(RoutingPolicy.PROBABILISTIC, RoutingPolicy.ROUND_ROBIN, RoutingPolicy.SHORTEST_QUEUE)) {
            RandomGenerator rng = RandomGeneratorFactory.of("L64X128MixRandom").create(seed);
            SimulationEngine engine = new SimulationEngine();

            // Source(Exp(1.6)) -> Q_in(inf) -> RouterNode -> { Q_A(K=10) -> M_A(N(1.4, 0.3)) -> Sink ; Q_B(K=10) -> M_B(N(0.8, 0.2)) -> Sink }
            SourceNode source = new SourceNode("src", "Source", new ExponentialDistribution(1.6, rng));
            QueueNode qIn = new QueueNode("q_in", "Q_in", Integer.MAX_VALUE);
            RouterNode router = new RouterNode("router", "Router", policy, rng);

            QueueNode qA = new QueueNode("q_a", "Q_A", 10);
            ServerNode mA = new ServerNode("m_a", "M_A", new NormalDistribution(1.4, 0.3, rng));

            QueueNode qB = new QueueNode("q_b", "Q_B", 10);
            ServerNode mB = new ServerNode("m_b", "M_B", new NormalDistribution(0.8, 0.2, rng));

            SinkNode sink = new SinkNode("snk", "Sink");

            engine.addNode(source);
            engine.addNode(qIn);
            engine.addNode(router);
            engine.addNode(qA);
            engine.addNode(mA);
            engine.addNode(qB);
            engine.addNode(mB);
            engine.addNode(sink);

            engine.connect("src", "q_in");
            engine.connect("q_in", "router");
            engine.connect("router", "q_a", 0.5);
            engine.connect("router", "q_b", 0.5);
            engine.connect("q_a", "m_a");
            engine.connect("m_a", "snk");
            engine.connect("q_b", "m_b");
            engine.connect("m_b", "snk");

            engine.runUntil(horizon);

            var bottleneckResult = engine.analyzeBottlenecks();
            double rhoA = bottleneckResult.utilizationPercentages().getOrDefault("m_a", 0.0);
            double rhoB = bottleneckResult.utilizationPercentages().getOrDefault("m_b", 0.0);
            double betaA = bottleneckResult.roserBottleneckPercentages().getOrDefault("m_a", 0.0);
            double betaB = bottleneckResult.roserBottleneckPercentages().getOrDefault("m_b", 0.0);

            double lambdaOut = sink.getThroughput(horizon);
            double leadTimeW = sink.getLeadTimeTracker().getMean();

            // Little's Law: L_sys = L_q_in + L_q_a + L_q_b + rho_A_frac + rho_B_frac
            double lqIn = qIn.getQueueLengthTracker().getAverage(horizon);
            double lqA = qA.getQueueLengthTracker().getAverage(horizon);
            double lqB = qB.getQueueLengthTracker().getAverage(horizon);
            double lSysEmp = lqIn + lqA + lqB + (rhoA / 100.0) + (rhoB / 100.0);
            double lLittleTeor = lambdaOut * leadTimeW;
            double epsLittle = Math.abs(lSysEmp - lLittleTeor) / lLittleTeor * 100.0;

            System.out.printf("%-13s | %9.2f | %9.2f | %10.2f | %10.2f | %10.4f | %14.4f | %14.4f%%%n",
                    policy, rhoA, rhoB, betaA, betaB, lambdaOut, leadTimeW, epsLittle);
            System.out.printf("   [Szczegoly: L_q_in=%.4f, L_q_A=%.4f, L_q_B=%.4f, L_emp=%.4f, L_Little=%.4f, Zakonczonych=%d]%n",
                    lqIn, lqA, lqB, lSysEmp, lLittleTeor, sink.getProcessedCount());
        }
    }

    @Test
    @DisplayName("Eksperyment B: Narzut trybu Trace vs Batch oraz detekcja pierwszej blokady")
    void testBatchVsTraceNFR() throws Exception {
        long seed = 42L;

        // Model trzystopniowy: M1: D(1.0s), M2: D(3.0s), M3: D(1.0s) z buforami K=3
        List<NodeDto> nodes = List.of(
                new NodeDto("src", "SOURCE", "Source", Map.of(),
                        Map.of("distribution", Map.of("type", "CONSTANT", "value", 1.0))),
                new NodeDto("q1", "QUEUE", "Q1", Map.of(),
                        Map.of("capacity", Integer.MAX_VALUE, "discipline", "FIFO")),
                new NodeDto("m1", "SERVER", "M1", Map.of(),
                        Map.of("channelCount", 1, "distribution", Map.of("type", "CONSTANT", "value", 1.0))),
                new NodeDto("q2", "QUEUE", "Q2", Map.of(),
                        Map.of("capacity", 3, "discipline", "FIFO")),
                new NodeDto("m2", "SERVER", "M2", Map.of(),
                        Map.of("channelCount", 1, "distribution", Map.of("type", "CONSTANT", "value", 3.0))),
                new NodeDto("q3", "QUEUE", "Q3", Map.of(),
                        Map.of("capacity", 3, "discipline", "FIFO")),
                new NodeDto("m3", "SERVER", "M3", Map.of(),
                        Map.of("channelCount", 1, "distribution", Map.of("type", "CONSTANT", "value", 1.0))),
                new NodeDto("snk", "SINK", "Sink", Map.of(), Map.of())
        );

        List<EdgeDto> edges = List.of(
                new EdgeDto("e1", "src", "q1", 1.0),
                new EdgeDto("e2", "q1", "m1", 1.0),
                new EdgeDto("e3", "m1", "q2", 1.0),
                new EdgeDto("e4", "q2", "m2", 1.0),
                new EdgeDto("e5", "m2", "q3", 1.0),
                new EdgeDto("e6", "q3", "m3", 1.0),
                new EdgeDto("e7", "m3", "snk", 1.0)
        );

        ProcessModelDto model = new ProcessModelDto("line-3", "3-Stage Line", nodes, edges);

        // 1. Warm-up
        for (int i = 0; i < 3; i++) {
            simulationService.runBatch(new SimulationRequestDto(model, 1000.0, null, seed));
            simulationService.runInteractiveTrace(new SimulationRequestDto(model, 50.0, null, seed));
        }

        // 2. Pomiar /batch (T_sim = 50 000s)
        SimulationRequestDto batchReq = new SimulationRequestDto(model, 50000.0, null, seed);
        long startBatch = System.nanoTime();
        SimulationResultDto batchRes = simulationService.runBatch(batchReq);
        long durBatchMs = (System.nanoTime() - startBatch) / 1_000_000;
        byte[] batchJson = objectMapper.writeValueAsBytes(batchRes);
        double batchJsonKb = batchJson.length / 1024.0;

        // 3. Pomiar /trace (limit 750 klatek, maxTime = 300.0s)
        SimulationRequestDto traceReq = new SimulationRequestDto(model, 300.0, null, seed);
        long startTrace = System.nanoTime();
        SimulationTraceResultDto traceRes = simulationService.runInteractiveTrace(traceReq);
        long durTraceMs = (System.nanoTime() - startTrace) / 1_000_000;
        byte[] traceJson = objectMapper.writeValueAsBytes(traceRes);
        double traceJsonKb = traceJson.length / 1024.0;

        // 4. Detekcja pierwszej blokady M1 (krok k i czas t_sim)
        int firstBlockedStep = -1;
        double firstBlockedTime = -1.0;
        String blockDescription = null;

        for (SimulationStepFrameDto frame : traceRes.frames()) {
            String m1State = frame.serverStates().get("m1");
            if ("BLOCKED".equals(m1State)) {
                firstBlockedStep = frame.stepIndex();
                firstBlockedTime = frame.currentTime();
                blockDescription = frame.lastEventDescription();
                break;
            }
        }

        System.out.println("=== EKSPERYMENT B: NARZUT TRYBU TRACE VS BATCH (NFR) ===");
        System.out.printf("Tryb /batch: czas = %d ms, JSON = %.2f KB, przetworzonych zdarzen = %d%n",
                durBatchMs, batchJsonKb, batchRes.totalEventsProcessed());
        System.out.printf("Tryb /trace: czas = %d ms, JSON = %.2f KB, wygenerowanych klatek = %d%n",
                durTraceMs, traceJsonKb, traceRes.frames().size());
        System.out.printf("Pierwsze przejscie M1 w stan BLOCKED: krok k = %d, t_sim = %.2f s (opis: %s)%n",
                firstBlockedStep, firstBlockedTime, blockDescription);
    }
}
