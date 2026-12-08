package com.larpannihilator.server;

import com.larpannihilator.model.GameProfile;

import java.util.*;

public class PathFinder {
    public Map<Integer, Map<Integer, Double>> clusterOverlap(Map<Integer, GameProfile> gProfiles) {
        Map<Integer, Map<Integer, Double>> clusterOverlaps = new HashMap<>();

        for(var entry : gProfiles.entrySet()){
            GameProfile gameProfile = entry.getValue();

            for(var cluster : gameProfile.getClusters().entrySet()) {
                for(var pairedCluster : gameProfile.getClusters().entrySet()){
                    if(cluster.equals(pairedCluster)){continue;}

                    //only take the smallest connection between two clusters in a game since we are looking for
                    //connectivity
                    double overlap = Math.min(cluster.getValue(), pairedCluster.getValue());

                    //add pair's overlap in this game to the total overlap
                    clusterOverlaps.computeIfAbsent(cluster.getKey(),
                            k -> new HashMap<>()).merge(pairedCluster.getKey(), overlap, Double::sum);
                }
            }
        }
        return clusterOverlaps;
    }

    public List<Integer> shortestRoute(Map<Integer, Map<Integer, Double>> overlap, int start, int target) {
        // ---------- Piece 1: setup ----------
        if (start == target) {
            return List.of(start);
        }

        Map<Integer, Double> dist = new HashMap<>();   // best known distance from start
        Map<Integer, Integer> prev = new HashMap<>();  // cluster we arrived from on that best route
        Set<Integer> visited = new HashSet<>();        // clusters whose distance is final
        dist.put(start, 0.0);

        while (true) {
            // ---------- Piece 2: pick the closest cluster not yet finished ----------
            int current = -1;
            double best = Double.POSITIVE_INFINITY;
            for (Map.Entry<Integer, Double> entry : dist.entrySet()) {
                int cluster = entry.getKey();
                double d = entry.getValue();
                if (!visited.contains(cluster) && d < best) {
                    best = d;
                    current = cluster;
                }
            }

            if (current == -1) {
                return null;   // nothing reachable is left and we never reached the target
            }

            visited.add(current);
            if (current == target) {
                break;         // the target's distance is now final
            }

            // ---------- Piece 3: update the neighbors ----------
            Map<Integer, Double> neighbors = overlap.getOrDefault(current, Map.of());
            for (Map.Entry<Integer, Double> road : neighbors.entrySet()) {
                int next = road.getKey();
                double ov = road.getValue();
                if (visited.contains(next) || ov <= 0) {
                    continue;
                }
                double newDist = best + 1.0 / ov;
                if (newDist < dist.getOrDefault(next, Double.POSITIVE_INFINITY)) {
                    dist.put(next, newDist);
                    prev.put(next, current);
                }
            }
        }

        // ---------- Piece 4: rebuild the route ----------
        List<Integer> route = new ArrayList<>();
        int step = target;
        while (step != start) {
            route.add(step);
            step = prev.get(step);
        }
        route.add(start);
        Collections.reverse(route);
        return route;
    }

    public List<Integer> pickBridgeGames(List<Integer> route, Map<Integer, GameProfile> gProfiles,
                                         List<Integer> ownedApps, int targetAppId) {
        List<Integer> bridges = new ArrayList<>();

        // games that can't be a bridge: the player's own games and the game the path leads to
        Set<Integer> skip = new HashSet<>(ownedApps);
        skip.add(targetAppId);

        for (int i = 0; i < route.size() - 1; i++) {
            int from = route.get(i);
            int to = route.get(i + 1);

            int bestGame = -1;
            double bestMix = 0.0;

            for (var entry : gProfiles.entrySet()) {
                int appId = entry.getKey();
                if (skip.contains(appId)) {
                    continue;
                }

                GameProfile gameProfile = entry.getValue();
                // same measure as clusterOverlap: how much this game really mixes both clusters
                double mix = Math.min(gameProfile.getClusterShare(from), gameProfile.getClusterShare(to));

                if (mix > bestMix) {
                    bestMix = mix;
                    bestGame = appId;
                }
            }

            if (bestGame == -1) {
                bridges.add(null);          // no unused game mixes these two clusters
            } else {
                bridges.add(bestGame);
                skip.add(bestGame);         // don't reuse this game for a later step
            }
        }
        return bridges;
    }

    public int topCluster(Map<Integer, Double> shares) {
        int top = -1;
        double best = -1.0;

        for (var entry : shares.entrySet()) {
            if (entry.getValue() > best) {
                best = entry.getValue();
                top = entry.getKey();
            }
        }
        return top;
    }

    public Map<Integer, Map<Integer, Double>> keepStrongest(Map<Integer, Map<Integer, Double>> overlap, int k) {
        Map<Integer, Map<Integer, Double>> strongest = new HashMap<>();

        for (var entry : overlap.entrySet()) {
            int cluster = entry.getKey();

            // this cluster's links, strongest first
            List<Map.Entry<Integer, Double>> links = new ArrayList<>(entry.getValue().entrySet());
            links.sort(Map.Entry.<Integer, Double>comparingByValue().reversed());

            // keep its top k links, in both directions so the graph stays two-way
            for (int i = 0; i < Math.min(k, links.size()); i++) {
                int neighbor = links.get(i).getKey();
                double ov = links.get(i).getValue();

                strongest.computeIfAbsent(cluster, c -> new HashMap<>()).put(neighbor, ov);
                strongest.computeIfAbsent(neighbor, c -> new HashMap<>()).put(cluster, ov);
            }
        }
        return strongest;
    }
}
