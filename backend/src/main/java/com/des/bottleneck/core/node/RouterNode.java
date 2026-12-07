package com.des.bottleneck.core.node;

import com.des.bottleneck.core.engine.SimulationEngine;
import com.des.bottleneck.core.model.Entity;
import com.des.bottleneck.core.model.RouteEdge;
import com.des.bottleneck.core.model.RoutingPolicy;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

public class RouterNode extends Node {
    private final RoutingPolicy policy;
    private final RandomGenerator random;
    private int roundRobinIndex = 0;

    public RouterNode(String id, String name, RoutingPolicy policy, RandomGenerator random) {
        super(id, name);
        this.policy = policy;
        this.random = random;
    }

    public RouterNode(String id, String name, RandomGenerator random) {
        this(id, name, RoutingPolicy.PROBABILISTIC, random);
    }

    @Override
    public void receiveEntity(Entity entity, SimulationEngine engine) {
        entity.recordVisit(getId());
        List<RouteEdge> edges = getOutgoingEdges();
        if (edges.isEmpty()) {
            return;
        }

        List<RouteEdge> availableEdges = new ArrayList<>();
        for (RouteEdge edge : edges) {
            Node target = engine.getNode(edge.getTargetNodeId());
            if (target != null && canTargetAccept(target, engine, new HashSet<>())) {
                availableEdges.add(edge);
            }
        }

        if (availableEdges.isEmpty()) {
            engine.recordActivity(
                    String.format("Router '%s': wszystkie gałęzie zajęte — odrzucono %s", getName(), entity.getId()),
                    getId(),
                    null
            );
            return;
        }

        RouteEdge selectedEdge = switch (policy) {
            case PROBABILISTIC -> selectProbabilistically(availableEdges);
            case SHORTEST_QUEUE -> selectShortestQueue(availableEdges, engine);
            case ROUND_ROBIN -> selectRoundRobin(edges, availableEdges);
        };

        if (selectedEdge != null) {
            Node target = engine.getNode(selectedEdge.getTargetNodeId());
            if (target != null) {
                engine.recordActivity(
                        String.format("Router '%s': skierowano %s -> %s", getName(), entity.getId(), target.getName()),
                        getId(),
                        selectedEdge.getId()
                );
                target.receiveEntity(entity, engine);
            }
        }
    }

    private boolean canTargetAccept(Node target, SimulationEngine engine, Set<String> visited) {
        if (target instanceof RouterNode router) {
            return router.canAccept(engine, visited);
        }
        return target.canAcceptEntity();
    }

    private RouteEdge selectProbabilistically(List<RouteEdge> edges) {
        double totalWeight = edges.stream().mapToDouble(RouteEdge::getProbability).sum();
        if (totalWeight <= 0.0) {
            return edges.get(0);
        }
        double roll = random.nextDouble() * totalWeight;
        double cumulative = 0.0;
        for (RouteEdge edge : edges) {
            cumulative += edge.getProbability();
            if (roll <= cumulative) {
                return edge;
            }
        }
        return edges.get(edges.size() - 1);
    }

    private RouteEdge selectShortestQueue(List<RouteEdge> edges, SimulationEngine engine) {
        RouteEdge bestEdge = null;
        int minQueueSize = Integer.MAX_VALUE;

        for (RouteEdge edge : edges) {
            Node target = engine.getNode(edge.getTargetNodeId());
            if (target instanceof QueueNode q) {
                int load = getEffectiveLoad(q, engine);
                if (load < minQueueSize) {
                    minQueueSize = load;
                    bestEdge = edge;
                }
            } else if (bestEdge == null) {
                bestEdge = edge;
            }
        }
        return bestEdge != null ? bestEdge : edges.get(0);
    }

    private int getEffectiveLoad(QueueNode q, SimulationEngine engine) {
        int load = q.getQueueLength();
        for (RouteEdge edge : q.getOutgoingEdges()) {
            Node target = engine.getNode(edge.getTargetNodeId());
            if (target instanceof ServerNode server && !server.hasAvailableChannel()) {
                load += 1;
            }
        }
        return load;
    }

    public boolean canAccept(SimulationEngine engine) {
        return canAccept(engine, new HashSet<>());
    }

    private boolean canAccept(SimulationEngine engine, Set<String> visited) {
        if (!visited.add(getId())) {
            return false;
        }
        List<RouteEdge> edges = getOutgoingEdges();
        if (edges.isEmpty()) {
            return false;
        }
        for (RouteEdge edge : edges) {
            Node target = engine.getNode(edge.getTargetNodeId());
            if (target != null && canTargetAccept(target, engine, visited)) {
                return true;
            }
        }
        return false;
    }

    public void notifyUpstream(SimulationEngine engine) {
        notifyUpstream(engine, new HashSet<>());
    }

    private void notifyUpstream(SimulationEngine engine, Set<String> visited) {
        if (!visited.add(getId())) {
            return;
        }
        for (RouteEdge edge : getIncomingEdges()) {
            Node upstream = engine.getNode(edge.getSourceNodeId());
            if (upstream instanceof QueueNode queueNode) {
                queueNode.tryDrainQueue(engine);
            } else if (upstream instanceof ServerNode serverNode) {
                serverNode.tryUnblock(engine);
            } else if (upstream instanceof RouterNode routerNode) {
                routerNode.notifyUpstream(engine, visited);
            }
        }
    }

    private RouteEdge selectRoundRobin(List<RouteEdge> allEdges, List<RouteEdge> availableEdges) {
        int size = allEdges.size();
        for (int offset = 0; offset < size; offset++) {
            int idx = (roundRobinIndex + offset) % size;
            RouteEdge candidate = allEdges.get(idx);
            if (availableEdges.contains(candidate)) {
                roundRobinIndex = (idx + 1) % size;
                return candidate;
            }
        }
        return availableEdges.get(0);
    }

    public RoutingPolicy getPolicy() {
        return policy;
    }

    @Override
    public void reset() {
        roundRobinIndex = 0;
    }
}
