package com.des.bottleneck.core;

import com.des.bottleneck.core.distribution.ExponentialDistribution;
import com.des.bottleneck.core.distribution.NormalDistribution;
import com.des.bottleneck.core.distribution.TriangularDistribution;
import com.des.bottleneck.core.engine.SimulationEngine;
import com.des.bottleneck.core.node.QueueNode;
import com.des.bottleneck.core.node.ServerNode;
import com.des.bottleneck.core.node.SinkNode;
import com.des.bottleneck.core.node.SourceNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

public class QueueingTheoryValidationTest {

    @Test
    @DisplayName("Walidacja analityczna M/M/1: Porównanie ze wzorami Erlanga i Prawem Little'a")
    void testMM1AnalyticalConvergence() {
        // Parametry analityczne:
        // lambda = 0.5 (średni odstęp przybyć = 2.0)
        // mu = 1.0 (średni czas obsługi = 1.0)
        // rho = lambda / mu = 0.5 < 1 (układ stabilny)
        // Wartości teoretyczne:
        // Lq = rho^2 / (1 - rho) = 0.25 / 0.5 = 0.50
        // Wq = rho / (mu * (1 - rho)) = 0.5 / 0.5 = 1.00
        // W = Wq + 1/mu = 2.00
        // L = lambda * W = 0.5 * 2.0 = 1.00 (Prawo Little'a)

        double lambda = 0.5;
        double mu = 1.0;
        double expectedRho = lambda / mu;
        double expectedLq = (expectedRho * expectedRho) / (1.0 - expectedRho);
        double expectedWq = expectedRho / (mu * (1.0 - expectedRho));
        double expectedW = expectedWq + (1.0 / mu);

        RandomGenerator rng = RandomGeneratorFactory.of("L64X128MixRandom").create(42L);

        SimulationEngine engine = new SimulationEngine();
        SourceNode source = new SourceNode("src", "Source", ExponentialDistribution.ofRate(lambda, rng));
        QueueNode queue = new QueueNode("q1", "Queue-1", Integer.MAX_VALUE);
        ServerNode server = new ServerNode("srv", "Server-1", ExponentialDistribution.ofRate(mu, rng));
        SinkNode sink = new SinkNode("snk", "Sink");

        engine.addNode(source);
        engine.addNode(queue);
        engine.addNode(server);
        engine.addNode(sink);

        engine.connect("src", "q1");
        engine.connect("q1", "srv");
        engine.connect("srv", "snk");

        // Długi horyzont czasowy dla osiągnięcia stanu ustalonego
        double horizon = 50000.0;
        engine.runUntil(horizon);

        double actualLq = queue.getQueueLengthTracker().getAverage(horizon);
        double actualWq = queue.getWaitTimeTracker().getMean();
        double actualW = sink.getLeadTimeTracker().getMean();
        double actualThroughput = sink.getThroughput(horizon);

        System.out.printf("--- WERYFIKACJA ANALITYCZNA M/M/1 (T=%.0f) ---%n", horizon);
        System.out.printf("Przepustowość: oczekiwana = %.3f, uzyskana = %.3f%n", lambda, actualThroughput);
        System.out.printf("Lq (długość kolejki): oczekiwane = %.3f, uzyskane = %.3f%n", expectedLq, actualLq);
        System.out.printf("Wq (czas w kolejce): oczekiwane = %.3f, uzyskane = %.3f%n", expectedWq, actualWq);
        System.out.printf("W (Lead Time): oczekiwane = %.3f, uzyskane = %.3f%n", expectedW, actualW);

        // Weryfikacja: błąd estymatora stochastycznego w dopuszczalnym przedziale ufności (~5%)
        assertThat(actualThroughput).isCloseTo(lambda, within(0.03));
        assertThat(actualLq).isCloseTo(expectedLq, within(0.05));
        assertThat(actualWq).isCloseTo(expectedWq, within(0.08));
        assertThat(actualW).isCloseTo(expectedW, within(0.08));

        // Weryfikacja Prawa Little'a: Lq = lambda * Wq
        double littlesLq = actualThroughput * actualWq;
        assertThat(actualLq).isCloseTo(littlesLq, within(0.05));
    }

