package com.des.bottleneck.core.bottleneck;

import com.des.bottleneck.core.model.ServerState;

import java.util.*;

public class RoserBottleneckAnalyzer {

    /**
     * Analyzes machine timelines according to Christoph Roser's Active Period Method.
     *
     * @param trackers Map of nodeId -> StateTimelineTracker
     * @param totalSimulationTime Total time of the simulation run
     * @return Comprehensive bottleneck analysis result
     */
    public static BottleneckAnalysisResult analyze(Map<String, StateTimelineTracker> trackers, double totalSimulationTime) {
        return analyze(trackers, 0.0, totalSimulationTime);
    }

    /**
     * Analyzes machine timelines in a specific time window according to Christoph Roser's Active Period Method.
     *
     * @param trackers Map of nodeId -> StateTimelineTracker
     * @param windowStart Start time of the evaluation window
     * @param windowEnd End time of the evaluation window
     * @return Comprehensive bottleneck analysis result for the window
     */
    public static BottleneckAnalysisResult analyze(Map<String, StateTimelineTracker> trackers, double windowStart, double windowEnd) {
        double windowDuration = windowEnd - windowStart;
        if (trackers.isEmpty() || windowDuration <= 0.0) {
            return new BottleneckAnalysisResult(
                    null, 0.0, Map.of(), Map.of(), Map.of(), Map.of(), "No server nodes or invalid simulation time window.");
        }

        // Finalize timelines to ensure all states run until at least windowEnd
        for (StateTimelineTracker tracker : trackers.values()) {
            tracker.finalizeTimeline(windowEnd);
        }

        // 1. Calculate conventional utilization, blocked, and starved percentages within the window
        Map<String, Double> utilizationMap = new LinkedHashMap<>();
        Map<String, Double> blockedMap = new LinkedHashMap<>();
        Map<String, Double> starvedMap = new LinkedHashMap<>();

        for (Map.Entry<String, StateTimelineTracker> entry : trackers.entrySet()) {
            String nodeId = entry.getKey();
            StateTimelineTracker tracker = entry.getValue();

            double procTime = tracker.getTimeInState(ServerState.PROCESSING, windowStart, windowEnd);
            double blockTime = tracker.getTimeInState(ServerState.BLOCKED, windowStart, windowEnd);
            double starveTime = tracker.getTimeInState(ServerState.STARVED, windowStart, windowEnd);

            utilizationMap.put(nodeId, (procTime / windowDuration) * 100.0);
            blockedMap.put(nodeId, (blockTime / windowDuration) * 100.0);
            starvedMap.put(nodeId, (starveTime / windowDuration) * 100.0);
        }

        // 2. Roser Active Period Method
        TreeSet<Double> timePoints = new TreeSet<>();
        timePoints.add(windowStart);
        timePoints.add(windowEnd);

        for (StateTimelineTracker tracker : trackers.values()) {
            for (StateInterval interval : tracker.getHistory()) {
                if (interval.endTime() > windowStart && interval.startTime() < windowEnd) {
                    if (interval.startTime() > windowStart) timePoints.add(interval.startTime());
                    if (interval.endTime() < windowEnd) timePoints.add(interval.endTime());
                }
            }
        }

        List<Double> sortedTimes = new ArrayList<>(timePoints);
        Map<String, Double> bottleneckDuration = new LinkedHashMap<>();
        Map<String, Integer> machinePointers = new HashMap<>();
        Map<String, List<StateInterval>> machineIntervals = new LinkedHashMap<>();

        for (String id : trackers.keySet()) {
            bottleneckDuration.put(id, 0.0);
            machinePointers.put(id, 0);
            machineIntervals.put(id, trackers.get(id).getHistory());
        }

        for (int i = 0; i < sortedTimes.size() - 1; i++) {
            double tStart = sortedTimes.get(i);
            double tEnd = sortedTimes.get(i + 1);
            double deltaT = tEnd - tStart;
            if (deltaT <= 1e-9) continue;

            double tMid = tStart + deltaT / 2.0;

            String longestActiveNode = null;
            double maxActivePeriodDuration = -1.0;
            List<String> tiedNodes = new ArrayList<>();

            for (Map.Entry<String, List<StateInterval>> entry : machineIntervals.entrySet()) {
                String nodeId = entry.getKey();
                List<StateInterval> intervals = entry.getValue();
                int ptr = machinePointers.get(nodeId);
                while (ptr < intervals.size() && intervals.get(ptr).endTime() < tMid) {
                    ptr++;
                }
                machinePointers.put(nodeId, ptr);
                StateInterval currentInterval = (ptr < intervals.size() && intervals.get(ptr).startTime() <= tMid) ? intervals.get(ptr) : null;

                if (currentInterval != null && currentInterval.isActive()) {
                    double activeDuration = currentInterval.duration();
                    if (activeDuration > maxActivePeriodDuration + 1e-9) {
                        maxActivePeriodDuration = activeDuration;
                        longestActiveNode = nodeId;
                        tiedNodes.clear();
                        tiedNodes.add(nodeId);
                    } else if (Math.abs(activeDuration - maxActivePeriodDuration) <= 1e-9) {
                        tiedNodes.add(nodeId);
                    }
                }
            }

            if (!tiedNodes.isEmpty()) {
                double share = deltaT / tiedNodes.size();
                for (String winner : tiedNodes) {
                    bottleneckDuration.put(winner, bottleneckDuration.get(winner) + share);
                }
            }
        }

        Map<String, Double> roserPercentages = new LinkedHashMap<>();
        String primaryBottleneck = null;
        double maxPercentage = -1.0;

        for (Map.Entry<String, Double> entry : bottleneckDuration.entrySet()) {
            double pct = (entry.getValue() / windowDuration) * 100.0;
            roserPercentages.put(entry.getKey(), pct);
            if (pct > maxPercentage) {
                maxPercentage = pct;
                primaryBottleneck = entry.getKey();
            }
        }

        // Generate summary text
        StringBuilder summary = new StringBuilder();
        if (primaryBottleneck != null && maxPercentage > 0.0) {
            summary.append(String.format("Zidentyfikowano główne wąskie gardło: Węzeł '%s' (indeks Rosera: %.1f%% czasu).\n",
                    primaryBottleneck, maxPercentage));
            double primUtil = utilizationMap.getOrDefault(primaryBottleneck, 0.0);
            summary.append(String.format("Utylizacja stacji wynosi: %.1f%%.\n", primUtil));

            // Shifting bottlenecks
            List<String> shifting = new ArrayList<>();
            for (Map.Entry<String, Double> e : roserPercentages.entrySet()) {
                if (!e.getKey().equals(primaryBottleneck) && e.getValue() > 5.0) {
                    shifting.add(String.format("'%s' (%.1f%%)", e.getKey(), e.getValue()));
                }
            }
            if (!shifting.isEmpty()) {
                summary.append("Wykryto przesuwające się wąskie gardła (shifting bottlenecks): ")
                        .append(String.join(", ", shifting))
                        .append(".\n");
            }

            // Check upstream blocking
            for (Map.Entry<String, Double> b : blockedMap.entrySet()) {
                if (b.getValue() > 15.0) {
                    summary.append(String.format("Węzeł '%s' jest zablokowany przez %.1f%% czasu z powodu przepełnienia bufora wyjściowego.\n",
                            b.getKey(), b.getValue()));
                }
            }
        } else {
            summary.append("Brak wyraźnego wąskiego gardła – obciążenie systemu jest zrównoważone lub intensywność przybyć jest niska.");
        }

        return new BottleneckAnalysisResult(
                primaryBottleneck,
                Math.max(0.0, maxPercentage),
                roserPercentages,
                utilizationMap,
                blockedMap,
                starvedMap,
                summary.toString().trim()
        );
    }

    private static StateInterval findIntervalAt(List<StateInterval> intervals, double time) {
        // Since intervals are sorted chronologically, binary search or linear search
        for (StateInterval interval : intervals) {
            if (interval.startTime() <= time && time <= interval.endTime()) {
                return interval;
            }
        }
        return null;
    }
}
