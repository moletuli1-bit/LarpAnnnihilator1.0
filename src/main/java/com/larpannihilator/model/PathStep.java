package com.larpannihilator.model;

public class PathStep {
    private final String clusterName;
    private final Game game;      // null when no bridge game was found
    private final String reason;

    public PathStep(String clusterName, Game game, String reason) {
        this.clusterName = clusterName;
        this.game = game;
        this.reason = reason;
    }

    public String getClusterName() { return clusterName; }
    public Game getGame() { return game; }
    public String getReason() { return reason; }
}