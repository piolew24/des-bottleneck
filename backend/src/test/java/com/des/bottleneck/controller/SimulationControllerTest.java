package com.des.bottleneck.controller;

import com.des.bottleneck.dto.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class SimulationControllerTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    @DisplayName("Test API batch z domyślnym modelem z frontendu")
    void testBatchSimulationFromFrontendPayload() {
        // Dokładnie taki model jaki wysyła frontend w DEFAULT_NODES
        List<NodeDto> nodes = List.of(
                new NodeDto("src-1", "SOURCE", "Wejście Zleceń", Map.of("x", 80.0, "y", 180.0),
                        Map.of("distribution", Map.of("type", "EXPONENTIAL", "mean", 1.5))),
                new NodeDto("q-1", "QUEUE", "Bufor M1", Map.of("x", 300.0, "y", 180.0),
                        Map.of("capacity", 10, "discipline", "FIFO")),
                new NodeDto("srv-1", "SERVER", "Obróbka M1", Map.of("x", 520.0, "y", 180.0),
                        Map.of("channelCount", 1, "distribution", Map.of("type", "CONSTANT", "value", 1.0))),
                new NodeDto("q-2", "QUEUE", "Bufor Międzyoperacyjny", Map.of("x", 750.0, "y", 180.0),
                        Map.of("capacity", 3, "discipline", "FIFO")),
                new NodeDto("srv-2", "SERVER", "Montaż M2 (Wąskie Gardło)", Map.of("x", 970.0, "y", 180.0),
                        Map.of("channelCount", 1, "distribution", Map.of("type", "CONSTANT", "value", 2.8))),
                new NodeDto("snk-1", "SINK", "Wydanie Wyrobów", Map.of("x", 1220.0, "y", 180.0),
                        Map.of())
        );

        List<EdgeDto> edges = List.of(
                new EdgeDto("e-src-q1", "src-1", "q-1", 1.0),
                new EdgeDto("e-q1-srv1", "q-1", "srv-1", 1.0),
                new EdgeDto("e-srv1-q2", "srv-1", "q-2", 1.0),
                new EdgeDto("e-q2-srv2", "q-2", "srv-2", 1.0),
                new EdgeDto("e-srv2-snk", "srv-2", "snk-1", 1.0)
        );

        ProcessModelDto model = new ProcessModelDto("test-model", "Test", nodes, edges);
        SimulationRequestDto request = new SimulationRequestDto(model, 2000.0, null, 42L);

        ResponseEntity<SimulationResultDto> response = restTemplate.postForEntity(
                "/api/simulation/batch", request, SimulationResultDto.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        SimulationResultDto result = response.getBody();
        assertThat(result).isNotNull();
        assertThat(result.success()).isTrue();
        assertThat(result.bottleneckAnalysis()).isNotNull();
        assertThat(result.bottleneckAnalysis().primaryBottleneckNodeId()).isEqualTo("srv-2");
        System.out.println("TEST API OK: " + result.bottleneckAnalysis().analysisSummary());
    }
}
