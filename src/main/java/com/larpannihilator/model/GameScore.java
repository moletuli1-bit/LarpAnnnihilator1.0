package com.larpannihilator.model;

import java.util.List;

public class GameScore {
    private final Game game;
    private final int matchPercent;

    public GameScore(Game game, int matchPercent) {
        this.game = game;
        this.matchPercent = matchPercent;
    }

    //getters
    public Game getGame() {
        return game;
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
    public List<String> getTags(){
        return game.getTags();
    }
}
