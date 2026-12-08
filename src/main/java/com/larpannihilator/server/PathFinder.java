package com.larpannihilator.server;

import com.larpannihilator.model.GameProfile;

import java.util.*;

public class PathFinder {

    // how far a stepping stone's similarity to the target may be from its goal (0.10 = ±10%)
    private static final double BAND = 0.10;

    public List<Integer> stepStones(Map<Integer, Double> usrTags, Map<Integer, Double> targetTags,
                                    Map<Integer, GameProfile> tagProfiles, List<Integer> ownedApps,
                                    int targetAppId, int steps) {
        List<Integer> path = new ArrayList<>();

        // games that can't be a stepping stone: the player's own and the destination
        Set<Integer> skip = new HashSet<>(ownedApps);
        skip.add(targetAppId);

        // how like the target each game is; the same for every step, so work it out once
        Map<Integer, Double> likeTarget = new HashMap<>();
        for (var entry : tagProfiles.entrySet()) {
            likeTarget.put(entry.getKey(), cosine(targetTags, entry.getValue().getClusters()));
        }

        for (int i = 1; i <= steps; i++) {
            // this step's goal: with 4 steps -> 0.2, 0.4, 0.6, 0.8 like the target
            double toTarget = (double) i / (steps + 1);

            // blend the player's taste and the target's tags
            Map<Integer, Double> blend = new HashMap<>();
            for (var tag : usrTags.entrySet()) {
                blend.merge(tag.getKey(), tag.getValue() * (1 - toTarget), Double::sum);
            }
            for (var tag : targetTags.entrySet()) {
                blend.merge(tag.getKey(), tag.getValue() * toTarget, Double::sum);
            }

            int bestInBand = -1;            // closest to the blend among games near the goal
            double bestBlendSim = -1.0;
            int closestToGoal = -1;         // fallback: the game nearest the goal
            double closestGap = Double.POSITIVE_INFINITY;

            for (var entry : tagProfiles.entrySet()) {
                int appId = entry.getKey();
                if (skip.contains(appId)) {
                    continue;
                }

                double gap = Math.abs(likeTarget.get(appId) - toTarget);

                if (gap <= BAND) {
                    double sim = cosine(blend, entry.getValue().getClusters());
                    if (sim > bestBlendSim) {
                        bestBlendSim = sim;
                        bestInBand = appId;
                    }
                }
                if (gap < closestGap) {
                    closestGap = gap;
                    closestToGoal = appId;
                }
            }

            int pick = (bestInBand != -1) ? bestInBand : closestToGoal;
            if (pick == -1) {
                break;              // no games left to use
            }
            path.add(pick);
            skip.add(pick);         // each game only once per path
        }
        return path;
    }

    public double cosine(Map<Integer, Double> a, Map<Integer, Double> b) {
        double dot = 0.0;
        double lenA = 0.0;
        double lenB = 0.0;

        for (var entry : b.entrySet()) {
            dot += entry.getValue() * a.getOrDefault(entry.getKey(), 0.0);
            lenB += entry.getValue() * entry.getValue();
        }
        for (double value : a.values()) {
            lenA += value * value;
        }

        if (lenA == 0 || lenB == 0) {
            return 0.0;
        }
        return dot / (Math.sqrt(lenA) * Math.sqrt(lenB));
    }
}
