package com.des.bottleneck.controller;

import com.des.bottleneck.dto.*;
import com.des.bottleneck.service.SimulationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/simulation")
@CrossOrigin(origins = "*")
public class SimulationController {

    private final SimulationService simulationService;

    public SimulationController(SimulationService simulationService) {
        this.simulationService = simulationService;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", ex.getMessage() != null ? ex.getMessage() : "Nieprawidłowe parametry modelu"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleUnexpectedError(Exception ex) {
        String detail = ex.getClass().getSimpleName() + (ex.getMessage() != null ? ": " + ex.getMessage() : "");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("message", detail));
    }

    @PostMapping("/batch")
    public ResponseEntity<SimulationResultDto> runBatch(@RequestBody SimulationRequestDto request) {
        SimulationResultDto result = simulationService.runBatch(request);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/trace")
    public ResponseEntity<SimulationTraceResultDto> runTrace(@RequestBody SimulationRequestDto request) {
        SimulationTraceResultDto result = simulationService.runInteractiveTrace(request);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/validate")
    public ResponseEntity<Map<String, Object>> validateModel(@RequestBody ProcessModelDto model) {
        List<String> errors = simulationService.validateModel(model);
        return ResponseEntity.ok(Map.of(
                "valid", errors.isEmpty(),
                "errors", errors
        ));
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> healthCheck() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "engine", "DES Java 21 Core",
                "bottleneckMethod", "Roser Active Period Method"
        ));
    }
}
