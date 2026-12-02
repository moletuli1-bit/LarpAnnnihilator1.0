package com.larpannihilator.model;

import java.util.List;

public class GameScore {
    private final Game game;
    private final List<String> tags;
    private final int matchPercent;

    public GameScore(Game game, List<String> tags, int matchPercent) {
        this.game = game;
        this.tags = tags;
        this.matchPercent = matchPercent;
    }

    //getters
    public Game getGame() {
        return game;
    }
    public List<String> getTags() {
        return tags;
    }
    public int getMatchPercent() {
        return matchPercent;
    }

    //delegations so results.html can access Game fields
    public int getAppId() {
        return game.getAppId();
    }
    public String getName() {
        return game.getName();
    }
}
