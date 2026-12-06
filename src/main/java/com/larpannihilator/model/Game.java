package com.larpannihilator.model;

import java.util.List;

public class Game {
    private final int appID;
    private final String name;
    private final String type;
    private final List<String> tags;

    public Game(int appID, String name, String type, List<String> tags) {
        this.appID = appID;
        this.name = name;
        this.type = type;
        this.tags = tags;
    }

    //getters
    public int getAppId() {
        return this.appID;
    }
    public String getName() {
        return this.name;
    }
    public String getType() {
        return this.type;
    }
    public List<String> getTags() {
        return this.tags;
    }
}
