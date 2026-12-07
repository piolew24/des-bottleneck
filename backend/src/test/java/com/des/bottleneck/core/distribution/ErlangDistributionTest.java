package com.des.bottleneck.core.distribution;

import com.des.bottleneck.dto.EdgeDto;
import com.des.bottleneck.dto.NodeDto;
import com.des.bottleneck.dto.ProcessModelDto;
import com.des.bottleneck.dto.SimulationRequestDto;
import com.des.bottleneck.dto.SimulationResultDto;
import com.des.bottleneck.service.ProcessModelCompiler;
import com.des.bottleneck.service.SimulationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class ErlangDistributionTest {

    private static RandomGenerator seededRng(long seed) {
        return RandomGeneratorFactory.of("L64X128MixRandom").create(seed);
    }

    @Test
    @DisplayName("Walidacja parametrów wejściowych k >= 1, T > 0 oraz niepustego generatora")
    void testParameterValidation() {
        RandomGenerator rng = seededRng(42L);

        assertThatThrownBy(() -> new ErlangDistribution(0, 2.0, rng))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ErlangDistribution(-3, 2.0, rng))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ErlangDistribution(2, 0.0, rng))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ErlangDistribution(2, -1.5, rng))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ErlangDistribution(2, Double.NaN, rng))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ErlangDistribution(2, Double.POSITIVE_INFINITY, rng))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ErlangDistribution(2, 2.0, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Determinizm ziarna PRNG: identyczne ziarno daje identyczną sekwencję próbek")
    void testSeedDeterminism() {
        ErlangDistribution d1 = new ErlangDistribution(4, 2.5, seededRng(12345L));
        ErlangDistribution d2 = new ErlangDistribution(4, 2.5, seededRng(12345L));

        assertThat(d1.getType()).isEqualTo(DistributionType.ERLANG);
        assertThat(d1.getShape()).isEqualTo(4);
        assertThat(d1.getMean()).isEqualTo(2.5);
        assertThat(d1.getPhaseRate()).isCloseTo(4.0 / 2.5, within(1e-12));

        for (int i = 0; i < 1_000; i++) {
            double s1 = d1.sample();
            double s2 = d2.sample();
            assertThat(s1).isPositive();
            assertThat(s1).isEqualTo(s2);
        }
    }

    @Test
    @DisplayName("Dla k = 1 rozkład Erlanga jest tożsamy z rozkładem wykładniczym")
    void testOrderOneEqualsExponential() {
        ErlangDistribution erlang1 = new ErlangDistribution(1, 3.2, seededRng(42L));
        ExponentialDistribution exp = new ExponentialDistribution(3.2, seededRng(42L));

        for (int i = 0; i < 1_000; i++) {
            assertThat(erlang1.sample()).isCloseTo(exp.sample(), within(1e-12));
        }
    }

    @Test
    @DisplayName("Zgodność momentów empirycznych: średnia E[X] = T oraz wariancja Var[X] = T^2 / k")
    void testEmpiricalMeanAndVariance() {
        double targetMean = 3.0;
        int samples = 100_000;

        for (int k : List.of(2, 4, 10)) {
            ErlangDistribution dist = new ErlangDistribution(k, targetMean, seededRng(42L + k));
            double sum = 0.0;
            double sumSq = 0.0;

            for (int i = 0; i < samples; i++) {
                double x = dist.sample();
                assertThat(x).isPositive();
                sum += x;
                sumSq += x * x;
            }

            double empiricalMean = sum / samples;
            double empiricalVar = (sumSq / samples) - (empiricalMean * empiricalMean);
            double expectedVar = (targetMean * targetMean) / k;

            assertThat(empiricalMean).isCloseTo(targetMean, within(0.05));
            assertThat(empiricalVar).isCloseTo(expectedVar, within(expectedVar * 0.05));
        }
    }

    @Test
    @DisplayName("Kompilacja i wykonanie modelu z rozkładem ERLANG przez ProcessModelCompiler")
    void testCompilerSupportsErlangDistribution() {
        ProcessModelCompiler compiler = new ProcessModelCompiler();
        SimulationService service = new SimulationService(compiler);

        List<NodeDto> nodes = List.of(
                new NodeDto("src-1", "SOURCE", "Źródło", Map.of(),
                        Map.of("distribution", Map.of("type", "ERLANG", "shape", 2, "mean", 2.0))),
                new NodeDto("q-1", "QUEUE", "Bufor", Map.of(),
                        Map.of("capacity", 100, "discipline", "FIFO")),
                new NodeDto("srv-1", "SERVER", "Stanowisko", Map.of(),
                        Map.of("channelCount", 1, "distribution", Map.of("type", "ERLANG", "k", 4, "mean", 1.0))),
                new NodeDto("snk-1", "SINK", "Ujście", Map.of(), Map.of())
        );

        List<EdgeDto> edges = List.of(
                new EdgeDto("e1", "src-1", "q-1", 1.0),
                new EdgeDto("e2", "q-1", "srv-1", 1.0),
                new EdgeDto("e3", "srv-1", "snk-1", 1.0)
        );

        ProcessModelDto model = new ProcessModelDto("erlang-test", "Erlang Test", nodes, edges);
        SimulationResultDto result = service.runBatch(new SimulationRequestDto(model, 10_000.0, null, 42L));

        assertThat(result.success()).isTrue();
        assertThat(result.totalCompletedEntities()).isGreaterThan(4_500);
        assertThat(result.throughput()).isCloseTo(0.5, within(0.03));
    }
}