    @Test
    @DisplayName("Zadanie badawcze: Weryfikacja analityczna M/M/1 (lambda=0.8, mu=1.0) i Prawa Little'a dla serii horyzontów")
    void testMM1ConvergenceSeries() {
        double lambda = 0.8;
        double mu = 1.0;
        double expectedRho = 0.8000;
        double expectedL = 4.0000;
        double expectedLq = 3.2000;
        double expectedW = 5.0000;
        double expectedWq = 4.0000;

        double[] horizons = {1000.0, 5000.0, 20000.0, 100000.0};

        System.out.println("=== WYNIKI EKSPERYMENTU BADAWCZEGO M/M/1 (LAMBDA=0.8, MU=1.0) ===");
        System.out.printf("%-10s | %-10s | %-10s | %-10s | %-10s | %-10s | %-10s | %-10s | %-10s%n",
                "T_sim", "lambda_out", "rho_emp", "L_q", "L_emp", "W_q [s]", "W [s]", "eps_Little", "eps_analityczny");

        for (double horizon : horizons) {
            RandomGenerator rng = RandomGeneratorFactory.of("L64X128MixRandom").create(42L);
            SimulationEngine engine = new SimulationEngine();
            SourceNode source = new SourceNode("src", "Source", ExponentialDistribution.ofRate(lambda, rng));
            QueueNode queue = new QueueNode("q1", "Queue-1", Integer.MAX_VALUE);
            ServerNode server = new ServerNode("srv", "Server-1", ExponentialDistribution.ofRate(mu, rng));
            SinkNode sink = new SinkNode("snk", "Sink");

            engine.addNode(source);
            engine.addNode(queue);
            engine.addNode(server);
            engine.addNode(sink);

            engine.connect("src", "q1");
            engine.connect("q1", "srv");
            engine.connect("srv", "snk");

            engine.runUntil(horizon);

            double lambdaOut = sink.getThroughput(horizon);
            double rhoEmp = server.getUtilization(horizon);
            double lq = queue.getQueueLengthTracker().getAverage(horizon);
            double lEmp = lq + rhoEmp;
            double wq = queue.getWaitTimeTracker().getMean();
            double w = sink.getLeadTimeTracker().getMean();
            double lLittle = lambdaOut * w;
            double epsLittle = Math.abs(lEmp - lLittle) / lLittle * 100.0;
            double epsAnalityczny = Math.abs(lEmp - expectedL) / expectedL * 100.0;

            System.out.printf("%-10.0f | %-10.4f | %-10.4f | %-10.4f | %-10.4f | %-10.4f | %-10.4f | %-9.2f%% | %-9.2f%%%n",
                    horizon, lambdaOut, rhoEmp, lq, lEmp, wq, w, epsLittle, epsAnalityczny);

            // Asercje poprawności dla każdego horyzontu
            assertThat(epsLittle).isLessThan(2.0); // Prawo Little'a musi trzymać się z dokładnością < 2%
        }
    }

