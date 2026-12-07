package com.des.bottleneck.service;

import com.des.bottleneck.core.distribution.*;
import com.des.bottleneck.core.engine.SimulationEngine;
import com.des.bottleneck.core.model.QueueDiscipline;
import com.des.bottleneck.core.model.RoutingPolicy;
import com.des.bottleneck.core.node.*;
import com.des.bottleneck.dto.EdgeDto;
import com.des.bottleneck.dto.NodeDto;
import com.des.bottleneck.dto.ProcessModelDto;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

@Component
public class ProcessModelCompiler {

    public SimulationEngine compile(ProcessModelDto model, Long seed) {
        validate(model);

        RandomGenerator random = (seed != null)
                ? RandomGeneratorFactory.of("L64X128MixRandom").create(seed)
                : RandomGeneratorFactory.getDefault().create();

        SimulationEngine engine = new SimulationEngine();

        // 1. Create Nodes
        for (NodeDto nodeDto : model.nodes()) {
            Node node = createNode(nodeDto, random);
            engine.addNode(node);
        }

        // 2. Connect Edges
        if (model.edges() != null) {
            for (EdgeDto edge : model.edges()) {
                double prob = (edge.probability() != null && edge.probability() > 0.0) ? edge.probability() : 1.0;
                engine.connect(edge.source(), edge.target(), prob);
            }
        }

        return engine;
    }

    private Node createNode(NodeDto dto, RandomGenerator random) {
        String type = dto.type().toUpperCase();
        String id = dto.id();
        String name = dto.name() != null ? dto.name() : id;
        Map<String, Object> params = dto.parameters() != null ? dto.parameters() : Map.of();

        return switch (type) {
            case "SOURCE" -> {
                Distribution dist = parseDistribution(params.get("distribution"), random, new ExponentialDistribution(2.0, random));
                int maxEnt = parseInt(params.get("maxEntities"), -1);
                yield new SourceNode(id, name, dist, maxEnt);
            }
            case "QUEUE" -> {
                int capacity = parseInt(params.get("capacity"), Integer.MAX_VALUE);
                String discStr = String.valueOf(params.getOrDefault("discipline", "FIFO"));
                QueueDiscipline discipline = "LIFO".equalsIgnoreCase(discStr) ? QueueDiscipline.LIFO : QueueDiscipline.FIFO;
                yield new QueueNode(id, name, capacity, discipline);
            }
            case "SERVER" -> {
                int channels = parseInt(params.get("channelCount"), 1);
                Distribution dist = parseDistribution(params.get("distribution"), random, new ExponentialDistribution(1.5, random));
                yield new ServerNode(id, name, channels, dist);
            }
            case "ROUTER" -> {
                String polStr = String.valueOf(params.getOrDefault("policy", "PROBABILISTIC"));
                RoutingPolicy policy = switch (polStr.toUpperCase()) {
                    case "SHORTEST_QUEUE" -> RoutingPolicy.SHORTEST_QUEUE;
                    case "ROUND_ROBIN" -> RoutingPolicy.ROUND_ROBIN;
                    default -> RoutingPolicy.PROBABILISTIC;
                };
                yield new RouterNode(id, name, policy, random);
            }
            case "SINK" -> new SinkNode(id, name);
            default -> throw new IllegalArgumentException("Unknown node type: " + type);
        };
    }

    @SuppressWarnings("unchecked")
    private Distribution parseDistribution(Object distObj, RandomGenerator random, Distribution defaultDist) {
        if (!(distObj instanceof Map<?, ?> rawMap)) {
            return defaultDist;
        }
        Map<String, Object> map = new HashMap<>();
        for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
            if (entry.getKey() != null) {
                map.put(String.valueOf(entry.getKey()), entry.getValue());
            }
        }

        String typeStr = String.valueOf(map.getOrDefault("type", "EXPONENTIAL")).toUpperCase();
        return switch (typeStr) {
            case "CONSTANT" -> {
                Object rawVal = map.containsKey("value") && map.get("value") != null ? map.get("value") : map.get("mean");
                double val = parseDouble(rawVal, 1.0);
                yield new ConstantDistribution(val);
            }
            case "EXPONENTIAL" -> {
                Object rawRate = map.get("rate") != null ? map.get("rate") : map.get("lambda");
                if (rawRate != null) {
                    double rate = parseDouble(rawRate, 0.5);
                    yield ExponentialDistribution.ofRate(rate, random);
                }
                double mean = parseDouble(map.get("mean"), 2.0);
                yield new ExponentialDistribution(mean, random);
            }
            case "ERLANG" -> {
                Object rawShape = map.containsKey("shape") && map.get("shape") != null ? map.get("shape") : map.get("k");
                int shape = parseInt(rawShape, 2);
                double mean = parseDouble(map.get("mean"), 2.0);
                yield new ErlangDistribution(shape, mean, random);
            }
            case "NORMAL" -> {
                double mean = parseDouble(map.get("mean"), 2.0);
                double std = parseDouble(map.get("stdDev"), 0.5);
                yield new NormalDistribution(mean, std, random);
            }
            case "TRIANGULAR" -> {
                double min = parseDouble(map.get("min"), 1.0);
                double mode = parseDouble(map.get("mode"), 2.0);
                double max = parseDouble(map.get("max"), 3.0);
                yield new TriangularDistribution(min, mode, max, random);
            }
            case "UNIFORM" -> {
                double min = parseDouble(map.get("min"), 1.0);
                double max = parseDouble(map.get("max"), 3.0);
                yield new UniformDistribution(min, max, random);
            }
            default -> defaultDist;
        };
    }

    public List<String> validate(ProcessModelDto model) {
        List<String> errors = new ArrayList<>();
        if (model == null) {
            errors.add("Model configuration is null");
            return errors;
        }
        if (model.nodes() == null || model.nodes().isEmpty()) {
            errors.add("Model must contain at least one node");
            return errors;
        }

        boolean hasSource = false;
        boolean hasSink = false;
        Set<String> nodeIds = new HashSet<>();

        for (NodeDto node : model.nodes()) {
            if (node.id() == null || node.id().isBlank()) {
                errors.add("Node ID cannot be empty");
            } else if (!nodeIds.add(node.id())) {
                errors.add("Duplicate node ID: " + node.id());
            }

            String type = node.type() != null ? node.type().toUpperCase() : "";
            if ("SOURCE".equals(type)) hasSource = true;
            if ("SINK".equals(type)) hasSink = true;
        }

        if (!hasSource) errors.add("Model must contain at least one SOURCE node");
        if (!hasSink) errors.add("Model must contain at least one SINK node");

        if (model.edges() != null) {
            for (EdgeDto edge : model.edges()) {
                if (!nodeIds.contains(edge.source())) {
                    errors.add(String.format("Edge references non-existent source node: '%s'", edge.source()));
                }
                if (!nodeIds.contains(edge.target())) {
                    errors.add(String.format("Edge references non-existent target node: '%s'", edge.target()));
                }
            }
        }

        return errors;
    }

    private int parseInt(Object val, int def) {
        if (val == null) return def;
        try {
            return Integer.parseInt(String.valueOf(val).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private double parseDouble(Object val, double def) {
        if (val == null) return def;
        try {
            return Double.parseDouble(String.valueOf(val).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
