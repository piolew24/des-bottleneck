package com.des.bottleneck.core;

import com.des.bottleneck.core.distribution.ConstantDistribution;
import com.des.bottleneck.core.distribution.ExponentialDistribution;
import com.des.bottleneck.core.engine.*;
import com.des.bottleneck.core.node.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

import static org.assertj.core.api.Assertions.assertThat;

public class FelBenchmarkTest {

    private static final int BENCHMARK_EVENTS = 200_000;

    @Test
    @DisplayName("Benchmark wydajnościowy FEL: Kopiec binarny O(log n) vs Lista liniowa O(n) oraz NFR-1.2")
    void testFelBenchmarkAndMemoryOverhead() throws InterruptedException {
        // Faza 0: JVM Warm-up (rozgrzewka kompilatora JIT C2)
        runWarmUp();

        // Część A: Skalowalność struktury danych FEL dla N in {100, 1000, 5000, 10000}
        int[] trackCounts = {100, 1000, 5000, 10000};

        System.out.println("=== CZĘŚĆ A: BENCHMARK WYDAJNOŚCIOWY STRUKTURY FEL (200 000 ZDARZEŃ NA WARIANT) ===");
        System.out.printf("%-7s | %-15s | %-15s | %-15s | %-15s | %-12s%n",
                "N", "Czas Kopiec [ms]", "Wyd. Kopiec [z/s]", "Czas Lista [ms]", "Wyd. Lista [z/s]", "Przyspieszenie");
        System.out.println("--------------------------------------------------------------------------------------------------");

        for (int n : trackCounts) {
            // 1. Pomiar dla domyślnego kopca binarnego PriorityQueue: O(log n)
            long tStartHeap = System.nanoTime();
            long eventsHeap = runParallelTracks(n, new FutureEventList(), BENCHMARK_EVENTS, 42L);
            long tEndHeap = System.nanoTime();
            double timeHeapMs = (tEndHeap - tStartHeap) / 1_000_000.0;
            double throughputHeap = eventsHeap / (timeHeapMs / 1000.0);

            // 2. Pomiar dla referencyjnej posortowanej listy liniowej: O(n)
            long tStartLinear = System.nanoTime();
            long eventsLinear = runParallelTracks(n, new LinearListFutureEventList(), BENCHMARK_EVENTS, 42L);
            long tEndLinear = System.nanoTime();
            double timeLinearMs = (tEndLinear - tStartLinear) / 1_000_000.0;
            double throughputLinear = eventsLinear / (timeLinearMs / 1000.0);

            double speedup = timeLinearMs / Math.max(1.0, timeHeapMs);

            System.out.printf("%-7d | %-15.2f | %-15.0f | %-15.2f | %-15.0f | %-11.2fx%n",
                    n, timeHeapMs, throughputHeap, timeLinearMs, throughputLinear, speedup);

            // Asercja: Kopiec binarny musi być szybszy od listy liniowej dla N >= 1000
            if (n >= 1000) {
                assertThat(timeHeapMs).isLessThan(timeLinearMs);
            }
        }

        // Część B: Narzut pamięciowy sterty JVM (weryfikacja NFR-1.2: limit <= 50 MB)
        System.out.println("\n=== CZĘŚĆ B: WERYFIKACJA WYMAGANIA NFR-1.2 (NARZUT PAMIĘCI DLA 50 WĘZŁÓW I 10 000 ZDARZEŃ W FEL) ===");

        // Wymuszenie GC przed pomiarem bazy
        System.gc();
        Thread.sleep(150);
        System.gc();
        Runtime rt = Runtime.getRuntime();
        long memBeforeBytes = rt.totalMemory() - rt.freeMemory();

        // Tworzenie sieci 50 węzłów: 1 Source, 24 Queue (K=500), 24 Server (Exp mu=1.0), 1 Sink
        SimulationEngine memEngine = new SimulationEngine();
        RandomGenerator rng = RandomGeneratorFactory.of("L64X128MixRandom").create(42L);

        SourceNode src = new SourceNode("src", "MainSource", new ExponentialDistribution(0.1, rng));
        memEngine.addNode(src);

        QueueNode[] queues = new QueueNode[24];
        ServerNode[] servers = new ServerNode[24];

        for (int i = 0; i < 24; i++) {
            queues[i] = new QueueNode("q" + i, "Queue-" + i, 500);
            servers[i] = new ServerNode("srv" + i, "Server-" + i, 1, new ExponentialDistribution(1.0, rng));
            memEngine.addNode(queues[i]);
            memEngine.addNode(servers[i]);
        }
        SinkNode sink = new SinkNode("snk", "FinalSink");
        memEngine.addNode(sink);

        // Połączenie kaskadowe 24 stopni
        memEngine.connect("src", "q0");
        memEngine.connect("q0", "srv0");
        for (int i = 0; i < 23; i++) {
            memEngine.connect("srv" + i, "q" + (i + 1));
            memEngine.connect("q" + (i + 1), "srv" + (i + 1));
        }
        memEngine.connect("srv23", "snk");

        // Obciążenie FEL do ok. 10 000 przyszłych zdarzeń
        int targetFelEvents = 10_000;
        for (int e = 0; e < targetFelEvents; e++) {
            double eventTime = 10.0 + rng.nextDouble() * 5000.0;
            memEngine.scheduleEvent(new ArrivalEvent(eventTime, src));
        }

        // Pomiar pamięci po zaalokowaniu modelu i 10 000 zdarzeń
        long memAfterBytes = rt.totalMemory() - rt.freeMemory();
        double memUsedMB = Math.max(0.0, (memAfterBytes - memBeforeBytes) / (1024.0 * 1024.0));

        System.out.printf("Liczba węzłów w sieci: %d%n", memEngine.getNodes().size());
        System.out.printf("Liczba zdarzeń zakolejkowanych w FEL: %d%n", memEngine.getEventList().size());
        System.out.printf("Przyrost zajętości sterty JVM: %.2f MB (Limit NFR-1.2: <= 50.00 MB)%n", memUsedMB);

        assertThat(memEngine.getNodes().size()).isEqualTo(50);
        assertThat(memEngine.getEventList().size()).isGreaterThanOrEqualTo(10_000);
        assertThat(memUsedMB).isLessThanOrEqualTo(50.0);
        System.out.println("Status NFR-1.2: SPEŁNIONE.");
    }

