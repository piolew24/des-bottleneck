package com.des.bottleneck.core;

import com.des.bottleneck.core.bottleneck.BottleneckAnalysisResult;
import com.des.bottleneck.core.distribution.ConstantDistribution;
import com.des.bottleneck.core.distribution.NormalDistribution;
import com.des.bottleneck.core.distribution.TriangularDistribution;
import com.des.bottleneck.core.engine.SimulationEngine;
import com.des.bottleneck.core.node.QueueNode;
import com.des.bottleneck.core.node.ServerNode;
import com.des.bottleneck.core.node.SinkNode;
import com.des.bottleneck.core.node.SourceNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class RoserBottleneckAnalyzerTest {

    @Test
    @DisplayName("Detekcja wąskiego gardła: Linia produkcyjna z buforami i blokowaniem BAS")
    void testThreeStationLineBottleneckDetection() {
        // Linia produkcyjna:
        // Source -> Q1 -> M1 (czas=1.0) -> Q2 (pojemność=3) -> M2 (czas=3.0, WĄSKIE GARDŁO) -> Q3 -> M3 (czas=1.0) -> Sink
        // Oczekujemy:
        // 1. M2 będzie głównym wąskim gardłem (najwyższy wskaźnik Rosera).
        // 2. M1 będzie zablokowana przez znaczną część czasu (bufor Q2 szybko się napełnia).
        // 3. M3 będzie głodzona (starved) przez większość czasu (M2 nie nadąża dostarczać detali).

        SimulationEngine engine = new SimulationEngine();

        SourceNode src = new SourceNode("src", "Source", new ConstantDistribution(1.2));
        QueueNode q1 = new QueueNode("q1", "Queue-1", Integer.MAX_VALUE);
        ServerNode m1 = new ServerNode("m1", "Station-1", new ConstantDistribution(1.0));
        QueueNode q2 = new QueueNode("q2", "Buffer-M1-M2", 3);
        ServerNode m2 = new ServerNode("m2", "Station-2-Bottleneck", new ConstantDistribution(3.0));
        QueueNode q3 = new QueueNode("q3", "Buffer-M2-M3", 3);
        ServerNode m3 = new ServerNode("m3", "Station-3", new ConstantDistribution(1.0));
        SinkNode sink = new SinkNode("sink", "Exit");

        engine.addNode(src);
        engine.addNode(q1);
        engine.addNode(m1);
        engine.addNode(q2);
        engine.addNode(m2);
        engine.addNode(q3);
        engine.addNode(m3);
        engine.addNode(sink);

        engine.connect("src", "q1");
        engine.connect("q1", "m1");
        engine.connect("m1", "q2");
        engine.connect("q2", "m2");
        engine.connect("m2", "q3");
        engine.connect("q3", "m3");
        engine.connect("m3", "sink");

        double horizon = 5000.0;
        engine.runUntil(horizon);

        BottleneckAnalysisResult report = engine.analyzeBottlenecks();

        System.out.println("--- RAPORT DETEKCJI WĄSKICH GARDEŁ ROSERA ---");
        System.out.println(report.analysisSummary());
        System.out.println("Indeksy Rosera: " + report.roserBottleneckPercentages());
        System.out.println("Utylizacja: " + report.utilizationPercentages());
        System.out.println("Zablokowanie (Blocked): " + report.blockedPercentages());
        System.out.println("Głodzenie (Starved): " + report.starvedPercentages());

        // Asercje poprawności detekcji
        assertThat(report.primaryBottleneckNodeId()).isEqualTo("m2");
        assertThat(report.primaryBottleneckPercentage()).isGreaterThan(60.0);

        // M1 powinna mieć znaczący czas blokowania (> 30%)
        assertThat(report.blockedPercentages().get("m1")).isGreaterThan(30.0);

        // M3 powinna mieć wysoki czas głodzenia (> 40%)
        assertThat(report.starvedPercentages().get("m3")).isGreaterThan(40.0);
    }

    @Test
    @DisplayName("Zadanie badawcze: Wpływ pojemności bufora K in {0, 1, 3, 5, 10, 20} na blokady BAS i głodzenie")
    void testBASBufferCapacityStudy() {
        int[] bufferCapacities = {0, 1, 3, 5, 10, 20};
        double horizon = 50000.0;

        System.out.println("=== WYNIKI BADANIA WPŁYWU POJEMNOŚCI BUFORA NA BLOKOWANIE BAS (T=50000s) ===");
        System.out.printf("%-5s | %-12s | %-12s | %-12s | %-12s | %-14s | %-12s | %-12s%n",
                "K", "M1 Praca [%]", "M1 BAS [%]", "M2 Praca [%]", "M3 Głód [%]", "Throughput [szt/h]", "LeadTime [s]", "Wąskie Gardło");

        for (int k : bufferCapacities) {
            java.util.random.RandomGenerator rng = java.util.random.RandomGeneratorFactory.of("L64X128MixRandom").create(42L);
            SimulationEngine engine = new SimulationEngine();

            // Saturated input supply for M1 on demand
            SourceNode src = new SourceNode("src", "Source");

            ServerNode m1 = new ServerNode("m1", "Station-1", new ConstantDistribution(10.0));
            ServerNode m2 = new ServerNode("m2", "Station-2-Bottleneck", new com.des.bottleneck.core.distribution.NormalDistribution(12.0, 2.0, rng));
            ServerNode m3 = new ServerNode("m3", "Station-3", new ConstantDistribution(8.0));
            SinkNode sink = new SinkNode("sink", "Exit");

            engine.addNode(src);
            engine.addNode(m1);
            engine.addNode(m2);
            engine.addNode(m3);
            engine.addNode(sink);

            engine.connect("src", "m1");

            if (k == 0) {
                // Zero-buffer direct machine-to-machine coupling
                engine.connect("m1", "m2");
                engine.connect("m2", "m3");
            } else {
                QueueNode q1 = new QueueNode("q1", "Buffer-M1-M2", k);
                QueueNode q2 = new QueueNode("q2", "Buffer-M2-M3", k);
                engine.addNode(q1);
                engine.addNode(q2);

                engine.connect("m1", "q1");
                engine.connect("q1", "m2");
                engine.connect("m2", "q2");
                engine.connect("q2", "m3");
            }
            engine.connect("m3", "sink");

            engine.runUntil(horizon);

            BottleneckAnalysisResult report = engine.analyzeBottlenecks();
            double m1Proc = report.utilizationPercentages().getOrDefault("m1", 0.0);
            double m1Blocked = report.blockedPercentages().getOrDefault("m1", 0.0);
            double m2Proc = report.utilizationPercentages().getOrDefault("m2", 0.0);
            double m3Starved = report.starvedPercentages().getOrDefault("m3", 0.0);

            double throughputPerHour = sink.getThroughput(horizon) * 3600.0;
            double avgLeadTime = sink.getLeadTimeTracker().getMean();

            System.out.printf("%-5d | %-12.2f | %-12.2f | %-12.2f | %-12.2f | %-18.2f | %-12.2f | %-12s%n",
                    k, m1Proc, m1Blocked, m2Proc, m3Starved, throughputPerHour, avgLeadTime, report.primaryBottleneckNodeId());
            System.out.println("   -> Roser: " + report.roserBottleneckPercentages());
            System.out.println("   -> Processing: " + report.utilizationPercentages());
            System.out.println("   -> Blocked: " + report.blockedPercentages());
            System.out.println("   -> Starved: " + report.starvedPercentages());
        }
    }

    @Test
    @DisplayName("Zadanie badawcze: Weryfikacja detekcji przesuwających się wąskich gardeł metodą Rosera")
    void testShiftingBottleneckDetection() {
        double horizon = 50000.0;
        java.util.random.RandomGenerator rng = java.util.random.RandomGeneratorFactory.of("L64X128MixRandom").create(42L);

        SimulationEngine engine = new SimulationEngine();

        // Source -> Q_in(inf) -> M1 -> Q1(K=4) -> M2 -> Q2(K=4) -> M3 -> Sink
        SourceNode src = new SourceNode("src", "Source", new ConstantDistribution(4.0));
        QueueNode qIn = new QueueNode("q_in", "RawBuffer", Integer.MAX_VALUE);
        ServerNode m1 = new ServerNode("m1", "Station-1-Normal", new NormalDistribution(10.0, 3.5, rng));
        QueueNode q1 = new QueueNode("q1", "Buffer-1", 4);
        ServerNode m2 = new ServerNode("m2", "Station-2-Triangular", new TriangularDistribution(5.0, 10.0, 15.0, rng));
        QueueNode q2 = new QueueNode("q2", "Buffer-2", 4);
        ServerNode m3 = new ServerNode("m3", "Station-3-Fast", new ConstantDistribution(7.0));
        SinkNode sink = new SinkNode("sink", "Exit");

        engine.addNode(src);
        engine.addNode(qIn);
        engine.addNode(m1);
        engine.addNode(q1);
        engine.addNode(m2);
        engine.addNode(q2);
        engine.addNode(m3);
        engine.addNode(sink);

        engine.connect("src", "q_in");
        engine.connect("q_in", "m1");
        engine.connect("m1", "q1");
        engine.connect("q1", "m2");
        engine.connect("m2", "q2");
        engine.connect("q2", "m3");
        engine.connect("m3", "sink");

        engine.runUntil(horizon);

        double[][] windows = {
                {0.0, 50000.0},
                {0.0, 10000.0},
                {10000.0, 20000.0},
                {20000.0, 30000.0},
                {30000.0, 40000.0},
                {40000.0, 50000.0}
        };

        System.out.println("=== WYNIKI BADANIA PRZESUWAJĄCYCH SIĘ WĄSKICH GARDEŁ (SHIFTING BOTTLENECKS) ===");
        System.out.printf("%-15s | %-12s | %-12s | %-12s | %-12s | %-12s | %-12s | %-14s%n",
                "Okno [s]", "Roser M1 [%]", "Roser M2 [%]", "Roser M3 [%]", "Praca M1 [%]", "Praca M2 [%]", "Praca M3 [%]", "Wąskie gardło");

        for (double[] win : windows) {
            double wStart = win[0];
            double wEnd = win[1];
            BottleneckAnalysisResult res = engine.analyzeBottlenecks(wStart, wEnd);

            String windowName = String.format("[%.0f, %.0f]", wStart, wEnd);
            double r1 = res.roserBottleneckPercentages().getOrDefault("m1", 0.0);
            double r2 = res.roserBottleneckPercentages().getOrDefault("m2", 0.0);
            double r3 = res.roserBottleneckPercentages().getOrDefault("m3", 0.0);

            double u1 = res.utilizationPercentages().getOrDefault("m1", 0.0);
            double u2 = res.utilizationPercentages().getOrDefault("m2", 0.0);
            double u3 = res.utilizationPercentages().getOrDefault("m3", 0.0);

            double b1 = res.blockedPercentages().getOrDefault("m1", 0.0);
            double b2 = res.blockedPercentages().getOrDefault("m2", 0.0);
            double b3 = res.blockedPercentages().getOrDefault("m3", 0.0);

            double s1 = res.starvedPercentages().getOrDefault("m1", 0.0);
            double s2 = res.starvedPercentages().getOrDefault("m2", 0.0);
            double s3 = res.starvedPercentages().getOrDefault("m3", 0.0);

            System.out.printf("%-15s | %-12.2f | %-12.2f | %-12.2f | %-12.2f | %-12.2f | %-12.2f | %-14s%n",
                    windowName, r1, r2, r3, u1, u2, u3, res.primaryBottleneckNodeId());
            System.out.printf("   Szczegóły -> BAS: M1=%.2f%%, M2=%.2f%%, M3=%.2f%% | Głód: M1=%.2f%%, M2=%.2f%%, M3=%.2f%%%n",
                    b1, b2, b3, s1, s2, s3);
        }
    }
}