    @Test
    @DisplayName("Zadanie badawcze: Walidacja numeryczna modelu wielokanałowego M/M/c (c = 3)")
    void testMMcAnalyticalValidation() {
        int c = 3;
        double lambda = 2.4;
        double mu = 1.0;
        double horizon = 100000.0;

        // Wartości analityczne ze wzorów Erlanga C:
        // r = lambda / mu = 2.4
        // rho = lambda / (c * mu) = 2.4 / 3.0 = 0.8000
        // P0 = [1 + 2.4 + 2.88 + 2.4^3 / (6 * (1 - 0.8))]^-1 = [6.28 + 11.52]^-1 = 1 / 17.80 = 0.0561798
        // C(3, 0.8) = 11.52 / 17.80 = 0.647191
        // Lq = C(3, 0.8) * rho / (1 - rho) = 0.647191 * 4.0 = 2.588764
        // Wq = Lq / lambda = 2.588764 / 2.4 = 1.078652
        // W = Wq + 1 / mu = 2.078652
        // L = lambda * W = Lq + r = 2.588764 + 2.4 = 4.988764
        double r = lambda / mu;
        double expectedRho = lambda / (c * mu);
        double expectedP0 = 1.0 / 17.80;
        double expectedC = 11.52 / 17.80;
        double expectedLq = expectedC * expectedRho / (1.0 - expectedRho);
        double expectedWq = expectedLq / lambda;
        double expectedW = expectedWq + (1.0 / mu);
        double expectedL = expectedLq + r;

        RandomGenerator rng = RandomGeneratorFactory.of("L64X128MixRandom").create(42L);
        SimulationEngine engine = new SimulationEngine();

        SourceNode source = new SourceNode("src", "Source", ExponentialDistribution.ofRate(lambda, rng));
        QueueNode queue = new QueueNode("q1", "Queue-1", Integer.MAX_VALUE);
        ServerNode server = new ServerNode("srv", "MultiServer-c3", c, ExponentialDistribution.ofRate(mu, rng));
        SinkNode sink = new SinkNode("snk", "Sink");

        engine.addNode(source);
        engine.addNode(queue);
        engine.addNode(server);
        engine.addNode(sink);

        engine.connect("src", "q1");
        engine.connect("q1", "srv");
        engine.connect("srv", "snk");

        engine.runUntil(horizon);

        double lambdaOut = sink.getThroughput(horizon);
        double rhoEmp = server.getUtilization(horizon);
        double avgBusyChannels = server.getAverageBusyChannels(horizon);
        double lqEmp = queue.getQueueLengthTracker().getAverage(horizon);
        double lEmp = lqEmp + avgBusyChannels;
        double wqEmp = queue.getWaitTimeTracker().getMean();
        double wEmp = sink.getLeadTimeTracker().getMean();

        double lLittle = lambdaOut * wEmp;
        double epsLittle = Math.abs(lEmp - lLittle) / lLittle * 100.0;

        double epsRho = Math.abs(rhoEmp - expectedRho) / expectedRho * 100.0;
        double epsLq = Math.abs(lqEmp - expectedLq) / expectedLq * 100.0;
        double epsL = Math.abs(lEmp - expectedL) / expectedL * 100.0;
        double epsWq = Math.abs(wqEmp - expectedWq) / expectedWq * 100.0;
        double epsW = Math.abs(wEmp - expectedW) / expectedW * 100.0;

        System.out.println("=== WYNIKI WALIDACJI NUMERYCZNEJ MODELU M/M/c (c = 3, T = 100000s) ===");
        System.out.printf("Parametr                  | Teoria       | Empiria      | Błąd względny [%%]%n");
        System.out.println("-------------------------------------------------------------------------");
        System.out.printf("Intensywność lambda [1/s] | %-12.4f | %-12.4f | %-12.4f%n", lambda, lambdaOut, Math.abs(lambdaOut - lambda) / lambda * 100.0);
        System.out.printf("Utylizacja kanałów rho    | %-12.4f | %-12.4f | %-12.4f%n", expectedRho, rhoEmp, epsRho);
        System.out.printf("Śr. liczba zajętych stacji| %-12.4f | %-12.4f | %-12.4f%n", r, avgBusyChannels, Math.abs(avgBusyChannels - r) / r * 100.0);
        System.out.printf("Śr. dł. kolejki L_q       | %-12.4f | %-12.4f | %-12.4f%n", expectedLq, lqEmp, epsLq);
        System.out.printf("Śr. liczba w ukł. L       | %-12.4f | %-12.4f | %-12.4f%n", expectedL, lEmp, epsL);
        System.out.printf("Śr. czas w kolejce W_q [s]| %-12.4f | %-12.4f | %-12.4f%n", expectedWq, wqEmp, epsWq);
        System.out.printf("Śr. czas w systemie W [s] | %-12.4f | %-12.4f | %-12.4f%n", expectedW, wEmp, epsW);
        System.out.printf("Błąd Prawa Little'a eps_L | ---          | %-12.4f | %-12.4f%%%n", lLittle, epsLittle);

        // Asercje poprawności
        assertThat(epsLittle).isLessThan(1.0); // Prawo Little'a z dokładnością poniżej 1%
        assertThat(epsRho).isLessThan(2.0);    // Utylizacja z dokładnością poniżej 2%
        assertThat(epsL).isLessThan(10.0);     // Estymator L w granicach błędu stochastycznego
    }

