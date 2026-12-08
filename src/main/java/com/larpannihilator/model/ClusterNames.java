package com.larpannihilator.model;

import java.util.Map;

public class ClusterNames {
    // TEMPORARY: working names from the quiz sections (change log #18).
    // Cluster ids change if the clustering script is re-run; check these after a re-run.
    private static final Map<Integer, String> NAMES = Map.ofEntries(
            Map.entry(1, "Horror & Mystery"),
            Map.entry(2, "Cozy & Wholesome"),
            Map.entry(3, "Military & Grand Strategy"),
            Map.entry(4, "Story & Visual Novels"),
            Map.entry(5, "Platformers"),
            Map.entry(6, "Fantasy RPGs"),
            Map.entry(7, "Building, Management & Survival"),
            Map.entry(8, "Shooters & Competitive Multiplayer"),
            Map.entry(9, "Sci-fi & Space"),
            Map.entry(10, "Roguelikes & Survivors"),
            Map.entry(11, "Cards, Boards & Tactics"),
            Map.entry(12, "Party Games"),
            Map.entry(13, "Racing & Driving"),
            Map.entry(14, "Fighting Games"),
            Map.entry(15, "Hacking & Logic Puzzles"),
            Map.entry(16, "Retro Shooters"));

    public static String nameOf(int clusterId) {
        return NAMES.getOrDefault(clusterId, "Cluster " + clusterId);
    }
}