    private void runWarmUp() {
        RandomGenerator rng = RandomGeneratorFactory.of("L64X128MixRandom").create(1L);
        SimulationEngine warmUpEngine = new SimulationEngine();
        SourceNode s = new SourceNode("ws", "WarmSource", new ConstantDistribution(1.0));
        ServerNode srv = new ServerNode("wsrv", "WarmServer", new ConstantDistribution(0.8));
        SinkNode snk = new SinkNode("wsnk", "WarmSink");
        warmUpEngine.addNode(s);
        warmUpEngine.addNode(srv);
        warmUpEngine.addNode(snk);
        warmUpEngine.connect("ws", "wsrv");
        warmUpEngine.connect("wsrv", "wsnk");

        warmUpEngine.initialize();
        while (warmUpEngine.getEventsProcessed() < 50_000) {
            warmUpEngine.step();
        }
    }

    private long runParallelTracks(int n, FutureEventList eventList, int targetEvents, long seed) {
        RandomGenerator rng = RandomGeneratorFactory.of("L64X128MixRandom").create(seed);
        SimulationEngine engine = new SimulationEngine(eventList);

        for (int i = 0; i < n; i++) {
            String srcId = "src_" + i;
            String srvId = "srv_" + i;
            String snkId = "snk_" + i;

            SourceNode src = new SourceNode(srcId, "Src" + i, ExponentialDistribution.ofRate(1.0, rng));
            ServerNode srv = new ServerNode(srvId, "Srv" + i, 1, ExponentialDistribution.ofRate(1.2, rng));
            SinkNode snk = new SinkNode(snkId, "Snk" + i);

            engine.addNode(src);
            engine.addNode(srv);
            engine.addNode(snk);

            engine.connect(srcId, srvId);
            engine.connect(srvId, snkId);
        }

        engine.initialize();

        while (engine.getEventsProcessed() < targetEvents && engine.step()) {
            // Processing events
        }

        return engine.getEventsProcessed();
    }
}