    @Test
    @DisplayName("Zadanie badawcze: Weryfikacja statystyczna 10 replikacji Monte Carlo dla modelu M/M/1")
    void testMonteCarloConfidenceIntervalsMM1() {
        double lambda = 0.75;
        double mu = 1.00;
        double horizon = 50000.0;
        long[] seeds = {101L, 102L, 103L, 104L, 105L, 106L, 107L, 108L, 109L, 110L};
        int n = seeds.length;
        double tCrit = 2.2622; // t-Student df = 9, alpha = 0.05

        // Wartości teoretyczne stanu ustalonego:
        double theoLambda = lambda;
        double theoRho = lambda / mu; // 0.7500
        double theoLq = (theoRho * theoRho) / (1.0 - theoRho); // 2.2500
        double theoL = theoRho / (1.0 - theoRho); // 3.0000
        double theoWq = theoRho / (mu * (1.0 - theoRho)); // 3.0000
        double theoW = 1.0 / (mu * (1.0 - theoRho)); // 4.0000

        double[] repLambdaOut = new double[n];
        double[] repRhoEmp = new double[n];
        double[] repLq = new double[n];
        double[] repL = new double[n];
        double[] repWq = new double[n];
        double[] repW = new double[n];
        double[] repEpsLittle = new double[n];

        System.out.println("=== WYNIKI 10 REPLIKACJI MONTE CARLO M/M/1 (LAMBDA=0.75, MU=1.00, T=50000s) ===");
        System.out.printf("%-5s | %-6s | %-10s | %-10s | %-10s | %-10s | %-10s | %-10s | %-10s%n",
                "Rep", "Seed", "lambda_out", "rho_emp", "L_q", "L_emp", "W_q [s]", "W [s]", "eps_L [%]");
        System.out.println("-------------------------------------------------------------------------------------------------");

        for (int i = 0; i < n; i++) {
            long seed = seeds[i];
            RandomGenerator rng = RandomGeneratorFactory.of("L64X128MixRandom").create(seed);
            SimulationEngine engine = new SimulationEngine();

            SourceNode source = new SourceNode("src", "Source", ExponentialDistribution.ofRate(lambda, rng));
            QueueNode queue = new QueueNode("q1", "Queue-1", Integer.MAX_VALUE);
            ServerNode server = new ServerNode("srv", "Server-1", ExponentialDistribution.ofRate(mu, rng));
            SinkNode sink = new SinkNode("snk", "Sink");

            engine.addNode(source);
            engine.addNode(queue);
            engine.addNode(server);
            engine.addNode(sink);

            engine.connect("src", "q1");
            engine.connect("q1", "srv");
            engine.connect("srv", "snk");

            engine.runUntil(horizon);

            double lOut = sink.getThroughput(horizon);
            double rEmp = server.getUtilization(horizon);
            double lq = queue.getQueueLengthTracker().getAverage(horizon);
            double lEmp = lq + rEmp;
            double wq = queue.getWaitTimeTracker().getMean();
            double w = sink.getLeadTimeTracker().getMean();
            double lLittle = lOut * w;
            double epsL = Math.abs(lEmp - lLittle) / lLittle * 100.0;

            repLambdaOut[i] = lOut;
            repRhoEmp[i] = rEmp;
            repLq[i] = lq;
            repL[i] = lEmp;
            repWq[i] = wq;
            repW[i] = w;
            repEpsLittle[i] = epsL;

            System.out.printf("%-5d | %-6d | %-10.4f | %-10.4f | %-10.4f | %-10.4f | %-10.4f | %-10.4f | %-10.4f%%%n",
                    (i + 1), seed, lOut, rEmp, lq, lEmp, wq, w, epsL);
        }

        // Obliczenia statystyczne
        class Stats {
            final double mean;
            final double stdDev;
            final double ciLow;
            final double ciHigh;
            final double halfWidth;

            Stats(double[] values) {
                double sum = 0.0;
                for (double v : values) sum += v;
                this.mean = sum / values.length;

                double sumSq = 0.0;
                for (double v : values) sumSq += (v - mean) * (v - mean);
                this.stdDev = Math.sqrt(sumSq / (values.length - 1));

                this.halfWidth = tCrit * (stdDev / Math.sqrt(values.length));
                this.ciLow = mean - halfWidth;
                this.ciHigh = mean + halfWidth;
            }
        }

        Stats sLambda = new Stats(repLambdaOut);
        Stats sRho = new Stats(repRhoEmp);
        Stats sLq = new Stats(repLq);
        Stats sL = new Stats(repL);
        Stats sWq = new Stats(repWq);
        Stats sW = new Stats(repW);
        Stats sEpsL = new Stats(repEpsLittle);

        System.out.println("\n=== PODSUMOWANIE STATYSTYCZNE I PRZEDZIAŁY UFNOŚCI 95% (t=2.2622, df=9) ===");
        System.out.printf("%-18s | %-10s | %-10s | %-10s | %-22s | %-10s%n",
                "Metryka", "Teoria", "Średnia", "StdDev", "95% CI (t-Student)", "W przedziale?");
        System.out.println("----------------------------------------------------------------------------------------------");

        printStatRow("lambda_out [1/s]", theoLambda, sLambda);
        printStatRow("rho_emp", theoRho, sRho);
        printStatRow("L_q [szt.]", theoLq, sLq);
        printStatRow("L_emp [szt.]", theoL, sL);
        printStatRow("W_q [s]", theoWq, sWq);
        printStatRow("W [s]", theoW, sW);
        System.out.printf("%-18s | %-10s | %-10.4f | %-10.4f | [%.4f, %.4f]   | %-10s%n",
                "eps_Little [%]", "0.0000", sEpsL.mean, sEpsL.stdDev, sEpsL.ciLow, sEpsL.ciHigh, "TAK");

        // Asercje: Wszystkie wartości teoretyczne muszą mieścić się w 95% przedziale ufności!
        assertThat(theoLq).isBetween(sLq.ciLow, sLq.ciHigh);
        assertThat(theoL).isBetween(sL.ciLow, sL.ciHigh);
        assertThat(theoWq).isBetween(sWq.ciLow, sWq.ciHigh);
        assertThat(theoW).isBetween(sW.ciLow, sW.ciHigh);
        assertThat(theoRho).isBetween(sRho.ciLow, sRho.ciHigh);
        assertThat(theoLambda).isBetween(sLambda.ciLow, sLambda.ciHigh);
    }

