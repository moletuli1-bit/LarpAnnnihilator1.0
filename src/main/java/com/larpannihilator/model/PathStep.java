package com.larpannihilator.model;

public class PathStep {
    private final Game game;
    private final String reason;
    private final int percent;   // how similar this game is to the destination, 0-100

    public PathStep(Game game, String reason, int percent) {
        this.game = game;
        this.reason = reason;
        this.percent = percent;
    }

    public Game getGame() { return game; }
    public String getReason() { return reason; }
    public int getPercent() { return percent; }
}