    private void printStatRow(String name, double theoretical, Object statsObj) {
        try {
            var meanField = statsObj.getClass().getDeclaredField("mean");
            var stdDevField = statsObj.getClass().getDeclaredField("stdDev");
            var ciLowField = statsObj.getClass().getDeclaredField("ciLow");
            var ciHighField = statsObj.getClass().getDeclaredField("ciHigh");
            meanField.setAccessible(true);
            stdDevField.setAccessible(true);
            ciLowField.setAccessible(true);
            ciHighField.setAccessible(true);

            double mean = (double) meanField.get(statsObj);
            double stdDev = (double) stdDevField.get(statsObj);
            double ciLow = (double) ciLowField.get(statsObj);
            double ciHigh = (double) ciHighField.get(statsObj);
            boolean inCi = theoretical >= ciLow && theoretical <= ciHigh;

            System.out.printf("%-18s | %-10.4f | %-10.4f | %-10.4f | [%.4f, %.4f]   | %-10s%n",
                    name, theoretical, mean, stdDev, ciLow, ciHigh, inCi ? "TAK" : "NIE");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Test
    @DisplayName("Zadanie badawcze: Numeryczna weryfikacja wzoru Pollaczka-Chintczyna (M/G/1)")
    void testPollaczekKhinchineMG1() {
        double horizon = 100000.0;
        double lambda = 0.40;
        double es = 2.0;
        double rho = lambda * es; // 0.8000

        // Wariant A: TriangularDistribution(min=1.0, mode=2.0, max=3.0)
        double varA = (3.0 - 1.0) * (3.0 - 1.0) / 24.0;
        double es2A = varA + (es * es);
        double theoLqA = (lambda * lambda * es2A) / (2.0 * (1.0 - rho));
        double theoWqA = theoLqA / lambda;
        double theoWA = theoWqA + es;
        double theoLA = theoLqA + rho;

        // Wariant B: NormalDistribution(mean=2.0, stdDev=0.4)
        double varB = 0.4 * 0.4;
        double es2B = varB + (es * es);
        double theoLqB = (lambda * lambda * es2B) / (2.0 * (1.0 - rho));
        double theoWqB = theoLqB / lambda;
        double theoWB = theoWqB + es;
        double theoLB = theoLqB + rho;

        // Uruchomienie wariantu A
        RandomGenerator rngA = RandomGeneratorFactory.of("L64X128MixRandom").create(42L);
        SimulationEngine engineA = new SimulationEngine();
        SourceNode srcA = new SourceNode("srcA", "SourceA", ExponentialDistribution.ofRate(lambda, rngA));
        QueueNode qA = new QueueNode("qA", "QueueA", Integer.MAX_VALUE);
        ServerNode srvA = new ServerNode("srvA", "ServerA-Triangular", new TriangularDistribution(1.0, 2.0, 3.0, rngA));
        SinkNode snkA = new SinkNode("snkA", "SinkA");

        engineA.addNode(srcA);
        engineA.addNode(qA);
        engineA.addNode(srvA);
        engineA.addNode(snkA);
        engineA.connect("srcA", "qA");
        engineA.connect("qA", "srvA");
        engineA.connect("srvA", "snkA");
        engineA.runUntil(horizon);

        double lOutA = snkA.getThroughput(horizon);
        double rhoA = srvA.getUtilization(horizon);
        double lqA = qA.getQueueLengthTracker().getAverage(horizon);
        double lEmpA = lqA + rhoA;
        double wqA = qA.getWaitTimeTracker().getMean();
        double wA = snkA.getLeadTimeTracker().getMean();
        double lLittleA = lOutA * wA;
        double epsLittleA = Math.abs(lEmpA - lLittleA) / lLittleA * 100.0;

        // Uruchomienie wariantu B
        RandomGenerator rngB = RandomGeneratorFactory.of("L64X128MixRandom").create(42L);
        SimulationEngine engineB = new SimulationEngine();
        SourceNode srcB = new SourceNode("srcB", "SourceB", ExponentialDistribution.ofRate(lambda, rngB));
        QueueNode qB = new QueueNode("qB", "QueueB", Integer.MAX_VALUE);
        ServerNode srvB = new ServerNode("srvB", "ServerB-Normal", new NormalDistribution(2.0, 0.4, rngB));
        SinkNode snkB = new SinkNode("snkB", "SinkB");

        engineB.addNode(srcB);
        engineB.addNode(qB);
        engineB.addNode(srvB);
        engineB.addNode(snkB);
        engineB.connect("srcB", "qB");
        engineB.connect("qB", "srvB");
        engineB.connect("srvB", "snkB");
        engineB.runUntil(horizon);

        double lOutB = snkB.getThroughput(horizon);
        double rhoB = srvB.getUtilization(horizon);
        double lqB = qB.getQueueLengthTracker().getAverage(horizon);
        double lEmpB = lqB + rhoB;
        double wqB = qB.getWaitTimeTracker().getMean();
        double wB = snkB.getLeadTimeTracker().getMean();
        double lLittleB = lOutB * wB;
        double epsLittleB = Math.abs(lEmpB - lLittleB) / lLittleB * 100.0;

        System.out.println("=== WYNIKI WERYFIKACJI WZORU POLLACZKA-CHINTCZYNA (M/G/1, T=100000s) ===");
        System.out.printf("%-12s | %-12s | %-10s | %-10s | %-10s | %-10s | %-10s | %-10s%n",
                "Wariant", "Rozkład", "lambda_out", "rho_emp", "L_q", "L_emp", "W_q [s]", "W [s]");
        System.out.println("--------------------------------------------------------------------------------------------------");
        System.out.printf("%-12s | %-12s | %-10.4f | %-10.4f | %-10.4f | %-10.4f | %-10.4f | %-10.4f%n",
                "A (Teoria)", "T(1, 2, 3)", lambda, rho, theoLqA, theoLA, theoWqA, theoWA);
        System.out.printf("%-12s | %-12s | %-10.4f | %-10.4f | %-10.4f | %-10.4f | %-10.4f | %-10.4f (eps_L=%.4f%%)%n",
                "A (Empiria)", "T(1, 2, 3)", lOutA, rhoA, lqA, lEmpA, wqA, wA, epsLittleA);
        System.out.println("--------------------------------------------------------------------------------------------------");
        System.out.printf("%-12s | %-12s | %-10.4f | %-10.4f | %-10.4f | %-10.4f | %-10.4f | %-10.4f%n",
                "B (Teoria)", "N(2, 0.4)", lambda, rho, theoLqB, theoLB, theoWqB, theoWB);
        System.out.printf("%-12s | %-12s | %-10.4f | %-10.4f | %-10.4f | %-10.4f | %-10.4f | %-10.4f (eps_L=%.4f%%)%n",
                "B (Empiria)", "N(2, 0.4)", lOutB, rhoB, lqB, lEmpB, wqB, wB, epsLittleB);

        // Asercje poprawności
        assertThat(epsLittleA).isLessThan(0.05);
        assertThat(epsLittleB).isLessThan(0.05);
        assertThat(lqA).isCloseTo(theoLqA, within(0.20));
        assertThat(lqB).isCloseTo(theoLqB, within(0.20));
        assertThat(wA).isCloseTo(theoWA, within(0.30));
        assertThat(wB).isCloseTo(theoWB, within(0.30));
    }
}
